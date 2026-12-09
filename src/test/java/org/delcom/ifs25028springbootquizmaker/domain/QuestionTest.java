package org.delcom.ifs25028springbootquizmaker.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.junit.jupiter.api.Test;

class QuestionTest {

    private Question newQuestion() {
        return new Question(1, 1, "Apa itu JVM?", QuestionType.PILIHAN_GANDA, "Penjelasan",
                Difficulty.MUDAH, null);
    }

    @Test
    void settersUpdateFields() {
        Question question = newQuestion();
        question.setExplanation("Penjelasan baru");
        assertEquals("Penjelasan baru", question.getExplanation());
    }

    @Test
    void correctOptionIsNullWhenNoOptionOrNoneCorrect() {
        Question question = newQuestion();
        assertNull(question.getCorrectOption());
        question.setOptions(List.of());
        assertNull(question.getCorrectOption());
    }
}
