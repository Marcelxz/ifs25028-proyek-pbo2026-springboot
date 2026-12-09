package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizRepository;

public class QuizRepository extends InMemoryRepository<Quiz> implements IQuizRepository {

    private int nextQuestionId = 1;
    private int nextOptionId = 1;

    @Override
    protected Integer getId(Quiz entity) {
        return entity.getId();
    }

    @Override
    protected void setId(Quiz entity, Integer id) {
        entity.setId(id);
    }

    /** Selain kuis, id soal dan opsi juga diisi (meniru perilaku database). */
    @Override
    public Quiz save(Quiz quiz) throws EntityNotFoundException {
        Quiz saved = super.save(quiz);
        for (Question question : saved.getQuestions()) {
            question.setQuizId(saved.getId());
            if (question.getId() == null) {
                question.setId(nextQuestionId++);
            }
            for (AnswerOption option : question.getOptions()) {
                option.setQuestionId(question.getId());
                if (option.getId() == null) {
                    option.setId(nextOptionId++);
                }
            }
        }
        return saved;
    }

    @Override
    public List<Quiz> findByUserId(int userId) {
        return findBy(quiz -> quiz.getUserId().equals(userId));
    }
}