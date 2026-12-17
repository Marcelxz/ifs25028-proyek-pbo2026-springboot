package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.QuizRepository;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SeedDataUseCaseTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-15T08:00:00Z"), ZoneId.of("UTC"));
    private final User admin = new User(1, "admin", "h", "Administrator", Role.ADMIN, null);

    private QuizUseCase quizUseCase;
    private SeedDataUseCase seedDataUseCase;

    @BeforeEach
    void setUp() {
        quizUseCase = new QuizUseCase(new QuizRepository(), clock);
        seedDataUseCase = new SeedDataUseCase(quizUseCase);
    }

    @Test
    void seedsSampleQuizzesWithQuestionsForOwnerWithoutQuizzes() throws Exception {
        assertTrue(seedDataUseCase.seedSampleQuizzes(admin));

        List<Quiz> quizzes = quizUseCase.listQuizzes(admin, admin.getId(), null, null, null, null);
        assertEquals(2, quizzes.size());
        assertEquals(7, quizzes.stream().mapToInt(quiz -> quiz.getQuestions().size()).sum());
    }

    @Test
    void doesNotSeedAgainWhenOwnerAlreadyHasQuizzes() throws Exception {
        assertTrue(seedDataUseCase.seedSampleQuizzes(admin));
        assertFalse(seedDataUseCase.seedSampleQuizzes(admin));

        assertEquals(2, quizUseCase.listQuizzes(admin, admin.getId(), null, null, null, null).size());
    }
}
