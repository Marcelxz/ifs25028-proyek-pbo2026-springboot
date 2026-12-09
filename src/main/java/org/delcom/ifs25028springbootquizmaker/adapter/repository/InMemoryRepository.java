package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IRepository;

/** Basis repository in-memory (untuk unit test). Subclass hanya menjelaskan cara membaca/mengisi id. */
public abstract class InMemoryRepository<T> implements IRepository<T, Integer> {

    private final Map<Integer, T> data = new LinkedHashMap<>();
    private int nextId = 1;

    protected abstract Integer getId(T entity);

    protected abstract void setId(T entity, Integer id);

    @Override
    public T save(T entity) throws EntityNotFoundException {
        Integer id = getId(entity);
        if (id == null) {
            id = nextId++;
            setId(entity, id);
        } else if (!data.containsKey(id)) {
            throw new EntityNotFoundException("Data dengan id " + id + " tidak ditemukan");
        }
        data.put(id, entity);
        return entity;
    }

    @Override
    public Optional<T> findById(Integer id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(data.values());
    }

    @Override
    public List<T> findBy(Predicate<T> filter) {
        return data.values().stream().filter(filter).toList();
    }

    @Override
    public void deleteById(Integer id) throws EntityNotFoundException {
        if (data.remove(id) == null) {
            throw new EntityNotFoundException("Data dengan id " + id + " tidak ditemukan");
        }
    }
}