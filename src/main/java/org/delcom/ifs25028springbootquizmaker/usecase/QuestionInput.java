package org.delcom.ifs25028springbootquizmaker.usecase;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;

/** Data mentah satu soal dari form. Untuk BENAR_SALAH, optionTexts diabaikan (opsi dibuat otomatis). */
public record QuestionInput(String text, QuestionType type, String explanation, Difficulty difficulty,
                            String sourceReference, List<String> optionTexts, int correctIndex) {
}