package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import java.util.ArrayList;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AiGeneratedQuestion;
import org.delcom.ifs25028springbootquizmaker.domain.entity.GenerationRequest;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizAiService;

/** Stub AI tanpa jaringan. Hasilnya selalu sama; bisa diprogram untuk gagal. */
public class InMemoryQuizAiService implements IQuizAiService {

    private DomainException failure;
    private GenerationRequest lastRequest;

    public void failWith(DomainException failure) {
        this.failure = failure;
    }

    public GenerationRequest getLastRequest() {
        return lastRequest;
    }

    @Override
    public List<AiGeneratedQuestion> generateQuestions(GenerationRequest request) throws DomainException {
        lastRequest = request;
        if (failure != null) {
            throw failure;
        }
        String subject = request.fromMaterial() ? "materi" : request.topic();
        List<AiGeneratedQuestion> result = new ArrayList<>();
        for (int i = 1; i <= request.questionCount(); i++) {
            result.add(new AiGeneratedQuestion("Soal " + i + " tentang " + subject,
                    QuestionType.PILIHAN_GANDA, List.of("Opsi A", "Opsi B", "Opsi C", "Opsi D"),
                    i % 4, "Penjelasan soal " + i, request.fromMaterial() ? "Slide " + i : null));
        }
        return result;
    }
}