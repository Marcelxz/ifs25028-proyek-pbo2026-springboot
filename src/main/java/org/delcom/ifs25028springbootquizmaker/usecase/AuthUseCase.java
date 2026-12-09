package org.delcom.ifs25028springbootquizmaker.usecase;

import java.util.Optional;
import org.delcom.ifs25028springbootquizmaker.domain.PasswordHasher;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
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
        Optional<User> user = userRepository.findByUsername(username.trim());
        if (user.isEmpty() || !passwordHasher.matches(password, user.get().getPasswordHash())) {
            throw new ValidationException("Username atau password salah");
        }
        return user.get();
    }

    /** Dipanggil saat aplikasi start. Tidak membuat ulang admin bila sudah ada. */
    public void ensureRootAdmin(String username, String password) throws DomainException {
        if (userRepository.findByUsername(username).isPresent()) {
            return;
        }
        userRepository.save(new User(null, username, passwordHasher.hash(password),
                "Administrator", Role.ADMIN, null));
    }
}