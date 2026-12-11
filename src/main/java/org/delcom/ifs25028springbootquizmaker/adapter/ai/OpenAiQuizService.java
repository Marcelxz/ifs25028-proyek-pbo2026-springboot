package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AiGeneratedQuestion;
import org.delcom.ifs25028springbootquizmaker.domain.entity.GenerationRequest;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiNotConfiguredException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiRateLimitException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizAiService;

/**
 * Adapter ke API OpenAI-compatible (POST {endpoint}/chat/completions).
 * Respons divalidasi; bila formatnya salah, diminta ulang satu kali.
 */
public class OpenAiQuizService implements IQuizAiService {

    private static final int MAX_ATTEMPTS = 2;

    private static final String SYSTEM_PROMPT = """
            Kamu adalah pembuat soal kuis berbahasa Indonesia.
            Jawab HANYA dengan JSON valid, tanpa teks lain dan tanpa markdown.
            Format:
            {"soal":[{"teks":"...","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":1,"penjelasan":"...","sumber":"Slide 12"}]}
            Aturan:
            - tipe hanya boleh PILIHAN_GANDA atau BENAR_SALAH.
            - PILIHAN_GANDA wajib punya tepat 4 opsi; indeksJawabanBenar dihitung mulai dari 0.
            - BENAR_SALAH: opsi ["Benar","Salah"]; indeksJawabanBenar 0 bila pernyataan benar, 1 bila salah.
            - penjelasan wajib diisi dengan singkat.
            - sumber diisi bila diminta (nomor slide/halaman), selain itu boleh dikosongkan.
            """;

    private final AiHttpClient httpClient;
    private final String chatUrl;
    private final String apiKey;
    private final String model;
    private final boolean configured;

    public OpenAiQuizService(AiHttpClient httpClient, String endpoint, String apiKey, String model) {
        this.httpClient = httpClient;
        this.chatUrl = endpoint.strip().replaceAll("/+$", "") + "/chat/completions";
        this.apiKey = apiKey.strip();
        this.model = model.strip();
        this.configured = !endpoint.isBlank() && !apiKey.isBlank() && !model.isBlank();
    }

