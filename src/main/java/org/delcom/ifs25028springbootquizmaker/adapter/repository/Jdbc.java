package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;

/** Helper JDBC: satu-satunya tempat SQLException ditangkap dan koneksi dikelola. */
final class Jdbc {

    private static final String DB_ERROR = "Gagal mengakses database";

    /** Binder kosong untuk query tanpa parameter. */
    static final Binder NONE = ps -> { };

    @FunctionalInterface
    interface Query<R> {
        R run(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    interface Work<R> {
        R run(Connection connection) throws SQLException, EntityNotFoundException;
    }

    @FunctionalInterface
    interface Binder {
        void bind(PreparedStatement statement) throws SQLException;
    }

    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet resultSet) throws SQLException;
    }

    private Jdbc() {
    }

    /** Untuk pembacaan (tanpa transaksi). */
    static <R> R query(DataSource dataSource, Query<R> query) {
        try (Connection connection = dataSource.getConnection()) {
            return query.run(connection);
        } catch (SQLException e) {
            throw new RepositoryException(DB_ERROR, e);
        }
    }

    /** Untuk penulisan: semua langkah di dalam work di-commit bersama, atau di-rollback bersama. */
    static <R> R transaction(DataSource dataSource, Work<R> work) throws EntityNotFoundException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                R result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | EntityNotFoundException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RepositoryException(DB_ERROR, e);
        }
    }

    static <T> List<T> select(Connection connection, String sql, Binder binder, RowMapper<T> mapper)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (resultSet.next()) {
                    result.add(mapper.map(resultSet));
                }
                return result;
            }
        }
    }

    /** INSERT dan kembalikan id yang dibuat database (kolom pertama = id). */
    static int insert(Connection connection, String sql, Binder binder) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            binder.bind(statement);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** UPDATE/DELETE, mengembalikan jumlah baris yang terpengaruh. */
    static int update(Connection connection, String sql, Binder binder) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            return statement.executeUpdate();
        }
    }
}