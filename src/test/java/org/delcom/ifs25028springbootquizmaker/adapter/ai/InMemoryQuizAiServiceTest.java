package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AiGeneratedQuestion;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.GenerationRequest;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiRateLimitException;
import org.junit.jupiter.api.Test;

class InMemoryQuizAiServiceTest {

    private final InMemoryQuizAiService service = new InMemoryQuizAiService();

    @Test
    void topicRequestGivesDeterministicQuestionsWithoutSource() throws Exception {
        GenerationRequest request = new GenerationRequest("DNS", null, 3, Difficulty.MUDAH, null);

        List<AiGeneratedQuestion> result = service.generateQuestions(request);

        assertEquals(3, result.size());
        assertEquals("Soal 1 tentang DNS", result.get(0).text());
        assertEquals(1, result.get(0).correctIndex());
        assertNull(result.get(0).source());
        assertSame(request, service.getLastRequest());
    }

    @Test
    void materialRequestGivesSourceLabels() throws Exception {
        GenerationRequest request = new GenerationRequest(null, "[Slide 1] isi", 2, Difficulty.SEDANG, null);

        List<AiGeneratedQuestion> result = service.generateQuestions(request);

        assertEquals("Slide 2", result.get(1).source());
        assertEquals("Soal 1 tentang materi", result.get(0).text());
    }

    @Test
    void canBeProgrammedToFail() {
        AiRateLimitException failure = new AiRateLimitException("habis");
        service.failWith(failure);

        AiRateLimitException thrown = assertThrows(AiRateLimitException.class, () -> service
                .generateQuestions(new GenerationRequest("DNS", null, 1, Difficulty.MUDAH, null)));
        assertSame(failure, thrown);
    }
}