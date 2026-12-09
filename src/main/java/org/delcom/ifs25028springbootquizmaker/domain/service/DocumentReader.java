package org.delcom.ifs25028springbootquizmaker.domain.service;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EmptyDocumentException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.FileTooLargeException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.UnsupportedFileException;

public interface DocumentReader {

    List<PageText> read(String fileName, byte[] content)
            throws UnsupportedFileException, EmptyDocumentException, FileTooLargeException;
}