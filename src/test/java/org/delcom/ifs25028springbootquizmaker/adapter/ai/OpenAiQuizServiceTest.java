package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AiGeneratedQuestion;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.GenerationRequest;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiNotConfiguredException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiRateLimitException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiTimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OpenAiQuizServiceTest {

    private static final String VALID_ONE = """
            {"soal":[{"teks":"Apa fungsi DNS?","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],
            "indeksJawabanBenar":1,"penjelasan":"DNS menerjemahkan nama."}]}""";

    private FakeAiHttpClient http;
    private OpenAiQuizService service;

    @BeforeEach
    void setUp() {
        http = new FakeAiHttpClient();
        service = new OpenAiQuizService(http, "https://ai.test/v1/", "kunci-rahasia", "model-uji");
    }

    private static String envelope(String content) {
        return Json.write(Map.of("choices", List.of(Map.of("message", Map.of("content", content)))));
    }

    private static GenerationRequest topicRequest(int count) {
        return new GenerationRequest("Protokol DNS", null, count, Difficulty.SEDANG, null);
    }

    // ---------- konfigurasi dan permintaan ----------

    @Test
    void missingConfigurationFailsWithoutCallingNetwork() {
        OpenAiQuizService noKey = new OpenAiQuizService(http, "https://ai.test/v1", " ", "model");
        OpenAiQuizService noEndpoint = new OpenAiQuizService(http, "", "kunci", "model");
        OpenAiQuizService noModel = new OpenAiQuizService(http, "https://ai.test/v1", "kunci", "");

        assertThrows(AiNotConfiguredException.class, () -> noKey.generateQuestions(topicRequest(1)));
        assertThrows(AiNotConfiguredException.class, () -> noEndpoint.generateQuestions(topicRequest(1)));
        assertThrows(AiNotConfiguredException.class, () -> noModel.generateQuestions(topicRequest(1)));
        assertTrue(http.urls.isEmpty());
    }

    @Test
    void topicRequestSendsChatCompletionsCallAndMapsResult() throws Exception {
        http.reply(200, envelope(VALID_ONE));

        List<AiGeneratedQuestion> result = service.generateQuestions(topicRequest(5));

        assertEquals("https://ai.test/v1/chat/completions", http.urls.get(0));
        assertEquals("kunci-rahasia", http.keys.get(0));
        Object body = Json.read(http.bodies.get(0));
        assertEquals("model-uji", Json.at(body, "model"));
        String userPrompt = (String) Json.at(body, "messages", 1, "content");
        assertTrue(userPrompt.contains("Protokol DNS"));
        assertTrue(userPrompt.contains("Sedang"));
        assertTrue(userPrompt.contains("campuran"));

        assertEquals(1, result.size());
        AiGeneratedQuestion question = result.get(0);
        assertEquals("Apa fungsi DNS?", question.text());
        assertEquals(QuestionType.PILIHAN_GANDA, question.type());
        assertEquals(List.of("A", "B", "C", "D"), question.options());
        assertEquals(1, question.correctIndex());
        assertNull(question.source());
    }

    @Test
    void materialRequiresSourceLabelAndSendsTheText() throws Exception {
        String content = """
                {"soal":[
                 {"teks":"Dengan sumber","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":0,"penjelasan":"P","sumber":" Slide 1 "},
                 {"teks":"Tanpa sumber","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":0,"penjelasan":"P"},
                 {"teks":"Sumber kosong","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":0,"penjelasan":"P","sumber":"  "}
                ]}""";
        http.reply(200, envelope(content));
        GenerationRequest request = new GenerationRequest(null, "[Slide 1] isi materi", 5,
                Difficulty.MUDAH, QuestionType.PILIHAN_GANDA);

        List<AiGeneratedQuestion> result = service.generateQuestions(request);

        String userPrompt = (String) Json.at(Json.read(http.bodies.get(0)), "messages", 1, "content");
        assertTrue(userPrompt.contains("TEKS MATERI"));
        assertTrue(userPrompt.contains("[Slide 1] isi materi"));
        assertTrue(userPrompt.contains("PILIHAN_GANDA"));
        assertEquals(1, result.size());
        assertEquals("Slide 1", result.get(0).source());
    }

    // ---------- status HTTP ----------

    @Test
    void httpStatusesAreMappedToDomainExceptions() {
        http.reply(429, "{}").reply(401, "{}").reply(403, "{}").reply(500, "{}").reply(302, "{}").reply(100, "{}");

        assertThrows(AiRateLimitException.class, () -> service.generateQuestions(topicRequest(1)));
        assertThrows(AiNotConfiguredException.class, () -> service.generateQuestions(topicRequest(1)));
        assertThrows(AiNotConfiguredException.class, () -> service.generateQuestions(topicRequest(1)));
        AiResponseException serverError = assertThrows(AiResponseException.class,
                () -> service.generateQuestions(topicRequest(1)));
        assertTrue(serverError.getMessage().contains("500"));
        assertThrows(AiResponseException.class, () -> service.generateQuestions(topicRequest(1)));
        assertThrows(AiResponseException.class, () -> service.generateQuestions(topicRequest(1)));
    }

    @Test
    void timeoutFromClientIsPropagated() {
        http.timeout();
        assertThrows(AiTimeoutException.class, () -> service.generateQuestions(topicRequest(1)));
    }

    // ---------- format salah dan coba ulang ----------

    @Test
    void badFormatIsRetriedOnceAndThenSucceeds() throws Exception {
        http.reply(200, envelope("maaf, ini bukan JSON")).reply(200, envelope(VALID_ONE));

        List<AiGeneratedQuestion> result = service.generateQuestions(topicRequest(1));

        assertEquals(1, result.size());
        assertEquals(2, http.urls.size());
    }

    @Test
    void badFormatTwiceFailsWithAiResponseException() {
        http.reply(200, envelope("bukan json")).reply(200, envelope("tetap bukan json"));

        assertThrows(AiResponseException.class, () -> service.generateQuestions(topicRequest(1)));
        assertEquals(2, http.urls.size());
    }

    @Test
    void unusableEnvelopesAreFormatErrors() {
        // amplop bukan JSON, amplop tanpa choices, isi jawaban kosong: masing-masing dicoba 2 kali
        http.reply(200, "bukan json").reply(200, "bukan json");
        assertThrows(AiResponseException.class, () -> service.generateQuestions(topicRequest(1)));

        http.reply(200, "{\"choices\":[]}").reply(200, "{\"choices\":[]}");
        assertThrows(AiResponseException.class, () -> service.generateQuestions(topicRequest(1)));

        http.reply(200, envelope("   ")).reply(200, envelope("   "));
        assertThrows(AiResponseException.class, () -> service.generateQuestions(topicRequest(1)));
    }

    @Test
    void malformedQuestionPayloadsAreFormatErrors() {
        String[] contents = {
                "} {",                          // kurung kurawal terbalik
                "{bukan json}",                 // JSON rusak di dalam kurung
                "{\"lain\":1}",                 // tidak ada kunci soal
                "{\"soal\":\"bukan daftar\"}",  // soal bukan daftar
                "{\"soal\":[{\"teks\":\"\"}]}"  // tidak ada soal valid
        };
        for (String content : contents) {
            http.reply(200, envelope(content)).reply(200, envelope(content));
            assertThrows(AiResponseException.class, () -> service.generateQuestions(topicRequest(1)),
                    "harus gagal untuk: " + content);
        }
    }

    // ---------- aturan validasi soal ----------

    @Test
    void invalidQuestionsAreDroppedDuplicatesRemovedAndCountRespected() throws Exception {
        String items = """
                {"soal":[
                 {"teks":"Soal valid satu","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":1,"penjelasan":"P1"},
                 {"teks":"  ","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":1,"penjelasan":"P"},
                 {"teks":"Tanpa penjelasan","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":1,"penjelasan":""},
                 {"teks":"Tipe asing","tipe":"ESAI","opsi":["A","B","C","D"],"indeksJawabanBenar":1,"penjelasan":"P"},
                 {"teks":"Indeks bukan angka","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":"1","penjelasan":"P"},
                 {"teks":"Opsi kurang","tipe":"PILIHAN_GANDA","opsi":["A","B","C"],"indeksJawabanBenar":1,"penjelasan":"P"},
                 {"teks":"Opsi kosong","tipe":"PILIHAN_GANDA","opsi":["A","B","C"," "],"indeksJawabanBenar":1,"penjelasan":"P"},
                 {"teks":"Opsi bukan daftar","tipe":"PILIHAN_GANDA","opsi":"A,B,C,D","indeksJawabanBenar":1,"penjelasan":"P"},
                 {"teks":"Opsi bukan teks","tipe":"PILIHAN_GANDA","opsi":["A","B","C",4],"indeksJawabanBenar":1,"penjelasan":"P"},
                 {"teks":"Indeks di luar","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":4,"penjelasan":"P"},
                 {"teks":"Indeks negatif","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":-1,"penjelasan":"P"},
                 {"teks":"Benar salah di luar","tipe":"BENAR_SALAH","indeksJawabanBenar":2,"penjelasan":"P"},
                 "bukan objek",
                 {"teks":"SOAL VALID SATU","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":0,"penjelasan":"duplikat"},
                 {"teks":"Pernyataan benar salah","tipe":"benar_salah","indeksJawabanBenar":1,"penjelasan":"P2"},
                 {"teks":"Soal ketiga","tipe":"PILIHAN_GANDA","opsi":["A","B","C","D"],"indeksJawabanBenar":2,"penjelasan":"P3"}
                ]}""";
        // dibungkus pagar markdown dan kalimat pembuka, seperti yang sering dilakukan model
        String content = "Berikut soalnya:\n```json\n" + items + "\n```\nSemoga membantu.";
        http.reply(200, envelope(content));

        List<AiGeneratedQuestion> result = service.generateQuestions(topicRequest(2));

        assertEquals(2, result.size()); // dipotong sesuai jumlah yang diminta
        assertEquals("Soal valid satu", result.get(0).text());
        assertEquals(1, result.get(0).correctIndex());
        AiGeneratedQuestion trueFalse = result.get(1);
        assertEquals(QuestionType.BENAR_SALAH, trueFalse.type());
        assertEquals(List.of("Benar", "Salah"), trueFalse.options());
        assertEquals(1, trueFalse.correctIndex());
    }
}