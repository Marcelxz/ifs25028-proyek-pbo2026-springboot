package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import javax.sql.DataSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IUserRepository;

public class JdbcUserRepository implements IUserRepository {

    private static final String COLUMNS = "id, username, password_hash, full_name, role, photo_path";
    private static final String INSERT =
            "INSERT INTO users (username, password_hash, full_name, role, photo_path) VALUES (?, ?, ?, ?, ?)";
    private static final String UPDATE =
            "UPDATE users SET username = ?, password_hash = ?, full_name = ?, role = ?, photo_path = ? WHERE id = ?";

    private final DataSource dataSource;

    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("full_name"), Role.valueOf(rs.getString("role")), rs.getString("photo_path"));
    }

    private static void bind(PreparedStatement ps, User user) throws SQLException {
        ps.setString(1, user.getUsername());
        ps.setString(2, user.getPasswordHash());
        ps.setString(3, user.getFullName());
        ps.setString(4, user.getRole().name());
        ps.setObject(5, user.getPhotoPath(), Types.VARCHAR);
    }

    @Override
    public User save(User user) throws EntityNotFoundException {
        return Jdbc.transaction(dataSource, connection -> {
            if (user.getId() == null) {
                user.setId(Jdbc.insert(connection, INSERT, ps -> bind(ps, user)));
            } else {
                int rows = Jdbc.update(connection, UPDATE, ps -> {
                    bind(ps, user);
                    ps.setInt(6, user.getId());
                });
                if (rows == 0) {
                    throw new EntityNotFoundException("Pengguna tidak ditemukan");
                }
            }
            return user;
        });
    }

    @Override
    public Optional<User> findById(Integer id) {
        return Jdbc.query(dataSource, connection -> Jdbc.select(connection,
                "SELECT " + COLUMNS + " FROM users WHERE id = ?",
                ps -> ps.setInt(1, id), JdbcUserRepository::map).stream().findFirst());
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return Jdbc.query(dataSource, connection -> Jdbc.select(connection,
                "SELECT " + COLUMNS + " FROM users WHERE username = ?",
                ps -> ps.setString(1, username), JdbcUserRepository::map).stream().findFirst());
    }

    @Override
    public List<User> findAll() {
        return Jdbc.query(dataSource, connection -> Jdbc.select(connection,
                "SELECT " + COLUMNS + " FROM users ORDER BY id", Jdbc.NONE, JdbcUserRepository::map));
    }

    @Override
    public List<User> findBy(Predicate<User> filter) {
        return findAll().stream().filter(filter).toList();
    }

    @Override
    public void deleteById(Integer id) throws EntityNotFoundException {
        Jdbc.transaction(dataSource, connection -> {
            if (Jdbc.update(connection, "DELETE FROM users WHERE id = ?", ps -> ps.setInt(1, id)) == 0) {
                throw new EntityNotFoundException("Pengguna tidak ditemukan");
            }
            return null;
        });
    }
}