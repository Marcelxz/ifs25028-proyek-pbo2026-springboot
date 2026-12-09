package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import javax.sql.DataSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AttemptAnswer;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IAttemptRepository;

public class JdbcAttemptRepository implements IAttemptRepository {

    private static final String ATTEMPT_COLUMNS = "id, quiz_id, started_at, finished_at, score";
    private static final String INSERT_ATTEMPT =
            "INSERT INTO attempts (quiz_id, started_at, finished_at, score) VALUES (?, ?, ?, ?)";
    private static final String UPDATE_ATTEMPT =
            "UPDATE attempts SET quiz_id = ?, started_at = ?, finished_at = ?, score = ? WHERE id = ?";
    private static final String ANSWER_COLUMNS = "id, attempt_id, question_id, selected_option_id, is_correct";
    private static final String INSERT_ANSWER = "INSERT INTO attempt_answers (attempt_id, question_id, "
            + "selected_option_id, is_correct) VALUES (?, ?, ?, ?)";

    private final DataSource dataSource;

    public JdbcAttemptRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static Attempt mapAttempt(ResultSet rs) throws SQLException {
        return new Attempt(rs.getInt("id"), rs.getInt("quiz_id"),
                rs.getObject("started_at", LocalDateTime.class),
                rs.getObject("finished_at", LocalDateTime.class), rs.getDouble("score"));
    }

    private static AttemptAnswer mapAnswer(ResultSet rs) throws SQLException {
        return new AttemptAnswer(rs.getInt("id"), rs.getInt("attempt_id"), rs.getInt("question_id"),
                rs.getObject("selected_option_id", Integer.class), rs.getBoolean("is_correct"));
    }

    private static void bindAttempt(PreparedStatement ps, Attempt attempt) throws SQLException {
        ps.setInt(1, attempt.getQuizId());
        ps.setObject(2, attempt.getStartedAt(), Types.TIMESTAMP);
        ps.setObject(3, attempt.getFinishedAt(), Types.TIMESTAMP);
        ps.setDouble(4, attempt.getScore());
    }

    @Override
    public Attempt save(Attempt attempt) throws EntityNotFoundException {
        return Jdbc.transaction(dataSource, connection -> {
            if (attempt.getId() == null) {
                attempt.setId(Jdbc.insert(connection, INSERT_ATTEMPT, ps -> bindAttempt(ps, attempt)));
            } else {
                int rows = Jdbc.update(connection, UPDATE_ATTEMPT, ps -> {
                    bindAttempt(ps, attempt);
                    ps.setInt(5, attempt.getId());
                });
                if (rows == 0) {
                    throw new EntityNotFoundException("Percobaan tidak ditemukan");
                }
            }
            // jawaban bersifat tetap: hanya yang belum punya id yang disimpan
            for (AttemptAnswer answer : attempt.getAnswers()) {
                answer.setAttemptId(attempt.getId());
                if (answer.getId() == null) {
                    answer.setId(Jdbc.insert(connection, INSERT_ANSWER, ps -> {
                        ps.setInt(1, answer.getAttemptId());
                        ps.setInt(2, answer.getQuestionId());
                        ps.setObject(3, answer.getSelectedOptionId(), Types.INTEGER);
                        ps.setBoolean(4, answer.isCorrect());
                    }));
                }
            }
            return attempt;
        });
    }

    @Override
    public Optional<Attempt> findById(Integer id) {
        return Jdbc.query(dataSource, connection ->
                selectAttempts(connection, "WHERE id = ?", ps -> ps.setInt(1, id)).stream().findFirst());
    }

    @Override
    public List<Attempt> findAll() {
        return Jdbc.query(dataSource, connection -> selectAttempts(connection, "", Jdbc.NONE));
    }

    @Override
    public List<Attempt> findBy(Predicate<Attempt> filter) {
        return findAll().stream().filter(filter).toList();
    }

    @Override
    public List<Attempt> findByQuizId(int quizId) {
        return Jdbc.query(dataSource, connection ->
                selectAttempts(connection, "WHERE quiz_id = ?", ps -> ps.setInt(1, quizId)));
    }

    @Override
    public void deleteById(Integer id) throws EntityNotFoundException {
        Jdbc.transaction(dataSource, connection -> {
            if (Jdbc.update(connection, "DELETE FROM attempts WHERE id = ?", ps -> ps.setInt(1, id)) == 0) {
                throw new EntityNotFoundException("Percobaan tidak ditemukan");
            }
            return null;
        });
    }

    private List<Attempt> selectAttempts(Connection connection, String where, Jdbc.Binder binder)
            throws SQLException {
        List<Attempt> attempts = Jdbc.select(connection,
                "SELECT " + ATTEMPT_COLUMNS + " FROM attempts " + where + " ORDER BY id", binder,
                JdbcAttemptRepository::mapAttempt);
        for (Attempt attempt : attempts) {
            attempt.setAnswers(Jdbc.select(connection,
                    "SELECT " + ANSWER_COLUMNS + " FROM attempt_answers WHERE attempt_id = ? ORDER BY id",
                    ps -> ps.setInt(1, attempt.getId()), JdbcAttemptRepository::mapAnswer));
        }
        return attempts;
    }
}