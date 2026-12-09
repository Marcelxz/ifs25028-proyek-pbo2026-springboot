package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import org.junit.jupiter.api.Test;

class JsonTest {

    @Test
    void writeThenReadRoundTrips() throws Exception {
        Object parsed = Json.read(Json.write(Map.of("a", List.of(1, "dua"))));

        assertEquals("dua", Json.at(parsed, "a", 1));
        assertEquals(1, Json.at(parsed, "a", 0));
    }

    @Test
    void readRejectsInvalidJson() {
        assertThrows(AiResponseException.class, () -> Json.read("{bukan json"));
        assertThrows(AiResponseException.class, () -> Json.read(""));
    }

    @Test
    void atReturnsNullWhenPathDoesNotExist() throws Exception {
        Object parsed = Json.read("{\"a\":[1,2],\"b\":\"teks\"}");

        assertEquals(parsed, Json.at(parsed));                // jalur kosong = node itu sendiri
        assertNull(Json.at(parsed, "tidak-ada"));             // kunci tidak ada
        assertNull(Json.at(parsed, "a", 5));                  // indeks terlalu besar
        assertNull(Json.at(parsed, "a", -1));                 // indeks negatif
        assertNull(Json.at(parsed, "b", "x"));                // bukan objek
        assertNull(Json.at(parsed, "b", 0));                  // bukan daftar
        assertNull(Json.at(null, "a"));                       // node null
        assertNull(Json.at(parsed, 3.5));                     // tipe kunci tidak dikenal
    }
}