package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizRepository;

/** Menyimpan Quiz bersama Question dan AnswerOption-nya dalam satu transaksi. */
public class JdbcQuizRepository implements IQuizRepository {

    private static final String QUIZ_COLUMNS = "id, user_id, title, description, category, difficulty, "
            + "duration_minutes, cover_path, source_type, created_at";
    private static final String INSERT_QUIZ = "INSERT INTO quizzes (user_id, title, description, category, "
            + "difficulty, duration_minutes, cover_path, source_type, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_QUIZ = "UPDATE quizzes SET user_id = ?, title = ?, description = ?, "
            + "category = ?, difficulty = ?, duration_minutes = ?, cover_path = ?, source_type = ?, "
            + "created_at = ? WHERE id = ?";

    private static final String QUESTION_COLUMNS =
            "id, quiz_id, question_text, question_type, explanation, difficulty, source_reference";
    private static final String INSERT_QUESTION = "INSERT INTO questions (quiz_id, question_text, "
            + "question_type, explanation, difficulty, source_reference) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_QUESTION = "UPDATE questions SET quiz_id = ?, question_text = ?, "
            + "question_type = ?, explanation = ?, difficulty = ?, source_reference = ? WHERE id = ?";

    private static final String OPTION_COLUMNS = "id, question_id, option_order, option_text, is_correct";
    private static final String INSERT_OPTION = "INSERT INTO answer_options (question_id, option_order, "
            + "option_text, is_correct) VALUES (?, ?, ?, ?)";

    private final DataSource dataSource;

    public JdbcQuizRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // ---------- mapping ----------

    private static Quiz mapQuiz(ResultSet rs) throws SQLException {
        return new Quiz(rs.getInt("id"), rs.getInt("user_id"), rs.getString("title"),
                rs.getString("description"), rs.getString("category"),
                Difficulty.valueOf(rs.getString("difficulty")),
                rs.getObject("duration_minutes", Integer.class), rs.getString("cover_path"),
                QuizSource.valueOf(rs.getString("source_type")),
                rs.getObject("created_at", LocalDateTime.class));
    }

    private static Question mapQuestion(ResultSet rs) throws SQLException {
        return new Question(rs.getInt("id"), rs.getInt("quiz_id"), rs.getString("question_text"),
                QuestionType.valueOf(rs.getString("question_type")), rs.getString("explanation"),
                Difficulty.valueOf(rs.getString("difficulty")), rs.getString("source_reference"));
    }

    private static AnswerOption mapOption(ResultSet rs) throws SQLException {
        return new AnswerOption(rs.getInt("id"), rs.getInt("question_id"), rs.getInt("option_order"),
                rs.getString("option_text"), rs.getBoolean("is_correct"));
    }

    private static void bindQuiz(PreparedStatement ps, Quiz quiz) throws SQLException {
        ps.setInt(1, quiz.getUserId());
        ps.setString(2, quiz.getTitle());
        ps.setString(3, quiz.getDescription());
        ps.setString(4, quiz.getCategory());
        ps.setString(5, quiz.getDifficulty().name());
        ps.setObject(6, quiz.getDurationMinutes(), Types.INTEGER);
        ps.setObject(7, quiz.getCoverPath(), Types.VARCHAR);
        ps.setString(8, quiz.getSource().name());
        ps.setObject(9, quiz.getCreatedAt(), Types.TIMESTAMP);
    }

    private static void bindQuestion(PreparedStatement ps, Question question) throws SQLException {
        ps.setInt(1, question.getQuizId());
        ps.setString(2, question.getText());
        ps.setString(3, question.getType().name());
        ps.setString(4, question.getExplanation());
        ps.setString(5, question.getDifficulty().name());
        ps.setObject(6, question.getSourceReference(), Types.VARCHAR);
    }

    // ---------- IRepository / IQuizRepository ----------

    @Override
    public Quiz save(Quiz quiz) throws EntityNotFoundException {
        return Jdbc.transaction(dataSource, connection -> {
            if (quiz.getId() == null) {
                quiz.setId(Jdbc.insert(connection, INSERT_QUIZ, ps -> bindQuiz(ps, quiz)));
            } else {
                int rows = Jdbc.update(connection, UPDATE_QUIZ, ps -> {
                    bindQuiz(ps, quiz);
                    ps.setInt(10, quiz.getId());
                });
                if (rows == 0) {
                    throw new EntityNotFoundException("Kuis tidak ditemukan");
                }
            }
            saveQuestions(connection, quiz);
            return quiz;
        });
    }

    @Override
    public Optional<Quiz> findById(Integer id) {
        return Jdbc.query(dataSource, connection ->
                selectQuizzes(connection, "WHERE id = ?", ps -> ps.setInt(1, id)).stream().findFirst());
    }

