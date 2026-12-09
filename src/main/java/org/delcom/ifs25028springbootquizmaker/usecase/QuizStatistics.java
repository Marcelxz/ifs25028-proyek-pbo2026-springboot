package org.delcom.ifs25028springbootquizmaker.usecase;

import java.util.List;

/** Ringkasan satu kuis: jumlah percobaan selesai, rata-rata skor, dan soal yang paling sering salah. */
public record QuizStatistics(int attemptCount, double averageScore, List<QuestionMiss> mostMissed) {
}