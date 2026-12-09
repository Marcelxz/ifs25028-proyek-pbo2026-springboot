package org.delcom.ifs25028springbootquizmaker.domain.entity;

import java.util.List;

/** Soal hasil AI yang masih berupa draf (belum disimpan ke database). */
public record AiGeneratedQuestion(String text, QuestionType type, List<String> options,
                                  int correctIndex, String explanation, String source) {
}