    @Override
    public List<Quiz> findAll() {
        return Jdbc.query(dataSource, connection -> selectQuizzes(connection, "", Jdbc.NONE));
    }

    @Override
    public List<Quiz> findBy(Predicate<Quiz> filter) {
        return findAll().stream().filter(filter).toList();
    }

    @Override
    public List<Quiz> findByUserId(int userId) {
        return Jdbc.query(dataSource, connection ->
                selectQuizzes(connection, "WHERE user_id = ?", ps -> ps.setInt(1, userId)));
    }

    /** Soal, opsi, dan percobaan ikut terhapus lewat ON DELETE CASCADE. */
    @Override
    public void deleteById(Integer id) throws EntityNotFoundException {
        Jdbc.transaction(dataSource, connection -> {
            if (Jdbc.update(connection, "DELETE FROM quizzes WHERE id = ?", ps -> ps.setInt(1, id)) == 0) {
                throw new EntityNotFoundException("Kuis tidak ditemukan");
            }
            return null;
        });
    }

    // ---------- membaca ----------

    private List<Quiz> selectQuizzes(Connection connection, String where, Jdbc.Binder binder)
            throws SQLException {
        List<Quiz> quizzes = Jdbc.select(connection,
                "SELECT " + QUIZ_COLUMNS + " FROM quizzes " + where + " ORDER BY id", binder,
                JdbcQuizRepository::mapQuiz);
        for (Quiz quiz : quizzes) {
            List<Question> questions = Jdbc.select(connection,
                    "SELECT " + QUESTION_COLUMNS + " FROM questions WHERE quiz_id = ? ORDER BY id",
                    ps -> ps.setInt(1, quiz.getId()), JdbcQuizRepository::mapQuestion);
            for (Question question : questions) {
                question.setOptions(Jdbc.select(connection,
                        "SELECT " + OPTION_COLUMNS + " FROM answer_options WHERE question_id = ? "
                                + "ORDER BY option_order",
                        ps -> ps.setInt(1, question.getId()), JdbcQuizRepository::mapOption));
            }
            quiz.setQuestions(questions);
        }
        return quizzes;
    }

    // ---------- menulis ----------

    private void saveQuestions(Connection connection, Quiz quiz) throws SQLException, EntityNotFoundException {
        deleteMissing(connection, "questions", "quiz_id", quiz.getId(),
                idsOf(quiz.getQuestions(), Question::getId));
        for (Question question : quiz.getQuestions()) {
            question.setQuizId(quiz.getId());
            if (question.getId() == null) {
                question.setId(Jdbc.insert(connection, INSERT_QUESTION, ps -> bindQuestion(ps, question)));
            } else {
                int rows = Jdbc.update(connection, UPDATE_QUESTION, ps -> {
                    bindQuestion(ps, question);
                    ps.setInt(7, question.getId());
                });
                if (rows == 0) {
                    throw new EntityNotFoundException("Soal tidak ditemukan");
                }
            }
            saveOptions(connection, question);
        }
    }

    /** Opsi yang sudah punya id tidak diubah (entity-nya memang tidak punya setter). */
    private void saveOptions(Connection connection, Question question) throws SQLException {
        deleteMissing(connection, "answer_options", "question_id", question.getId(),
                idsOf(question.getOptions(), AnswerOption::getId));
        for (AnswerOption option : question.getOptions()) {
            option.setQuestionId(question.getId());
            if (option.getId() == null) {
                option.setId(Jdbc.insert(connection, INSERT_OPTION, ps -> {
                    ps.setInt(1, option.getQuestionId());
                    ps.setInt(2, option.getPosition());
                    ps.setString(3, option.getText());
                    ps.setBoolean(4, option.isCorrect());
                }));
            }
        }
    }

    /** Menghapus baris anak di DB yang sudah tidak ada di objek (id tidak termasuk keptIds). */
    private void deleteMissing(Connection connection, String table, String parentColumn, int parentId,
                               Set<Integer> keptIds) throws SQLException {
        List<Integer> existingIds = Jdbc.select(connection,
                "SELECT id FROM " + table + " WHERE " + parentColumn + " = ?",
                ps -> ps.setInt(1, parentId), rs -> rs.getInt("id"));
        for (Integer existingId : existingIds) {
            if (!keptIds.contains(existingId)) {
                Jdbc.update(connection, "DELETE FROM " + table + " WHERE id = ?",
                        ps -> ps.setInt(1, existingId));
            }
        }
    }

    private static <T> Set<Integer> idsOf(List<T> items, Function<T, Integer> idGetter) {
        return items.stream().map(idGetter).filter(Objects::nonNull).collect(Collectors.toSet());
    }
}