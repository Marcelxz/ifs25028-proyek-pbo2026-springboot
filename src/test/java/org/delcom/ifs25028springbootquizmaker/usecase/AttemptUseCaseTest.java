package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.AttemptRepository;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.QuizRepository;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AttemptUseCaseTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-24T08:00:00Z"), ZoneId.of("UTC"));

    private QuizUseCase quizUseCase;
    private AttemptUseCase attemptUseCase;
    private Quiz quiz;
    private Question q1;
    private Question q2;

    @BeforeEach
    void setUp() throws Exception {
        QuizRepository quizRepository = new QuizRepository();
        quizUseCase = new QuizUseCase(quizRepository, clock);
        attemptUseCase = new AttemptUseCase(quizRepository, new AttemptRepository(), clock);

        quiz = quizUseCase.createQuiz(1, "Java Dasar", "", "Java", Difficulty.MUDAH, null, null,
                QuizSource.MANUAL);
        q1 = quizUseCase.addQuestion(1, quiz.getId(), input("Soal 1"));
        q2 = quizUseCase.addQuestion(1, quiz.getId(), input("Soal 2"));
    }

    private QuestionInput input(String text) {
        return new QuestionInput(text, QuestionType.PILIHAN_GANDA, "Penjelasan", Difficulty.MUDAH,
                null, List.of("A", "B", "C", "D"), 0);
    }

    private int correctId(Question question) {
        return question.getCorrectOption().getId();
    }

    private int wrongId(Question question) {
        return question.getOptions().stream().filter(o -> !o.isCorrect()).findFirst().get().getId();
    }

    @Test
    void startAttemptCreatesUnfinishedAttempt() throws Exception {
        Attempt attempt = attemptUseCase.startAttempt(1, quiz.getId());

        assertNotNull(attempt.getId());
        assertNull(attempt.getFinishedAt());
        assertEquals(0, attempt.getScore());
    }

    @Test
    void startAttemptRejectsEmptyQuizUnknownQuizAndNonOwner() throws Exception {
        Quiz empty = quizUseCase.createQuiz(1, "Kosong", "", "Java", Difficulty.MUDAH, null, null,
                QuizSource.MANUAL);

        assertThrows(ValidationException.class, () -> attemptUseCase.startAttempt(1, empty.getId()));
        assertThrows(EntityNotFoundException.class, () -> attemptUseCase.startAttempt(1, 999));
        assertThrows(ValidationException.class, () -> attemptUseCase.startAttempt(2, quiz.getId()));
    }

    @Test
    void submitAllCorrectGivesScore100() throws Exception {
        Attempt attempt = attemptUseCase.startAttempt(1, quiz.getId());

        Attempt result = attemptUseCase.submitAttempt(1, attempt.getId(),
                Map.of(q1.getId(), correctId(q1), q2.getId(), correctId(q2)));

        assertEquals(100.0, result.getScore(), 0.001);
        assertNotNull(result.getFinishedAt());
        assertEquals(2, result.getAnswers().size());
        assertTrue(result.getAnswers().stream().allMatch(a -> a.isCorrect()));
    }

    @Test
    void submitHalfCorrectGivesScore50() throws Exception {
        Attempt attempt = attemptUseCase.startAttempt(1, quiz.getId());

        Attempt result = attemptUseCase.submitAttempt(1, attempt.getId(),
                Map.of(q1.getId(), correctId(q1), q2.getId(), wrongId(q2)));

        assertEquals(50.0, result.getScore(), 0.001);
        assertTrue(result.getAnswers().get(0).isCorrect());
        assertFalse(result.getAnswers().get(1).isCorrect());
    }

    @Test
    void unansweredQuestionsCountAsWrong() throws Exception {
        Attempt attempt = attemptUseCase.startAttempt(1, quiz.getId());

        Attempt result = attemptUseCase.submitAttempt(1, attempt.getId(), Map.of());

        assertEquals(0.0, result.getScore(), 0.001);
        assertNull(result.getAnswers().get(0).getSelectedOptionId());
        assertFalse(result.getAnswers().get(0).isCorrect());
    }

    @Test
    void submitRejectsInvalidOptionTwiceAndNonOwner() throws Exception {
        Attempt attempt = attemptUseCase.startAttempt(1, quiz.getId());

        assertThrows(ValidationException.class,
                () -> attemptUseCase.submitAttempt(1, attempt.getId(), Map.of(q1.getId(), 9999)));
        assertThrows(ValidationException.class,
                () -> attemptUseCase.submitAttempt(2, attempt.getId(), Map.of()));
        assertThrows(EntityNotFoundException.class, () -> attemptUseCase.submitAttempt(1, 999, Map.of()));

        attemptUseCase.submitAttempt(1, attempt.getId(), Map.of());
        assertThrows(ValidationException.class,
                () -> attemptUseCase.submitAttempt(1, attempt.getId(), Map.of()));
    }

    @Test
    void historyContainsOnlyFinishedAttemptsOfThisUser() throws Exception {
        Attempt finished = attemptUseCase.startAttempt(1, quiz.getId());
        attemptUseCase.submitAttempt(1, finished.getId(), Map.of());
        attemptUseCase.startAttempt(1, quiz.getId()); // belum selesai, tidak ikut riwayat

        assertEquals(1, attemptUseCase.getHistory(1).size());
        assertEquals(finished.getId(), attemptUseCase.getHistory(1).get(0).getId());
        assertTrue(attemptUseCase.getHistory(2).isEmpty());
    }

    @Test
    void getAttemptChecksOwnership() throws Exception {
        Attempt attempt = attemptUseCase.startAttempt(1, quiz.getId());

        assertEquals(attempt.getId(), attemptUseCase.getAttempt(1, attempt.getId()).getId());
        assertThrows(ValidationException.class, () -> attemptUseCase.getAttempt(2, attempt.getId()));
        assertThrows(EntityNotFoundException.class, () -> attemptUseCase.getAttempt(1, 999));
    }
}