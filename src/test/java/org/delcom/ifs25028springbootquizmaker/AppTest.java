package org.delcom.ifs25028springbootquizmaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.adapter.storage.FileStorage;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IUserRepository;
import org.delcom.ifs25028springbootquizmaker.usecase.AttemptUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.AuthUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.QuestionInput;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Smoke test: seluruh bean terangkai dengan profil test (H2), lalu satu alur lengkap. */
@SpringBootTest
@ActiveProfiles("test")
class AppTest {

    @Autowired
    private IUserRepository userRepository;
    @Autowired
    private AuthUseCase authUseCase;
    @Autowired
    private QuizUseCase quizUseCase;
    @Autowired
    private AttemptUseCase attemptUseCase;
    @Autowired
    private FileStorage fileStorage;

    @Test
    void contextLoadsAndRootAdminIsSeeded() throws Exception {
        User admin = userRepository.findByUsername("admin").orElseThrow();

        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals("admin", authUseCase.login("admin", "admin").getUsername());
        assertNotNull(fileStorage.getRoot());
    }

    @Test
    void registerCreateQuizAnswerAndGetScore() throws Exception {
        User student = authUseCase.register("mahasiswa1", "rahasia123", "Mahasiswa Satu");
        Quiz quiz = quizUseCase.createQuiz(student.getId(), "Java Dasar", "", "Java",
                Difficulty.MUDAH, null, null, QuizSource.MANUAL);
        Question question = quizUseCase.addQuestion(student.getId(), quiz.getId(), new QuestionInput(
                "Apa itu JVM?", QuestionType.PILIHAN_GANDA, "JVM menjalankan bytecode.",
                Difficulty.MUDAH, "Slide 3", List.of("Mesin virtual", "Compiler", "Editor", "Database"), 0));

        Attempt attempt = attemptUseCase.startAttempt(student.getId(), quiz.getId());
        Attempt result = attemptUseCase.submitAttempt(student.getId(), attempt.getId(),
                Map.of(question.getId(), question.getCorrectOption().getId()));

        assertEquals(100.0, result.getScore(), 0.001);
        assertEquals(1, attemptUseCase.getHistory(student.getId()).size());
        assertTrue(quizUseCase.listCategories(student, student.getId()).contains("Java"));
    }
}