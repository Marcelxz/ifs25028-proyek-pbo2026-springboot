package org.delcom.ifs25028springbootquizmaker.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.SortOption;
import org.junit.jupiter.api.Test;

class SortOptionTest {

    private Quiz quiz(String title, Difficulty difficulty, LocalDateTime createdAt) {
        return new Quiz(null, 1, title, "", "Umum", difficulty, null, null, QuizSource.MANUAL, createdAt);
    }

    private String firstTitle(SortOption option) {
        List<Quiz> quizzes = new ArrayList<>(List.of(
                quiz("Beta", Difficulty.SULIT, LocalDateTime.of(2026, 11, 1, 8, 0)),
                quiz("alpha", Difficulty.MUDAH, LocalDateTime.of(2026, 11, 2, 8, 0))));
        quizzes.sort(option.getComparator());
        return quizzes.get(0).getTitle();
    }

    @Test
    void everyOptionSortsAsDescribed() {
        assertEquals("alpha", firstTitle(SortOption.TITLE_ASC));
        assertEquals("Beta", firstTitle(SortOption.TITLE_DESC));
        assertEquals("alpha", firstTitle(SortOption.NEWEST));
        assertEquals("Beta", firstTitle(SortOption.OLDEST));
        assertEquals("alpha", firstTitle(SortOption.DIFFICULTY_ASC));
        assertEquals("Beta", firstTitle(SortOption.DIFFICULTY_DESC));
    }

    @Test
    void labelsAreAvailable() {
        for (SortOption option : SortOption.values()) {
            assertNotNull(option.getLabel());
        }
        for (Difficulty difficulty : Difficulty.values()) {
            assertNotNull(difficulty.getLabel());
        }
    }
}