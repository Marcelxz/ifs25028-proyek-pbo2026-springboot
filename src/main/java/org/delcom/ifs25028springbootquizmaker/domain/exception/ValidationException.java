package org.delcom.ifs25028springbootquizmaker.domain.exception;

public class ValidationException extends DomainException {
    public ValidationException(String message) {
        super(message);
    }
}