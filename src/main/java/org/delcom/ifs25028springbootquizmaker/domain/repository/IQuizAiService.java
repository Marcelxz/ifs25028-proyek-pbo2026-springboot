package org.delcom.ifs25028springbootquizmaker.domain.repository;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AiGeneratedQuestion;
import org.delcom.ifs25028springbootquizmaker.domain.entity.GenerationRequest;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;

/**
 * Port AI. Kegagalan dilaporkan sebagai AiRateLimitException, AiTimeoutException,
 * AiResponseException, atau AiNotConfiguredException (semuanya turunan DomainException).
 */
public interface IQuizAiService {

    List<AiGeneratedQuestion> generateQuestions(GenerationRequest request) throws DomainException;
}