package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcQuizRepositoryTest {

    private DataSource dataSource;
    private JdbcQuizRepository repo;
    private int userId;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = TestDb.create();
        userId = new JdbcUserRepository(dataSource)
                .save(new User(null, "budi", "h", "Budi", Role.USER, null)).getId();
        repo = new JdbcQuizRepository(dataSource);
    }

    private Quiz newQuiz() {
        return new Quiz(null, userId, "Java", "deskripsi", "Java", Difficulty.SEDANG, null, null,
                QuizSource.AI_MATERI, LocalDateTime.of(2026, 11, 24, 8, 0));
    }

    private Question newQuestion(String text) {
        Question question = new Question(null, null, text, QuestionType.PILIHAN_GANDA, "Penjelasan",
                Difficulty.MUDAH, "Slide 1");
        question.setOptions(new ArrayList<>(List.of(
                new AnswerOption(null, null, 1, "A", true),
                new AnswerOption(null, null, 2, "B", false),
                new AnswerOption(null, null, 3, "C", false),
                new AnswerOption(null, null, 4, "D", false))));
        return question;
    }

    private int count(String table) throws Exception {
        try (Connection connection = dataSource.getConnection();
             ResultSet rs = connection.createStatement().executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void saveAndLoadFullQuiz() throws Exception {
        Quiz quiz = newQuiz();
        quiz.getQuestions().add(newQuestion("Soal 1"));
        quiz.getQuestions().add(newQuestion("Soal 2"));
        repo.save(quiz);

        assertNotNull(quiz.getId());
        assertNotNull(quiz.getQuestions().get(0).getId());
        assertNotNull(quiz.getQuestions().get(0).getOptions().get(0).getId());

        Quiz loaded = repo.findById(quiz.getId()).get();
        assertEquals("Java", loaded.getTitle());
        assertEquals("deskripsi", loaded.getDescription());
        assertEquals(Difficulty.SEDANG, loaded.getDifficulty());
        assertEquals(QuizSource.AI_MATERI, loaded.getSource());
        assertEquals(LocalDateTime.of(2026, 11, 24, 8, 0), loaded.getCreatedAt());
        assertNull(loaded.getDurationMinutes());
        assertNull(loaded.getCoverPath());
        assertEquals(2, loaded.getQuestions().size());

        Question first = loaded.getQuestions().get(0);
        assertEquals("Soal 1", first.getText());
        assertEquals("Slide 1", first.getSourceReference());
        assertEquals(QuestionType.PILIHAN_GANDA, first.getType());
        assertEquals(4, first.getOptions().size());
        assertEquals("A", first.getOptions().get(0).getText());
        assertEquals("A", first.getCorrectOption().getText());
        assertEquals(4, first.getOptions().get(3).getPosition());
    }

    @Test
    void updateSyncsQuestionsAndKeepsUntouchedOptionIds() throws Exception {
        Quiz quiz = newQuiz();
        quiz.getQuestions().add(newQuestion("Soal 1"));
        quiz.getQuestions().add(newQuestion("Soal 2"));
        repo.save(quiz);
        int firstOptionId = quiz.getQuestions().get(0).getOptions().get(0).getId();
        int removedQuestionId = quiz.getQuestions().get(1).getId();

        quiz.setTitle("Java Lanjut");
        quiz.setDurationMinutes(45);
        quiz.setCoverPath("cover.png");
        quiz.getQuestions().get(0).setText("Soal 1 diubah");
        quiz.getQuestions().remove(1);
        quiz.getQuestions().add(newQuestion("Soal 3"));
        repo.save(quiz);

        Quiz loaded = repo.findById(quiz.getId()).get();
        assertEquals("Java Lanjut", loaded.getTitle());
        assertEquals(45, loaded.getDurationMinutes());
        assertEquals("cover.png", loaded.getCoverPath());
        assertEquals(2, loaded.getQuestions().size());
        assertEquals("Soal 1 diubah", loaded.getQuestions().get(0).getText());
        assertEquals("Soal 3", loaded.getQuestions().get(1).getText());
        assertEquals(firstOptionId, loaded.getQuestions().get(0).getOptions().get(0).getId());
        assertTrue(loaded.getQuestions().stream().noneMatch(q -> q.getId() == removedQuestionId));
        assertEquals(8, count("answer_options"));
    }

    @Test
    void replacingOptionsDeletesOldOnes() throws Exception {
        Quiz quiz = newQuiz();
        quiz.getQuestions().add(newQuestion("Soal 1"));
        repo.save(quiz);

        quiz.getQuestions().get(0).setOptions(new ArrayList<>(List.of(
                new AnswerOption(null, null, 1, "X", true),
                new AnswerOption(null, null, 2, "Y", false))));
        repo.save(quiz);

        Question loaded = repo.findById(quiz.getId()).get().getQuestions().get(0);
        assertEquals(2, loaded.getOptions().size());
        assertEquals("X", loaded.getCorrectOption().getText());
        assertEquals(2, count("answer_options"));
    }

    @Test
    void saveUnknownQuizThrows() {
        Quiz ghost = newQuiz();
        ghost.setId(999);
        assertThrows(EntityNotFoundException.class, () -> repo.save(ghost));
    }

    @Test
    void failedSaveRollsBackEverything() throws Exception {
        Quiz quiz = newQuiz();
        repo.save(quiz);

        quiz.setTitle("Berubah");
        quiz.getQuestions().add(new Question(999, null, "Soal hantu", QuestionType.BENAR_SALAH,
                "P", Difficulty.MUDAH, null));
        assertThrows(EntityNotFoundException.class, () -> repo.save(quiz));

        assertEquals("Java", repo.findById(quiz.getId()).get().getTitle());
    }

    @Test
    void foreignKeyViolationBecomesRepositoryException() {
        Quiz orphan = new Quiz(null, 9999, "Yatim", "", "Java", Difficulty.MUDAH, null, null,
                QuizSource.MANUAL, LocalDateTime.of(2026, 11, 24, 8, 0));
        assertThrows(RepositoryException.class, () -> repo.save(orphan));
    }

    @Test
    void deleteCascadesToQuestionsAndOptions() throws Exception {
        Quiz quiz = newQuiz();
        quiz.getQuestions().add(newQuestion("Soal 1"));
        repo.save(quiz);

        repo.deleteById(quiz.getId());

        assertTrue(repo.findById(quiz.getId()).isEmpty());
        assertEquals(0, count("questions"));
        assertEquals(0, count("answer_options"));
        assertThrows(EntityNotFoundException.class, () -> repo.deleteById(quiz.getId()));
    }

    @Test
    void findersWork() throws Exception {
        repo.save(newQuiz());
        repo.save(newQuiz());

        assertEquals(2, repo.findAll().size());
        assertEquals(2, repo.findByUserId(userId).size());
        assertTrue(repo.findByUserId(999).isEmpty());
        assertEquals(2, repo.findBy(q -> q.getCategory().equals("Java")).size());
        assertFalse(repo.findById(999).isPresent());
    }

    @Test
    void brokenDatabaseBecomesRepositoryException() {
        JdbcQuizRepository broken = new JdbcQuizRepository(TestDb.broken());
        assertThrows(RepositoryException.class, () -> broken.findAll());
        assertThrows(RepositoryException.class, () -> broken.save(newQuiz()));
    }
}