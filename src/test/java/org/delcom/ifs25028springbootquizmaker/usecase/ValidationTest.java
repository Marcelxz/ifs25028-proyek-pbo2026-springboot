package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

class ValidationTest {

    @Test
    void requireTextRejectsNullAndBlank() {
        assertThrows(ValidationException.class, () -> Validation.requireText(null, "Judul", 10));
        assertThrows(ValidationException.class, () -> Validation.requireText("   ", "Judul", 10));
    }

    @Test
    void requireTextRejectsTooLongAndTrimsValidValue() throws Exception {
        assertThrows(ValidationException.class, () -> Validation.requireText("abcdef", "Judul", 5));
        assertEquals("abc", Validation.requireText("  abc ", "Judul", 5));
    }

    @Test
    void requirePasswordNeedsAtLeastEightCharacters() throws Exception {
        assertThrows(ValidationException.class, () -> Validation.requirePassword(null));
        assertThrows(ValidationException.class, () -> Validation.requirePassword("1234567"));
        Validation.requirePassword("12345678");
    }
}
