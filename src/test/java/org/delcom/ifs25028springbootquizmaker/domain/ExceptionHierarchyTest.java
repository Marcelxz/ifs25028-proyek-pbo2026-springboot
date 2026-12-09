package org.delcom.ifs25028springbootquizmaker.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiNotConfiguredException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiRateLimitException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiTimeoutException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EmptyDocumentException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.FileTooLargeException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.UnsupportedFileException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

class ExceptionHierarchyTest {

    @Test
    void everyDomainExceptionKeepsItsMessage() {
        List<DomainException> all = List.of(
                new DomainException("a"),
                new EntityNotFoundException("b"),
                new ValidationException("c"),
                new UnsupportedFileException("d"),
                new FileTooLargeException("e"),
                new EmptyDocumentException("f"),
                new AiRateLimitException("g"),
                new AiTimeoutException("h"),
                new AiResponseException("i"),
                new AiNotConfiguredException("j"));

        assertEquals(List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"),
                all.stream().map(Throwable::getMessage).toList());
    }

    @Test
    void domainExceptionIsChecked() {
        // checked: kompiler memaksa pemanggil menanganinya
        assertFalse(RuntimeException.class.isAssignableFrom(DomainException.class));
    }
}