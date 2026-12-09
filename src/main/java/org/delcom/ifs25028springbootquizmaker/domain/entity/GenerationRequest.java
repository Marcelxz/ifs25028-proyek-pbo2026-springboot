package org.delcom.ifs25028springbootquizmaker.domain.entity;

/**
 * Permintaan membuat soal. sourceText null berarti soal dibuat dari topik;
 * jika terisi, soal hanya boleh dari teks itu. type null berarti campuran.
 */
public record GenerationRequest(String topic, String sourceText, int questionCount,
                                Difficulty difficulty, QuestionType type) {

    public boolean fromMaterial() {
        return sourceText != null;
    }
}