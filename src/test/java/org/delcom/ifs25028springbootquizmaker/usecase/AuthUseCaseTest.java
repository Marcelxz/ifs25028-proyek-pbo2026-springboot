package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
        authUseCase.ensureRootAdmin("admin", "admin");
        authUseCase.ensureRootAdmin("admin", "admin");

        assertEquals(1, userRepository.findAll().size());
        assertEquals(Role.ADMIN, userRepository.findByUsername("admin").get().getRole());
        assertEquals("admin", authUseCase.login("admin", "admin").getUsername());
    }
}