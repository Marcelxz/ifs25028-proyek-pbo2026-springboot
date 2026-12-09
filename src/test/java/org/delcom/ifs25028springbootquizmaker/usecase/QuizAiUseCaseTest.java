package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.adapter.ai.InMemoryQuizAiService;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.QuizRepository;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AiGeneratedQuestion;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiRateLimitException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EmptyDocumentException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.delcom.ifs25028springbootquizmaker.domain.service.PageText;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuizAiUseCaseTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T08:00:00Z"), ZoneId.of("UTC"));
    private final User owner = new User(1, "owner", "h", "Owner", Role.USER, null);

    private InMemoryQuizAiService aiService;
    private QuizUseCase quizUseCase;
    private QuizAiUseCase quizAiUseCase;
    private QuizAiUseCase materialUseCase;

    @BeforeEach
    void setUp() {
        aiService = new InMemoryQuizAiService();
        quizUseCase = new QuizUseCase(new QuizRepository(), clock);
        quizAiUseCase = new QuizAiUseCase(aiService, quizUseCase, (name, content) -> List.of());
        materialUseCase = new QuizAiUseCase(aiService, quizUseCase, (name, content) -> List.of(
                new PageText(1, "Slide 1", "DNS memetakan nama ke IP"),
                new PageText(2, "Slide 2", "Resolver rekursif")));
    }

    @Test
    void generateFromTopicReturnsDraftsAndSavesNothing() throws Exception {
        List<AiGeneratedQuestion> drafts = quizAiUseCase.generateFromTopic("  DNS  ", 3, Difficulty.SEDANG,
                QuestionType.PILIHAN_GANDA);

        assertEquals(3, drafts.size());
        assertEquals("DNS", aiService.getLastRequest().topic());
        assertNull(aiService.getLastRequest().sourceText());
        assertEquals(QuestionType.PILIHAN_GANDA, aiService.getLastRequest().type());
        assertTrue(quizUseCase.listQuizzes(owner, 1, null, null, null, null).isEmpty());
    }

    @Test
    void generateFromTopicValidatesInput() {
        assertThrows(ValidationException.class,
                () -> quizAiUseCase.generateFromTopic(" ", 3, Difficulty.MUDAH, null));
        assertThrows(ValidationException.class,
                () -> quizAiUseCase.generateFromTopic("x".repeat(301), 3, Difficulty.MUDAH, null));
        assertThrows(ValidationException.class,
                () -> quizAiUseCase.generateFromTopic("DNS", 0, Difficulty.MUDAH, null));
        assertThrows(ValidationException.class, () -> quizAiUseCase.generateFromTopic("DNS",
                QuizAiUseCase.MAX_QUESTIONS + 1, Difficulty.MUDAH, null));
        assertThrows(ValidationException.class, () -> quizAiUseCase.generateFromTopic("DNS", 3, null, null));
        assertNull(aiService.getLastRequest()); // AI tidak dipanggil bila input salah
    }

    @Test
    void generateFromTopicPropagatesAiFailure() {
        aiService.failWith(new AiRateLimitException("jatah habis"));

        assertThrows(AiRateLimitException.class,
                () -> quizAiUseCase.generateFromTopic("DNS", 3, Difficulty.MUDAH, null));
    }

    @Test
    void toInputCopiesDraftFieldsAndAppliesDifficulty() throws Exception {
        AiGeneratedQuestion draft = quizAiUseCase.generateFromTopic("DNS", 1, Difficulty.MUDAH, null).get(0);

        QuestionInput input = QuizAiUseCase.toInput(draft, Difficulty.SULIT);

        assertEquals(draft.text(), input.text());
        assertEquals(draft.options(), input.optionTexts());
        assertEquals(draft.correctIndex(), input.correctIndex());
        assertEquals(Difficulty.SULIT, input.difficulty());
    }

    @Test
    void saveDraftStoresApprovedQuestionsAsOneQuiz() throws Exception {
        List<QuestionInput> approved = quizAiUseCase.generateFromTopic("DNS", 2, Difficulty.MUDAH, null)
                .stream().map(draft -> QuizAiUseCase.toInput(draft, Difficulty.MUDAH)).toList();

        Quiz quiz = quizAiUseCase.saveDraft(1, "Kuis DNS", "", "Jaringan", Difficulty.MUDAH, 15,
                QuizSource.AI_TOPIK, approved);

        assertEquals(2, quiz.getQuestions().size());
        assertEquals(QuizSource.AI_TOPIK, quiz.getSource());
        assertEquals(15, quiz.getDurationMinutes());
        assertEquals(1, quizUseCase.listQuizzes(owner, 1, null, null, null, null).size());
    }

    @Test
    void saveDraftRejectsEmptySelection() {
        assertThrows(ValidationException.class, () -> quizAiUseCase.saveDraft(1, "Kuis", "", "Java",
                Difficulty.MUDAH, null, QuizSource.AI_TOPIK, List.of()));
    }

    @Test
    void generateFromMaterialLabelsEachPageAndSavesNothing() throws Exception {
        List<AiGeneratedQuestion> drafts = materialUseCase.generateFromMaterial("dns.pdf", new byte[] {1}, 2,
                Difficulty.SEDANG, null);

        assertEquals(2, drafts.size());
        String source = aiService.getLastRequest().sourceText();
        assertTrue(aiService.getLastRequest().fromMaterial());
        assertTrue(source.contains("[Slide 1]\nDNS memetakan nama ke IP"));
        assertTrue(source.contains("[Slide 2]\nResolver rekursif"));
        assertTrue(quizUseCase.listQuizzes(owner, 1, null, null, null, null).isEmpty());
    }

    @Test
    void generateFromMaterialCutsTextAtLimit() throws Exception {
        QuizAiUseCase longMaterial = new QuizAiUseCase(aiService, quizUseCase, (name, content) -> List.of(
                new PageText(1, "Halaman 1", "x".repeat(QuizAiUseCase.MAX_SOURCE_CHARS + 500))));

        longMaterial.generateFromMaterial("besar.pdf", new byte[] {1}, 1, Difficulty.MUDAH, null);

        assertEquals(QuizAiUseCase.MAX_SOURCE_CHARS, aiService.getLastRequest().sourceText().length());
    }

    @Test
    void generateFromMaterialValidatesBeforeReadingFile() {
        assertThrows(ValidationException.class,
                () -> materialUseCase.generateFromMaterial("a.pdf", new byte[] {1}, 0, Difficulty.MUDAH, null));
        assertThrows(ValidationException.class,
                () -> materialUseCase.generateFromMaterial("a.pdf", new byte[] {1}, 3, null, null));
        assertNull(aiService.getLastRequest());
    }

    @Test
    void generateFromMaterialPropagatesReaderFailure() {
        QuizAiUseCase failing = new QuizAiUseCase(aiService, quizUseCase, (name, content) -> {
            throw new EmptyDocumentException("File kosong");
        });

        assertThrows(EmptyDocumentException.class,
                () -> failing.generateFromMaterial("a.pdf", new byte[] {1}, 3, Difficulty.MUDAH, null));
        assertNull(aiService.getLastRequest());
    }
}