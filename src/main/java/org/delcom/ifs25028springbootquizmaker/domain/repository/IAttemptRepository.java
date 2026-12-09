package org.delcom.ifs25028springbootquizmaker.domain.repository;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;

public interface IAttemptRepository extends IRepository<Attempt, Integer> {

    List<Attempt> findByQuizId(int quizId);
}