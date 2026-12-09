package org.delcom.ifs25028springbootquizmaker.framework.auth;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Menandatangani id user di cookie dengan HMAC-SHA256 supaya cookie tidak bisa dipalsukan.
 * Format nilai cookie: "{id}.{tandaTangan}".
 */
@Component
public class CookieSigner {

    private static final String ALGORITHM = "HmacSHA256";

    private final byte[] key;

    public CookieSigner(@Value("${app.session-secret:}") String secret) {
        if (secret.isBlank()) {
            // tanpa SESSION_SECRET: kunci acak per start, sesi cookie tidak bertahan setelah restart
            key = new byte[32];
            new SecureRandom().nextBytes(key);
        } else {
            key = secret.getBytes(StandardCharsets.UTF_8);
        }
    }

    public String sign(int userId) {
        String id = Integer.toString(userId);
        return id + "." + hmac(id);
    }

    /** Mengembalikan id user bila tanda tangan valid, atau kosong bila cookie rusak/dipalsukan. */
    public Optional<Integer> verify(String cookieValue) {
        if (cookieValue == null) {
            return Optional.empty();
        }
        int dot = cookieValue.indexOf('.');
        if (dot <= 0) {
            return Optional.empty();
        }
        String id = cookieValue.substring(0, dot);
        byte[] expected = hmac(id).getBytes(StandardCharsets.UTF_8);
        byte[] actual = cookieValue.substring(dot + 1).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(id));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private String hmac(String data) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key, ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC tidak tersedia", e);
        }
    }
}