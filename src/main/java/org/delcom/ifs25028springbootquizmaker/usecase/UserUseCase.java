package org.delcom.ifs25028springbootquizmaker.usecase;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.PasswordHasher;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IUserRepository;

public class UserUseCase {

    private final IUserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public UserUseCase(IUserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    public List<User> listUsers() {
        return userRepository.findAll();
    }

    public User getUser(int id) throws EntityNotFoundException {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
    }

    /** newPassword boleh null/kosong, artinya password tidak diubah. */
    public User updateProfile(int id, String fullName, String newPassword) throws DomainException {
        User user = getUser(id);
        String validName = Validation.requireText(fullName, "Nama lengkap", 200);
        boolean changePassword = newPassword != null && !newPassword.isEmpty();
        if (changePassword) {
            Validation.requirePassword(newPassword);
        }
        // semua validasi lolos, baru data diubah
        user.setFullName(validName);
        if (changePassword) {
            user.setPasswordHash(passwordHasher.hash(newPassword));
        }
        return userRepository.save(user);
    }

    public User updatePhoto(int id, String photoPath) throws DomainException {
        User user = getUser(id);
        user.setPhotoPath(photoPath);
        return userRepository.save(user);
    }
}