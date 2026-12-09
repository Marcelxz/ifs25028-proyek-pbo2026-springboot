package org.delcom.ifs25028springbootquizmaker.framework.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CookieSignerTest {

    private final CookieSigner signer = new CookieSigner("kunci-rahasia-untuk-test-1234567890");

    @Test
    void signedValueCanBeVerified() {
        assertEquals(42, signer.verify(signer.sign(42)).get());
    }

    @Test
    void tamperedIdIsRejected() {
        String signature = signer.sign(2).substring(2);
        assertTrue(signer.verify("1." + signature).isEmpty()); // coba menyamar jadi user 1
    }

    @Test
    void tamperedSignatureIsRejected() {
        assertTrue(signer.verify("1.abc123").isEmpty());
    }

    @Test
    void malformedValuesAreRejected() {
        assertTrue(signer.verify(null).isEmpty());
        assertTrue(signer.verify("tanpa-titik").isEmpty());
        assertTrue(signer.verify(".abc").isEmpty());
        assertTrue(signer.verify("").isEmpty());
    }

    @Test
    void differentSecretsDoNotAcceptEachOthersCookies() {
        CookieSigner other = new CookieSigner("kunci-lain-yang-berbeda-0987654321");
        assertTrue(other.verify(signer.sign(1)).isEmpty());
    }

    @Test
    void blankSecretGeneratesRandomKeyPerInstance() {
        CookieSigner first = new CookieSigner("");
        CookieSigner second = new CookieSigner(" ");

        assertEquals(1, first.verify(first.sign(1)).get());
        assertTrue(second.verify(first.sign(1)).isEmpty());
    }
}