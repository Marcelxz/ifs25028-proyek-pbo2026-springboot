package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcUserRepositoryTest {

    private JdbcUserRepository repo;

    @BeforeEach
    void setUp() {
        repo = new JdbcUserRepository(TestDb.create());
    }

    private User newUser(String username) {
        return new User(null, username, "hash", "Nama " + username, Role.USER, null);
    }

    @Test
    void saveInsertsAndLoadsAllFields() throws Exception {
        User saved = repo.save(new User(null, "budi", "hash123", "Budi", Role.ADMIN, "foto.png"));

        assertNotNull(saved.getId());
        User loaded = repo.findById(saved.getId()).get();
        assertEquals("budi", loaded.getUsername());
        assertEquals("hash123", loaded.getPasswordHash());
        assertEquals("Budi", loaded.getFullName());
        assertEquals(Role.ADMIN, loaded.getRole());
        assertEquals("foto.png", loaded.getPhotoPath());
    }

    @Test
    void nullPhotoIsStoredAsNull() throws Exception {
        User saved = repo.save(newUser("budi"));
        assertNull(repo.findById(saved.getId()).get().getPhotoPath());
    }

    @Test
    void saveWithIdUpdates() throws Exception {
        User user = repo.save(newUser("budi"));
        user.setFullName("Budi Baru");
        user.setPhotoPath("baru.png");
        repo.save(user);

        User loaded = repo.findById(user.getId()).get();
        assertEquals("Budi Baru", loaded.getFullName());
        assertEquals("baru.png", loaded.getPhotoPath());
        assertEquals(1, repo.findAll().size());
    }

    @Test
    void saveUnknownIdThrows() {
        assertThrows(EntityNotFoundException.class,
                () -> repo.save(new User(999, "hantu", "h", "Hantu", Role.USER, null)));
    }

    @Test
    void findersWork() throws Exception {
        repo.save(newUser("budi"));
        repo.save(newUser("ani"));

        assertTrue(repo.findById(999).isEmpty());
        assertTrue(repo.findByUsername("ani").isPresent());
        assertTrue(repo.findByUsername("tidak-ada").isEmpty());
        assertEquals(2, repo.findAll().size());
        assertEquals(1, repo.findBy(u -> u.getUsername().startsWith("b")).size());
    }

    @Test
    void deleteRemovesOrThrows() throws Exception {
        User user = repo.save(newUser("budi"));
        repo.deleteById(user.getId());

        assertTrue(repo.findAll().isEmpty());
        assertThrows(EntityNotFoundException.class, () -> repo.deleteById(user.getId()));
    }

    @Test
    void duplicateUsernameBecomesRepositoryException() throws Exception {
        repo.save(newUser("budi"));
        assertThrows(RepositoryException.class, () -> repo.save(newUser("budi")));
        assertEquals(1, repo.findAll().size());
    }

    @Test
    void brokenDatabaseBecomesRepositoryException() {
        JdbcUserRepository broken = new JdbcUserRepository(TestDb.broken());
        assertThrows(RepositoryException.class, () -> broken.findById(1));
        assertThrows(RepositoryException.class, () -> broken.save(newUser("budi")));
    }
}