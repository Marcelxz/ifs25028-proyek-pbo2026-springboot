package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AttemptAnswer;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.Test;

class InMemoryRepositoryTest {

    private User newUser(Integer id, String username) {
        return new User(id, username, "hash", "Nama " + username, Role.USER, null);
    }

    @Test
    void saveAssignsIdAndFinders() throws Exception {
        UserRepository repo = new UserRepository();
        User saved = repo.save(newUser(null, "budi"));

        assertEquals(1, saved.getId());
        assertTrue(repo.findById(1).isPresent());
        assertTrue(repo.findById(99).isEmpty());
        assertEquals(1, repo.findAll().size());
        assertEquals(1, repo.findBy(u -> u.getUsername().equals("budi")).size());
        assertTrue(repo.findByUsername("budi").isPresent());
        assertTrue(repo.findByUsername("tidak-ada").isEmpty());
    }

    @Test
    void saveWithExistingIdUpdates() throws Exception {
        UserRepository repo = new UserRepository();
        User user = repo.save(newUser(null, "budi"));
        user.setFullName("Budi Baru");
        repo.save(user);

        assertEquals(1, repo.findAll().size());
        assertEquals("Budi Baru", repo.findById(1).get().getFullName());
    }

    @Test
    void saveWithUnknownIdThrows() {
        UserRepository repo = new UserRepository();
        assertThrows(EntityNotFoundException.class, () -> repo.save(newUser(99, "hantu")));
    }

    @Test
    void deleteRemovesOrThrows() throws Exception {
        UserRepository repo = new UserRepository();
        repo.save(newUser(null, "budi"));
        repo.deleteById(1);

        assertTrue(repo.findAll().isEmpty());
        assertThrows(EntityNotFoundException.class, () -> repo.deleteById(1));
    }

    @Test
    void quizRepositoryAssignsNestedIdsAndFindsByUser() throws Exception {
        QuizRepository repo = new QuizRepository();
        Quiz quiz = new Quiz(null, 7, "Java", "", "Java", Difficulty.MUDAH, null, null,
                QuizSource.MANUAL, LocalDateTime.of(2026, 11, 24, 8, 0));
        Question question = new Question(null, null, "Soal?", QuestionType.PILIHAN_GANDA,
                "Penjelasan", Difficulty.MUDAH, null);
        question.setOptions(List.of(
                new AnswerOption(null, null, 1, "A", true),
                new AnswerOption(null, null, 2, "B", false)));
        quiz.getQuestions().add(question);

        repo.save(quiz);
        repo.save(quiz); // simpan ulang: id yang sudah ada tidak boleh berubah

        assertNotNull(question.getId());
        assertEquals(quiz.getId(), question.getQuizId());
        assertEquals(question.getId(), question.getOptions().get(0).getQuestionId());
        assertEquals(1, question.getOptions().get(0).getId());
        assertEquals(2, question.getOptions().get(1).getId());
        assertEquals(1, repo.findByUserId(7).size());
        assertTrue(repo.findByUserId(8).isEmpty());
    }

    @Test
    void attemptRepositoryAssignsAnswerIdsAndFindsByQuiz() throws Exception {
        AttemptRepository repo = new AttemptRepository();
        Attempt attempt = new Attempt(null, 5, LocalDateTime.of(2026, 11, 24, 8, 0), null, 0);
        attempt.getAnswers().add(new AttemptAnswer(null, null, 1, 1, true));

        repo.save(attempt);
        repo.save(attempt); // simpan ulang

        assertEquals(attempt.getId(), attempt.getAnswers().get(0).getAttemptId());
        assertEquals(1, attempt.getAnswers().get(0).getId());
        assertEquals(1, repo.findByQuizId(5).size());
        assertTrue(repo.findByQuizId(6).isEmpty());
    }
}