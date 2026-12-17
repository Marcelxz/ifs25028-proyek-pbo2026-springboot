package org.delcom.ifs25028springbootquizmaker.domain;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash password dengan PBKDF2WithHmacSHA256 + salt acak + 210.000 iterasi (bawaan JDK, tanpa
 * dependency tambahan). Format tersimpan: {@code pbkdf2_sha256$iterasi$salt$hash} (Base64).
 *
 * Hash SHA-256 polos dari versi lama masih bisa diverifikasi supaya akun yang sudah ada tidak
 * terkunci; {@link #needsUpgrade(String)} memberi tahu bahwa hash itu harus diganti saat login.
 */
public class PasswordHasher {

    private static final String PBKDF2 = "PBKDF2WithHmacSHA256";
    private static final String LEGACY_ALGORITHM = "SHA-256";
    private static final String PREFIX = "pbkdf2_sha256";
    private static final String SEPARATOR = "$";
    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int PARTS = 4;

    private final String algorithm;
    private final int iterations;
    private final String legacyAlgorithm;
    private final SecureRandom random = new SecureRandom();

    public PasswordHasher() {
        this(PBKDF2, ITERATIONS, LEGACY_ALGORITHM);
    }

    /** Khusus pengujian: memungkinkan jalur "algoritma tidak tersedia" dan iterasi kecil diuji. */
    PasswordHasher(String algorithm, int iterations, String legacyAlgorithm) {
        this.algorithm = algorithm;
        this.iterations = iterations;
        this.legacyAlgorithm = legacyAlgorithm;
    }

    public String hash(String rawPassword) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        return String.join(SEPARATOR, PREFIX, String.valueOf(iterations),
                Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(derive(rawPassword, salt, iterations)));
    }

    public boolean matches(String rawPassword, String storedHash) {
        return isCurrentFormat(storedHash)
                ? matchesCurrent(rawPassword, storedHash)
                : matchesLegacy(rawPassword, storedHash);
    }

    /** True bila hash masih format lama (SHA-256 polos) dan sebaiknya dibuat ulang. */
    public boolean needsUpgrade(String storedHash) {
        return !isCurrentFormat(storedHash);
    }

    private static boolean isCurrentFormat(String storedHash) {
        return storedHash.startsWith(PREFIX + SEPARATOR);
    }

    private boolean matchesCurrent(String rawPassword, String storedHash) {
        String[] parts = storedHash.split("\\$", -1);
        if (parts.length != PARTS) {
            return false;
        }
        try {
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            return MessageDigest.isEqual(expected, derive(rawPassword, salt, Integer.parseInt(parts[1])));
        } catch (IllegalArgumentException e) {
            return false; // iterasi bukan angka, Base64 rusak, atau iterasi <= 0
        }
    }

    private boolean matchesLegacy(String rawPassword, String storedHash) {
        try {
            byte[] digest = MessageDigest.getInstance(legacyAlgorithm)
                    .digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(HexFormat.of().formatHex(digest).getBytes(StandardCharsets.UTF_8),
                    storedHash.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritma hash tidak tersedia: " + legacyAlgorithm, e);
        }
    }

    private byte[] derive(String rawPassword, byte[] salt, int iterationCount) {
        PBEKeySpec spec = new PBEKeySpec(rawPassword.toCharArray(), salt, iterationCount, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Algoritma hash tidak tersedia: " + algorithm, e);
        } finally {
            spec.clearPassword();
        }
    }
}
