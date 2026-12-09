package org.delcom.ifs25028springbootquizmaker.usecase;

/** Satu soal beserta berapa kali dijawab salah dari seluruh jawaban yang masuk. */
public record QuestionMiss(int questionId, String questionText, int missCount, int answerCount) {
}