package org.delcom.ifs25028springbootquizmaker.usecase;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;

/** Mengisi data contoh (kuis + soal) untuk akun admin agar aplikasi langsung bisa didemokan. */
public class SeedDataUseCase {

    private final QuizUseCase quizUseCase;

    public SeedDataUseCase(QuizUseCase quizUseCase) {
        this.quizUseCase = quizUseCase;
    }

    /** Hanya mengisi bila pemilik belum punya kuis; mengembalikan true bila data contoh dibuat. */
    public boolean seedSampleQuizzes(User owner) throws DomainException {
        if (!quizUseCase.listQuizzes(owner, owner.getId(), null, null, null, null).isEmpty()) {
            return false;
        }
        quizUseCase.createQuizWithQuestions(owner.getId(), "Dasar Pemrograman Berorientasi Objek",
                "Konsep inti PBO di Java: class, object, pewarisan, dan polimorfisme.", "Pemrograman",
                Difficulty.SEDANG, 10, null, QuizSource.MANUAL, List.of(
                        choice("Apa yang dimaksud dengan class di Java?", Difficulty.MUDAH,
                                "Class adalah cetak biru yang mendefinisikan atribut dan perilaku object.",
                                List.of("Cetak biru untuk membuat object", "Salinan dari sebuah object",
                                        "Nama lain dari variabel", "Perintah untuk menjalankan program"), 0),
                        choice("Kata kunci mana yang dipakai untuk pewarisan di Java?", Difficulty.MUDAH,
                                "Subclass mewarisi superclass dengan kata kunci extends.",
                                List.of("implements", "extends", "inherits", "super"), 1),
                        choice("Kemampuan satu method berperilaku berbeda pada subclass disebut?", Difficulty.SEDANG,
                                "Itu polimorfisme: method yang di-override dipilih berdasarkan tipe object sebenarnya.",
                                List.of("Enkapsulasi", "Abstraksi", "Polimorfisme", "Konkurensi"), 2),
                        trueFalse("Sebuah class di Java boleh mewarisi lebih dari satu class secara langsung.",
                                Difficulty.SEDANG,
                                "Java hanya mendukung pewarisan tunggal untuk class; banyak interface boleh diimplementasikan.",
                                1)));
        quizUseCase.createQuizWithQuestions(owner.getId(), "Pengetahuan Umum Teknologi",
                "Kuis ringan seputar internet dan perangkat sehari-hari.", "Umum",
                Difficulty.MUDAH, null, null, QuizSource.MANUAL, List.of(
                        choice("Singkatan HTTP adalah?", Difficulty.MUDAH,
                                "HTTP adalah protokol yang dipakai browser untuk meminta halaman web.",
                                List.of("HyperText Transfer Protocol", "High Transfer Text Process",
                                        "Hyper Terminal Tool Program", "Host Transfer Technical Protocol"), 0),
                        choice("Bagian komputer yang menyimpan data sementara saat program berjalan?", Difficulty.MUDAH,
                                "RAM menyimpan data yang sedang dipakai dan hilang ketika daya mati.",
                                List.of("Hard disk", "RAM", "Kartu grafis", "Power supply"), 1),
                        trueFalse("HTTPS mengenkripsi data yang dikirim antara browser dan server.",
                                Difficulty.MUDAH,
                                "HTTPS memakai TLS sehingga isi komunikasi tidak mudah disadap.", 0)));
        return true;
    }

    private static QuestionInput choice(String text, Difficulty difficulty, String explanation,
                                        List<String> options, int correctIndex) {
        return new QuestionInput(text, QuestionType.PILIHAN_GANDA, explanation, difficulty, null,
                options, correctIndex);
    }

    /** correctIndex 0 = Benar, 1 = Salah. */
    private static QuestionInput trueFalse(String text, Difficulty difficulty, String explanation,
                                           int correctIndex) {
        return new QuestionInput(text, QuestionType.BENAR_SALAH, explanation, difficulty, null,
                List.of(), correctIndex);
    }
}
