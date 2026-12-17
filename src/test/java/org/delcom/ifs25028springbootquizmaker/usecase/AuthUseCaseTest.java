package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.UserRepository;
import org.delcom.ifs25028springbootquizmaker.domain.PasswordHasher;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthUseCaseTest {

    private UserRepository userRepository;
    private AuthUseCase authUseCase;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        authUseCase = new AuthUseCase(userRepository, new PasswordHasher());
    }

    @Test
    void registerCreatesUserWithHashedPassword() throws Exception {
        User user = authUseCase.register("  budi  ", "rahasia123", "Budi Santoso");

        assertNotNull(user.getId());
        assertEquals("budi", user.getUsername());
        assertEquals(Role.USER, user.getRole());
        assertNotEquals("rahasia123", user.getPasswordHash());
    }

    @Test
    void registerRejectsDuplicateUsername() throws Exception {
        authUseCase.register("budi", "rahasia123", "Budi");
        ValidationException ex = assertThrows(ValidationException.class,
                () -> authUseCase.register("budi", "rahasia123", "Budi Lain"));
        assertEquals("Username sudah dipakai", ex.getMessage());
    }

    @Test
    void registerRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> authUseCase.register(" ", "rahasia123", "Budi"));
        assertThrows(ValidationException.class, () -> authUseCase.register("budi", "rahasia123", ""));
        assertThrows(ValidationException.class, () -> authUseCase.register("budi", "123", "Budi"));
        assertThrows(ValidationException.class, () -> authUseCase.register("budi", null, "Budi"));
    }

    @Test
    void loginSucceedsWithCorrectCredentials() throws Exception {
        authUseCase.register("budi", "rahasia123", "Budi");
        assertEquals("budi", authUseCase.login(" budi ", "rahasia123").getUsername());
    }

    @Test
    void loginFailsWithWrongPasswordOrUnknownUser() throws Exception {
        authUseCase.register("budi", "rahasia123", "Budi");
        assertThrows(ValidationException.class, () -> authUseCase.login("budi", "salah"));
        assertThrows(ValidationException.class, () -> authUseCase.login("hantu", "rahasia123"));
    }

    @Test
    void ensureRootAdminCreatesAdminOnlyOnce() throws Exception {
        User first = authUseCase.ensureRootAdmin("admin", "admin");
        User second = authUseCase.ensureRootAdmin("admin", "admin");

        assertEquals(first.getId(), second.getId());
        assertEquals(1, userRepository.findAll().size());
        assertEquals(Role.ADMIN, userRepository.findByUsername("admin").get().getRole());
        assertEquals("admin", authUseCase.login("admin", "admin").getUsername());
    }

    private static final String LEGACY_HASH_RAHASIA123 =
            "bee5688aea66a47460b19c76f8f199c6b9585eb726f8322b1429793863609ca2";

    @Test
    void loginUpgradesLegacySha256HashToSaltedHash() throws Exception {
        userRepository.save(new User(null, "lama", LEGACY_HASH_RAHASIA123, "Akun Lama", Role.USER, null));

        User user = authUseCase.login("lama", "rahasia123");

        assertTrue(user.getPasswordHash().startsWith("pbkdf2_sha256$"));
        assertEquals(user.getPasswordHash(), userRepository.findByUsername("lama").get().getPasswordHash());
        assertEquals("lama", authUseCase.login("lama", "rahasia123").getUsername()); // hash baru tetap valid
    }

    @Test
    void loginFailsWhenUserVanishesDuringHashUpgrade() {
        UserRepository vanishing = new UserRepository() {
            @Override
            public Optional<User> findByUsername(String username) {
                return Optional.of(new User(99, username, LEGACY_HASH_RAHASIA123, "Hantu", Role.USER, null));
            }
        };
        AuthUseCase useCase = new AuthUseCase(vanishing, new PasswordHasher());

        assertThrows(ValidationException.class, () -> useCase.login("hantu", "rahasia123"));
    }
}
