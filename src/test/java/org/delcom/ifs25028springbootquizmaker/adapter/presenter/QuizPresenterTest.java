package org.delcom.ifs25028springbootquizmaker.adapter.presenter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.junit.jupiter.api.Test;

class QuizPresenterTest {

    private final QuizPresenter presenter = new QuizPresenter();

    @Test
    void formatsDateTimeInIndonesian() {
        assertEquals("24 Nov 2026 08:05",
                presenter.formatDateTime(LocalDateTime.of(2026, 11, 24, 8, 5)));
    }

    @Test
    void formatsDuration() {
        assertEquals("Tanpa batas waktu", presenter.formatDuration(null));
        assertEquals("30 menit", presenter.formatDuration(30));
    }

    @Test
    void formatsScoreWithCommaDecimal() {
        assertEquals("50,0%", presenter.formatScore(50.0));
        assertEquals("66,7%", presenter.formatScore(200.0 / 3));
    }

    @Test
    void formatsQuestionCountElapsedAndMessage() {
        assertEquals("5 soal", presenter.formatQuestionCount(5));
        assertEquals("3 menit 5 detik", presenter.formatElapsed(
                LocalDateTime.of(2026, 11, 24, 8, 0, 0), LocalDateTime.of(2026, 11, 24, 8, 3, 5)));
        assertEquals("Kuis berhasil dibuat", presenter.success("Kuis", "dibuat"));
    }

    @Test
    void formatsQuestionTypeAndQuizSource() {
        assertEquals("Pilihan ganda", presenter.formatType(QuestionType.PILIHAN_GANDA));
        assertEquals("Benar/Salah", presenter.formatType(QuestionType.BENAR_SALAH));
        assertEquals("Manual", presenter.formatSource(QuizSource.MANUAL));
        assertEquals("AI (topik)", presenter.formatSource(QuizSource.AI_TOPIK));
        assertEquals("AI (materi)", presenter.formatSource(QuizSource.AI_MATERI));
    }
}