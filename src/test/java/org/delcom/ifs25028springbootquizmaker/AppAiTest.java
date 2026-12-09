package org.delcom.ifs25028springbootquizmaker;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiNotConfiguredException;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizAiUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Dengan profil test, OPENAI_* kosong: AI terpasang tetapi menolak dengan pesan konfigurasi. */
@SpringBootTest
@ActiveProfiles("test")
class AppAiTest {

    @Autowired
    private QuizAiUseCase quizAiUseCase;

    @Test
    void aiIsWiredAndReportsMissingConfiguration() {
        assertThrows(AiNotConfiguredException.class,
                () -> quizAiUseCase.generateFromTopic("DNS", 3, Difficulty.MUDAH, null));
    }
}