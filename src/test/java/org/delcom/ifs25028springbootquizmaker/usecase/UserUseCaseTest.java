package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.delcom.ifs25028springbootquizmaker.adapter.repository.UserRepository;
import org.delcom.ifs25028springbootquizmaker.domain.PasswordHasher;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserUseCaseTest {

    private UserUseCase userUseCase;
    private int userId;
    private String oldHash;

    @BeforeEach
    void setUp() throws Exception {
        UserRepository repository = new UserRepository();
        PasswordHasher hasher = new PasswordHasher();
        AuthUseCase authUseCase = new AuthUseCase(repository, hasher);
        userUseCase = new UserUseCase(repository, hasher);
        User user = authUseCase.register("budi", "rahasia123", "Budi");
        userId = user.getId();
        oldHash = user.getPasswordHash();
    }

    @Test
    void listAndGetUser() throws Exception {
        assertEquals(1, userUseCase.listUsers().size());
        assertEquals("budi", userUseCase.getUser(userId).getUsername());
        assertThrows(EntityNotFoundException.class, () -> userUseCase.getUser(999));
    }

    @Test
    void updateProfileChangesNameAndPassword() throws Exception {
        User updated = userUseCase.updateProfile(userId, "  Budi Baru ", "passwordbaru");
        assertEquals("Budi Baru", updated.getFullName());
        assertNotEquals(oldHash, updated.getPasswordHash());
    }

    @Test
    void blankPasswordKeepsOldPassword() throws Exception {
        assertEquals(oldHash, userUseCase.updateProfile(userId, "Budi Baru", "").getPasswordHash());
        assertEquals(oldHash, userUseCase.updateProfile(userId, "Budi Baru", null).getPasswordHash());
    }

    @Test
    void invalidProfileDoesNotChangeAnything() throws Exception {
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(userId, " ", null));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(userId, "Nama Baru", "123"));

        User user = userUseCase.getUser(userId);
        assertEquals("Budi", user.getFullName());
        assertEquals(oldHash, user.getPasswordHash());
    }

    @Test
    void updatePhotoStoresPath() throws Exception {
        assertEquals("abc.png", userUseCase.updatePhoto(userId, "abc.png").getPhotoPath());
        assertThrows(EntityNotFoundException.class, () -> userUseCase.updatePhoto(999, "x.png"));
    }
}