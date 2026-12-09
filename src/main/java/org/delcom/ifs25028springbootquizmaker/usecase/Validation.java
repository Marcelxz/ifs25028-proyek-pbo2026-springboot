package org.delcom.ifs25028springbootquizmaker.usecase;

import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;

final class Validation {

    static final int NO_LIMIT = Integer.MAX_VALUE;
    static final int MIN_PASSWORD_LENGTH = 6;

    private Validation() {
    }

    /** Mengembalikan teks yang sudah di-trim, atau melempar ValidationException. */
    static String requireText(String value, String label, int maxLength) throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(label + " tidak boleh kosong");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(label + " maksimal " + maxLength + " karakter");
        }
        return trimmed;
    }

    static void requireNotNull(Object value, String label) throws ValidationException {
        if (value == null) {
            throw new ValidationException(label + " harus dipilih");
        }
    }

    static void requirePassword(String password) throws ValidationException {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password minimal " + MIN_PASSWORD_LENGTH + " karakter");
        }
    }

    static void requireOwner(Quiz quiz, int userId) throws ValidationException {
        if (!quiz.getUserId().equals(userId)) {
            throw new ValidationException("Anda tidak berhak mengakses kuis ini");
        }
    }
}