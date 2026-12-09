package org.delcom.ifs25028springbootquizmaker.domain.exception;

public class AiRateLimitException extends DomainException {
    public AiRateLimitException(String message) {
        super(message);
    }
}