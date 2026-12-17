package org.delcom.ifs25028springbootquizmaker.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    /** SHA-256 hex dari "abc": vektor uji standar, dipakai untuk hash format lama. */
    private static final String LEGACY_ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void hashUsesCurrentFormatWithRandomSalt() {
        String first = hasher.hash("rahasia123");
        String second = hasher.hash("rahasia123");

        assertTrue(first.startsWith("pbkdf2_sha256$210000$"));
        assertEquals(4, first.split("\\$").length);
        assertNotEquals(first, second); // salt acak: hash yang sama tidak pernah berulang
        assertFalse(hasher.needsUpgrade(first));
    }

    @Test
    void matchesComparesRawPasswordWithHash() {
        String hash = hasher.hash("rahasia123");
        assertTrue(hasher.matches("rahasia123", hash));
        assertFalse(hasher.matches("salah", hash));
    }

    @Test
    void legacySha256HashStillMatchesButNeedsUpgrade() {
        assertTrue(hasher.matches("abc", LEGACY_ABC));
        assertFalse(hasher.matches("abd", LEGACY_ABC));
        assertTrue(hasher.needsUpgrade(LEGACY_ABC));
    }

    @Test
    void malformedCurrentHashNeverMatches() {
        assertFalse(hasher.matches("abc", "pbkdf2_sha256$hanya-dua"));       // jumlah bagian salah
        assertFalse(hasher.matches("abc", "pbkdf2_sha256$x$AAAA$AAAA"));      // iterasi bukan angka
        assertFalse(hasher.matches("abc", "pbkdf2_sha256$1000$!!!$!!!"));     // Base64 rusak
        assertFalse(hasher.matches("abc", "pbkdf2_sha256$0$AAAA$AAAA"));      // iterasi tidak positif
    }

    @Test
    void unavailableAlgorithmFailsFast() {
        PasswordHasher broken = new PasswordHasher("ALGORITMA-TIDAK-ADA", 1000, "SHA-256");
        assertThrows(IllegalStateException.class, () -> broken.hash("apa saja"));
    }

    @Test
    void unavailableLegacyAlgorithmFailsFast() {
        PasswordHasher broken = new PasswordHasher("PBKDF2WithHmacSHA256", 1000, "ALGORITMA-TIDAK-ADA");
        assertThrows(IllegalStateException.class, () -> broken.matches("apa saja", LEGACY_ABC));
    }
}
