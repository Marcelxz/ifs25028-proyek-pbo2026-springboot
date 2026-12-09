package org.delcom.ifs25028springbootquizmaker.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;

public interface IRepository<T, ID> {

    T save(T entity) throws EntityNotFoundException;

    Optional<T> findById(ID id);

    List<T> findAll();

    List<T> findBy(Predicate<T> filter);

    void deleteById(ID id) throws EntityNotFoundException;
}