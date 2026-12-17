package org.delcom.ifs25028springbootquizmaker.usecase;

import java.util.Optional;
import org.delcom.ifs25028springbootquizmaker.domain.PasswordHasher;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IUserRepository;

public class AuthUseCase {

    private final IUserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public AuthUseCase(IUserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    public User register(String username, String password, String fullName) throws DomainException {
        String validUsername = Validation.requireText(username, "Username", 100);
        String validFullName = Validation.requireText(fullName, "Nama lengkap", 200);
        Validation.requirePassword(password);
        if (userRepository.findByUsername(validUsername).isPresent()) {
            throw new ValidationException("Username sudah dipakai");
        }
        User user = new User(null, validUsername, passwordHasher.hash(password),
                validFullName, Role.USER, null);
        return userRepository.save(user);
    }

    /** Pesan error sengaja sama untuk username salah dan password salah. */
    public User login(String username, String password) throws ValidationException {
        Optional<User> found = userRepository.findByUsername(username.trim());
        if (found.isEmpty() || !passwordHasher.matches(password, found.get().getPasswordHash())) {
            throw new ValidationException("Username atau password salah");
        }
        User user = found.get();
        if (passwordHasher.needsUpgrade(user.getPasswordHash())) {
            upgradeHash(user, password);
        }
        return user;
    }

    /** Hash lama (SHA-256 polos) diganti hash baru yang bersalt saat pemiliknya berhasil login. */
    private void upgradeHash(User user, String password) throws ValidationException {
        user.setPasswordHash(passwordHasher.hash(password));
        try {
            userRepository.save(user);
        } catch (EntityNotFoundException e) {
            throw new ValidationException("Username atau password salah");
        }
    }

    /** Dipanggil saat aplikasi start. Tidak membuat ulang admin bila sudah ada; mengembalikan adminnya. */
    public User ensureRootAdmin(String username, String password) throws DomainException {
        Optional<User> existing = userRepository.findByUsername(username);
        if (existing.isPresent()) {
            return existing.get();
        }
        return userRepository.save(new User(null, username, passwordHasher.hash(password),
                "Administrator", Role.ADMIN, null));
    }
}