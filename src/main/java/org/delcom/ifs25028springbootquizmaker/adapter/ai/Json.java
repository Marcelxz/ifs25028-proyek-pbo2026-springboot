package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import java.util.List;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Pembungkus kecil Jackson 3. JSON dibaca sebagai Map/List/String/Number biasa. */
final class Json {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    static Object read(String text) throws AiResponseException {
        try {
            return MAPPER.readValue(text, Object.class);
        } catch (JacksonException e) {
            throw new AiResponseException("Respons AI bukan JSON yang valid");
        }
    }

    /**
     * Menelusuri struktur hasil read(): kunci String untuk objek, Integer untuk indeks daftar.
     * Mengembalikan null bila jalurnya tidak ada.
     */
    static Object at(Object node, Object... path) {
        Object current = node;
        for (Object key : path) {
            if (key instanceof String name && current instanceof Map<?, ?> map) {
                current = map.get(name);
            } else if (key instanceof Integer index && current instanceof List<?> list
                    && index >= 0 && index < list.size()) {
                current = list.get(index);
            } else {
                return null;
            }
        }
        return current;
    }
}