package org.delcom.ifs25028springbootquizmaker.domain.repository;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;

public interface IQuizRepository extends IRepository<Quiz, Integer> {

    List<Quiz> findByUserId(int userId);
}