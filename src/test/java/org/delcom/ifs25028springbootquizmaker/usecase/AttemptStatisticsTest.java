package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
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

class AttemptStatisticsTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-07T08:00:00Z"), ZoneId.of("UTC"));

    private QuizUseCase quizUseCase;
    private AttemptUseCase attemptUseCase;
    private Quiz quiz;
    private Question q1;
    private Question q2;
    private Question q3;

    @BeforeEach
    void setUp() throws Exception {
        QuizRepository quizRepository = new QuizRepository();
        quizUseCase = new QuizUseCase(quizRepository, clock);
        attemptUseCase = new AttemptUseCase(quizRepository, new AttemptRepository(), clock);

        quiz = quizUseCase.createQuiz(1, "Java Dasar", "", "Java", Difficulty.MUDAH, null, null,
                QuizSource.MANUAL);
        q1 = quizUseCase.addQuestion(1, quiz.getId(), input("Soal 1"));
        q2 = quizUseCase.addQuestion(1, quiz.getId(), input("Soal 2"));
        q3 = quizUseCase.addQuestion(1, quiz.getId(), input("Soal 3"));
    }

    private QuestionInput input(String text) {
        return new QuestionInput(text, QuestionType.PILIHAN_GANDA, "Penjelasan", Difficulty.MUDAH,
                null, List.of("A", "B", "C", "D"), 0);
    }

    private int answerFor(Question question, boolean correct) {
        if (correct) {
            return question.getCorrectOption().getId();
        }
        return question.getOptions().stream().filter(option -> !option.isCorrect()).findFirst().get().getId();
    }

    private void finishAttempt(boolean c1, boolean c2, boolean c3) throws Exception {
        Attempt attempt = attemptUseCase.startAttempt(1, quiz.getId());
        Map<Integer, Integer> answers = new HashMap<>();
        answers.put(q1.getId(), answerFor(q1, c1));
        answers.put(q2.getId(), answerFor(q2, c2));
        answers.put(q3.getId(), answerFor(q3, c3));
        attemptUseCase.submitAttempt(1, attempt.getId(), answers);
    }

    @Test
    void noFinishedAttemptsGivesEmptyStatistics() throws Exception {
        attemptUseCase.startAttempt(1, quiz.getId()); // belum selesai, tidak dihitung

        QuizStatistics stats = attemptUseCase.getStatistics(1, quiz.getId());

        assertEquals(0, stats.attemptCount());
        assertEquals(0.0, stats.averageScore(), 0.001);
        assertTrue(stats.mostMissed().isEmpty());
    }

    @Test
    void averageAndMostMissedAreComputedFromFinishedAttempts() throws Exception {
        finishAttempt(true, false, true);   // skor 66,67
        finishAttempt(true, false, false);  // skor 33,33

        QuizStatistics stats = attemptUseCase.getStatistics(1, quiz.getId());

        assertEquals(2, stats.attemptCount());
        assertEquals(50.0, stats.averageScore(), 0.001);
        // q1 selalu benar sehingga tidak masuk daftar
        assertEquals(2, stats.mostMissed().size());
        QuestionMiss first = stats.mostMissed().get(0);
        assertEquals(q2.getId(), first.questionId());
        assertEquals("Soal 2", first.questionText());
        assertEquals(2, first.missCount());
        assertEquals(2, first.answerCount());
        QuestionMiss second = stats.mostMissed().get(1);
        assertEquals(q3.getId(), second.questionId());
        assertEquals(1, second.missCount());
    }

    @Test
    void questionAddedAfterAttemptsIsNotListed() throws Exception {
        finishAttempt(true, false, true);
        quizUseCase.addQuestion(1, quiz.getId(), input("Soal baru"));

        QuizStatistics stats = attemptUseCase.getStatistics(1, quiz.getId());

        assertEquals(1, stats.mostMissed().size());
        assertEquals(q2.getId(), stats.mostMissed().get(0).questionId());
    }

    @Test
    void equalMissCountsAreOrderedByQuestionId() throws Exception {
        finishAttempt(false, false, true);

        QuizStatistics stats = attemptUseCase.getStatistics(1, quiz.getId());

        assertEquals(List.of(q1.getId(), q2.getId()),
                stats.mostMissed().stream().map(QuestionMiss::questionId).toList());
    }

    @Test
    void answersOfDeletedQuestionsAreIgnored() throws Exception {
        finishAttempt(false, true, true);
        quizUseCase.deleteQuestion(1, quiz.getId(), q1.getId());

        QuizStatistics stats = attemptUseCase.getStatistics(1, quiz.getId());

        assertEquals(1, stats.attemptCount());
        assertTrue(stats.mostMissed().isEmpty());
    }

    @Test
    void onlyTheOwnerCanSeeStatistics() {
        assertThrows(ValidationException.class, () -> attemptUseCase.getStatistics(2, quiz.getId()));
        assertThrows(EntityNotFoundException.class, () -> attemptUseCase.getStatistics(1, 999));
    }
}