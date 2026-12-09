package org.delcom.ifs25028springbootquizmaker.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void hashMatchesKnownSha256Vector() {
        // vektor uji standar SHA-256 untuk "abc"
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                hasher.hash("abc"));
    }

    @Test
    void matchesComparesRawPasswordWithHash() {
        String hash = hasher.hash("rahasia123");
        assertTrue(hasher.matches("rahasia123", hash));
        assertFalse(hasher.matches("salah", hash));
    }

    @Test
    void unavailableAlgorithmFailsFast() {
        PasswordHasher broken = new PasswordHasher("ALGORITMA-TIDAK-ADA");
        assertThrows(IllegalStateException.class, () -> broken.hash("apa saja"));
    }
}