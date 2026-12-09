package org.delcom.ifs25028springbootquizmaker.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Hash password dengan SHA-256 (hex), sesuai ketentuan modul. */
public class PasswordHasher {

    private static final String DEFAULT_ALGORITHM = "SHA-256";

    private final String algorithm;

    public PasswordHasher() {
        this(DEFAULT_ALGORITHM);
    }

    /** Khusus pengujian: memungkinkan jalur "algoritma tidak tersedia" diuji. */
    PasswordHasher(String algorithm) {
        this.algorithm = algorithm;
    }

    public String hash(String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            byte[] bytes = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritma hash tidak tersedia: " + algorithm, e);
        }
    }

    public boolean matches(String rawPassword, String passwordHash) {
        return hash(rawPassword).equals(passwordHash);
    }
}