    @Override
    public List<AiGeneratedQuestion> generateQuestions(GenerationRequest request) throws DomainException {
        if (!configured) {
            throw new AiNotConfiguredException(
                    "AI belum dikonfigurasi. Isi OPENAI_ENDPOINT, OPENAI_KEY, dan OPENAI_MODEL di file .env");
        }
        String body = Json.write(buildBody(request));
        for (int attempt = 1; ; attempt++) {
            AiHttpResponse response = httpClient.post(chatUrl, apiKey, body);
            checkStatus(response.status());
            try {
                return parseQuestions(request, contentOf(response.body()));
            } catch (AiResponseException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e; // sudah dicoba ulang, format tetap salah
                }
                // format salah: coba lagi
            }
        }
    }

    // ---------- permintaan ----------

    private Map<String, Object> buildBody(GenerationRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(
                Map.of("role", "system", "content", SYSTEM_PROMPT),
                Map.of("role", "user", "content", userPrompt(request))));
        return body;
    }

    private String userPrompt(GenerationRequest request) {
        String typeText = request.type() == null
                ? "campuran PILIHAN_GANDA dan BENAR_SALAH" : request.type().name();
        String difficulty = request.difficulty().getLabel();
        if (request.fromMaterial()) {
            return ("Buat %d soal tipe %s dengan tingkat kesulitan %s. Gunakan HANYA teks materi di bawah, "
                    + "jangan memakai pengetahuan di luar teks. Setiap soal wajib punya \"sumber\" berisi "
                    + "label halaman/slide dari penanda di teks (contoh: Slide 12).\n\nTEKS MATERI:\n%s")
                    .formatted(request.questionCount(), typeText, difficulty, request.sourceText());
        }
        return "Buat %d soal tipe %s dengan tingkat kesulitan %s tentang topik: %s."
                .formatted(request.questionCount(), typeText, difficulty, request.topic());
    }

    // ---------- respons ----------

    private void checkStatus(int status) throws DomainException {
        if (status == 429) {
            throw new AiRateLimitException("Batas permintaan AI tercapai. Coba lagi beberapa saat lagi.");
        }
        if (status == 401 || status == 403) {
            throw new AiNotConfiguredException("Kunci API ditolak server AI. Periksa OPENAI_KEY.");
        }
        if (status < 200 || status >= 300) {
            throw new AiResponseException("Server AI mengembalikan status " + status);
        }
    }

    /** Mengambil teks jawaban dari amplop respons chat completions. */
    private String contentOf(String responseBody) throws AiResponseException {
        Object content = Json.at(Json.read(responseBody), "choices", 0, "message", "content");
        if (content instanceof String text && !text.isBlank()) {
            return text;
        }
        throw new AiResponseException("Format respons server AI tidak dikenali");
    }

    private List<AiGeneratedQuestion> parseQuestions(GenerationRequest request, String content)
            throws AiResponseException {
        // toleran terhadap pagar markdown (```json) atau kalimat pembuka: ambil dari { pertama sampai } terakhir
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        if (start < 0 || end < start) {
            throw new AiResponseException("Respons AI tidak memuat JSON");
        }
        Object items = Json.at(Json.read(content.substring(start, end + 1)), "soal");
        if (!(items instanceof List<?> list)) {
            throw new AiResponseException("Respons AI tidak memuat daftar soal");
        }

        List<AiGeneratedQuestion> result = new ArrayList<>();
        Set<String> seenTexts = new HashSet<>();
        for (Object item : list) {
            AiGeneratedQuestion question = toQuestion(item, request.fromMaterial());
            if (question == null || result.size() >= request.questionCount()) {
                continue;
            }
            if (seenTexts.add(question.text().toLowerCase(Locale.ROOT))) {
                result.add(question);
            }
        }
        if (result.isEmpty()) {
            throw new AiResponseException("Tidak ada soal yang valid dalam respons AI");
        }
        return result;
    }

    /** Mengembalikan null bila soal tidak memenuhi aturan validasi (soal itu dibuang). */
    private AiGeneratedQuestion toQuestion(Object item, boolean sourceRequired) {
        String text = stringAt(item, "teks");
        String explanation = stringAt(item, "penjelasan");
        String source = stringAt(item, "sumber");
        QuestionType type = typeOf(stringAt(item, "tipe"));
        if (text.isEmpty() || explanation.isEmpty() || type == null || (sourceRequired && source.isEmpty())) {
            return null;
        }
        if (!(Json.at(item, "indeksJawabanBenar") instanceof Integer correctIndex)) {
            return null;
        }
        List<String> options;
        if (type == QuestionType.BENAR_SALAH) {
            options = List.of("Benar", "Salah");
        } else {
            options = optionsOf(Json.at(item, "opsi"));
            if (options == null || options.size() != 4) {
                return null;
            }
        }
        if (correctIndex < 0 || correctIndex >= options.size()) {
            return null;
        }
        return new AiGeneratedQuestion(text, type, options, correctIndex, explanation,
                source.isEmpty() ? null : source);
    }

    private static String stringAt(Object item, String key) {
        return Json.at(item, key) instanceof String value ? value.strip() : "";
    }

    private static QuestionType typeOf(String text) {
        return switch (text.toUpperCase(Locale.ROOT)) {
            case "PILIHAN_GANDA" -> QuestionType.PILIHAN_GANDA;
            case "BENAR_SALAH" -> QuestionType.BENAR_SALAH;
            default -> null;
        };
    }

    /** Daftar opsi bersih, atau null bila bukan daftar teks yang semuanya terisi. */
    private static List<String> optionsOf(Object node) {
        if (!(node instanceof List<?> raw)) {
            return null;
        }
        List<String> options = new ArrayList<>();
        for (Object option : raw) {
            if (!(option instanceof String text) || text.isBlank()) {
                return null;
            }
            options.add(text.strip());
        }
        return options;
    }
}