package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AttemptAnswer;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IAttemptRepository;

public class AttemptRepository extends InMemoryRepository<Attempt> implements IAttemptRepository {

    private int nextAnswerId = 1;

    @Override
    protected Integer getId(Attempt entity) {
        return entity.getId();
    }

    @Override
    protected void setId(Attempt entity, Integer id) {
        entity.setId(id);
    }

    @Override
    public Attempt save(Attempt attempt) throws EntityNotFoundException {
        Attempt saved = super.save(attempt);
        for (AttemptAnswer answer : saved.getAnswers()) {
            answer.setAttemptId(saved.getId());
            if (answer.getId() == null) {
                answer.setId(nextAnswerId++);
            }
        }
        return saved;
    }

    @Override
    public List<Attempt> findByQuizId(int quizId) {
        return findBy(attempt -> attempt.getQuizId().equals(quizId));
    }
}