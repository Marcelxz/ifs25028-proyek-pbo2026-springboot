package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.QuizRepository;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuizUseCaseBulkCreateTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T08:00:00Z"), ZoneId.of("UTC"));
    private final User owner = new User(1, "owner", "h", "Owner", Role.USER, null);

    private QuizUseCase quizUseCase;

    @BeforeEach
    void setUp() {
        quizUseCase = new QuizUseCase(new QuizRepository(), clock);
    }

    private QuestionInput input(String text) {
        return new QuestionInput(text, QuestionType.PILIHAN_GANDA, "Penjelasan", Difficulty.MUDAH,
                "Slide 1", List.of("A", "B", "C", "D"), 0);
    }

    @Test
    void createsQuizWithAllQuestionsInOneSave() throws Exception {
        Quiz quiz = quizUseCase.createQuizWithQuestions(1, "Kuis AI", "desk", "Java", Difficulty.SEDANG,
                null, null, QuizSource.AI_TOPIK, List.of(input("Soal 1"), input("Soal 2")));

        assertNotNull(quiz.getId());
        assertEquals(2, quiz.getQuestions().size());
        assertNotNull(quiz.getQuestions().get(0).getId());
        assertEquals(QuizSource.AI_TOPIK, quiz.getSource());
        assertEquals(1, quizUseCase.listQuizzes(owner, 1, null, null, null, null).size());
    }

    @Test
    void rejectsMissingQuestions() {
        assertThrows(ValidationException.class, () -> quizUseCase.createQuizWithQuestions(1, "Kuis", "",
                "Java", Difficulty.MUDAH, null, null, QuizSource.MANUAL, null));
        assertThrows(ValidationException.class, () -> quizUseCase.createQuizWithQuestions(1, "Kuis", "",
                "Java", Difficulty.MUDAH, null, null, QuizSource.MANUAL, List.of()));
    }

    @Test
    void invalidQuestionOrQuizFieldsSaveNothing() throws Exception {
        assertThrows(ValidationException.class, () -> quizUseCase.createQuizWithQuestions(1, "Kuis", "",
                "Java", Difficulty.MUDAH, null, null, QuizSource.MANUAL,
                List.of(input("Soal valid"), input(" "))));
        assertThrows(ValidationException.class, () -> quizUseCase.createQuizWithQuestions(1, " ", "",
                "Java", Difficulty.MUDAH, null, null, QuizSource.MANUAL, List.of(input("Soal valid"))));

        assertTrue(quizUseCase.listQuizzes(owner, 1, null, null, null, null).isEmpty());
    }
}