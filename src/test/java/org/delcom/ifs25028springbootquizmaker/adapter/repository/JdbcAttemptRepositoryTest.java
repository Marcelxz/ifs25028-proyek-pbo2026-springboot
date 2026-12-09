package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import javax.sql.DataSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AttemptAnswer;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcAttemptRepositoryTest {

    private final LocalDateTime start = LocalDateTime.of(2026, 11, 24, 8, 0);

    private JdbcAttemptRepository repo;
    private int quizId;

    @BeforeEach
    void setUp() throws Exception {
        DataSource dataSource = TestDb.create();
        int userId = new JdbcUserRepository(dataSource)
                .save(new User(null, "budi", "h", "Budi", Role.USER, null)).getId();
        quizId = new JdbcQuizRepository(dataSource).save(new Quiz(null, userId, "Java", "", "Java",
                Difficulty.MUDAH, null, null, QuizSource.MANUAL, start)).getId();
        repo = new JdbcAttemptRepository(dataSource);
    }

    @Test
    void saveUnfinishedThenFinishWithAnswers() throws Exception {
        Attempt attempt = repo.save(new Attempt(null, quizId, start, null, 0));
        assertNotNull(attempt.getId());
        assertNull(repo.findById(attempt.getId()).get().getFinishedAt());

        attempt.getAnswers().add(new AttemptAnswer(null, null, 11, 21, true));
        attempt.getAnswers().add(new AttemptAnswer(null, null, 12, null, false));
        attempt.setFinishedAt(start.plusMinutes(5));
        attempt.setScore(50.0);
        repo.save(attempt);
        repo.save(attempt); // simpan ulang: jawaban tidak boleh dobel

        Attempt loaded = repo.findById(attempt.getId()).get();
        assertEquals(start.plusMinutes(5), loaded.getFinishedAt());
        assertEquals(50.0, loaded.getScore(), 0.001);
        assertEquals(2, loaded.getAnswers().size());
        assertEquals(21, loaded.getAnswers().get(0).getSelectedOptionId());
        assertTrue(loaded.getAnswers().get(0).isCorrect());
        assertNull(loaded.getAnswers().get(1).getSelectedOptionId());
        assertEquals(loaded.getId(), loaded.getAnswers().get(1).getAttemptId());
    }

    @Test
    void findersWork() throws Exception {
        repo.save(new Attempt(null, quizId, start, null, 0));
        repo.save(new Attempt(null, quizId, start, null, 0));

        assertTrue(repo.findById(999).isEmpty());
        assertEquals(2, repo.findAll().size());
        assertEquals(2, repo.findByQuizId(quizId).size());
        assertTrue(repo.findByQuizId(999).isEmpty());
        assertEquals(2, repo.findBy(a -> a.getScore() == 0).size());
    }

    @Test
    void saveUnknownIdThrows() {
        assertThrows(EntityNotFoundException.class,
                () -> repo.save(new Attempt(999, quizId, start, null, 0)));
    }

    @Test
    void deleteRemovesOrThrows() throws Exception {
        Attempt attempt = repo.save(new Attempt(null, quizId, start, null, 0));
        repo.deleteById(attempt.getId());

        assertTrue(repo.findAll().isEmpty());
        assertThrows(EntityNotFoundException.class, () -> repo.deleteById(attempt.getId()));
    }
}