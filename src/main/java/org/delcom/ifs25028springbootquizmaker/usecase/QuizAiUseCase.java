package org.delcom.ifs25028springbootquizmaker.usecase;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AiGeneratedQuestion;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.GenerationRequest;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizAiService;
import org.delcom.ifs25028springbootquizmaker.domain.service.DocumentReader;
import org.delcom.ifs25028springbootquizmaker.domain.service.PageText;

/**
 * Alur AI: generate (menghasilkan draf, TIDAK menyimpan apa pun) lalu saveDraft
 * (menyimpan draf yang sudah disetujui pengguna sebagai kuis).
 */
public class QuizAiUseCase {

    /** Batas jumlah soal per permintaan agar jatah AI tidak habis sekali pakai (asumsi saya, bisa diubah). */
    public static final int MAX_QUESTIONS = 20;
    /** Batas teks materi yang dikirim ke AI, supaya muat di jatah token API gratisan. */
    public static final int MAX_SOURCE_CHARS = 12_000;
    private static final int MAX_TOPIC = 300;

    private final IQuizAiService aiService;
    private final QuizUseCase quizUseCase;
    private final DocumentReader documentReader;

    public QuizAiUseCase(IQuizAiService aiService, QuizUseCase quizUseCase, DocumentReader documentReader) {
        this.aiService = aiService;
        this.quizUseCase = quizUseCase;
        this.documentReader = documentReader;
    }

    public List<AiGeneratedQuestion> generateFromTopic(String topic, int count, Difficulty difficulty,
                                                       QuestionType type) throws DomainException {
        String validTopic = Validation.requireText(topic, "Topik", MAX_TOPIC);
        requireValidCount(count);
        Validation.requireNotNull(difficulty, "Tingkat kesulitan");
        return aiService.generateQuestions(new GenerationRequest(validTopic, null, count, difficulty, type));
    }

    /** Soal dibuat hanya dari teks file PDF/PPTX; tiap halaman/slide diberi penanda agar AI bisa menyebut sumbernya. */
    public List<AiGeneratedQuestion> generateFromMaterial(String fileName, byte[] content, int count,
                                                          Difficulty difficulty, QuestionType type)
            throws DomainException {
        requireValidCount(count);
        Validation.requireNotNull(difficulty, "Tingkat kesulitan");
        List<PageText> pages = documentReader.read(fileName, content);
        return aiService.generateQuestions(
                new GenerationRequest(null, buildSourceText(pages), count, difficulty, type));
    }

    private static void requireValidCount(int count) throws ValidationException {
        if (count < 1 || count > MAX_QUESTIONS) {
            throw new ValidationException("Jumlah soal harus antara 1 dan " + MAX_QUESTIONS);
        }
    }

    private static String buildSourceText(List<PageText> pages) {
        StringBuilder text = new StringBuilder();
        for (PageText page : pages) {
            text.append('[').append(page.label()).append("]\n").append(page.text()).append("\n\n");
        }
        return text.length() > MAX_SOURCE_CHARS ? text.substring(0, MAX_SOURCE_CHARS) : text.toString();
    }

    /** Mengubah satu soal draf AI menjadi input form, supaya bisa diedit pengguna sebelum disimpan. */
    public static QuestionInput toInput(AiGeneratedQuestion draft, Difficulty difficulty) {
        return new QuestionInput(draft.text(), draft.type(), draft.explanation(), difficulty,
                draft.source(), draft.options(), draft.correctIndex());
    }

    /** Menyimpan draf yang sudah disetujui sebagai kuis baru, semuanya atau tidak sama sekali. */
    public Quiz saveDraft(int userId, String title, String description, String category,
                          Difficulty difficulty, Integer durationMinutes, QuizSource source,
                          List<QuestionInput> approvedQuestions) throws DomainException {
        return quizUseCase.createQuizWithQuestions(userId, title, description, category, difficulty,
                durationMinutes, null, source, approvedQuestions);
    }
}