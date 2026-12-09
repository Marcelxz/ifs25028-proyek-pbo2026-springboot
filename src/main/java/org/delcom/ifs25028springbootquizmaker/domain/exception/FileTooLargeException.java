package org.delcom.ifs25028springbootquizmaker.domain.exception;

public class FileTooLargeException extends DomainException {
    public FileTooLargeException(String message) {
        super(message);
    }
}