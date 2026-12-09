package org.delcom.ifs25028springbootquizmaker.adapter.presenter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;

/** Format teks untuk tampilan. Sengaja di luar entity (Prinsip 5 modul). */
public class QuizPresenter {

    private static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", ID);

    public String formatDateTime(LocalDateTime dateTime) {
        return DATE_TIME.format(dateTime);
    }

    public String formatDuration(Integer minutes) {
        return minutes == null ? "Tanpa batas waktu" : minutes + " menit";
    }

    public String formatScore(double score) {
        return String.format(ID, "%.1f%%", score);
    }

    public String formatQuestionCount(int count) {
        return count + " soal";
    }

    public String formatElapsed(LocalDateTime start, LocalDateTime end) {
        Duration duration = Duration.between(start, end);
        return duration.toMinutes() + " menit " + duration.toSecondsPart() + " detik";
    }

    public String formatType(QuestionType type) {
        return type == QuestionType.BENAR_SALAH ? "Benar/Salah" : "Pilihan ganda";
    }

    public String formatSource(QuizSource source) {
        return switch (source) {
            case MANUAL -> "Manual";
            case AI_TOPIK -> "AI (topik)";
            case AI_MATERI -> "AI (materi)";
        };
    }

    /** Contoh: success("Kuis", "dibuat") menjadi "Kuis berhasil dibuat". */
    public String success(String subject, String action) {
        return subject + " berhasil " + action;
    }
}