package org.delcom.ifs25028springbootquizmaker.adapter.repository;

/** Kegagalan teknis database (koneksi putus, constraint dilanggar, dst). Unchecked karena tidak bisa dipulihkan view. */
public class RepositoryException extends RuntimeException {

    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}