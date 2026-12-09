package org.delcom.ifs25028springbootquizmaker.usecase;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AttemptAnswer;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IAttemptRepository;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizRepository;

public class AttemptUseCase {

    /** Berapa soal teratas yang ditampilkan pada statistik "paling sering salah". */
    private static final int TOP_MISSED = 5;

    private final IQuizRepository quizRepository;
    private final IAttemptRepository attemptRepository;
    private final Clock clock;

    public AttemptUseCase(IQuizRepository quizRepository, IAttemptRepository attemptRepository, Clock clock) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.clock = clock;
    }

    public Attempt startAttempt(int userId, int quizId) throws DomainException {
        Quiz quiz = findOwnedQuiz(userId, quizId);
        if (quiz.getQuestions().isEmpty()) {
            throw new ValidationException("Kuis belum memiliki soal");
        }
        return attemptRepository.save(new Attempt(null, quizId, LocalDateTime.now(clock), null, 0));
    }

    /**
     * selectedOptions: peta idSoal -> idOpsi yang dipilih. Soal yang tidak ada di peta
     * dianggap tidak dijawab (salah).
     */
    public Attempt submitAttempt(int userId, int attemptId, Map<Integer, Integer> selectedOptions)
            throws DomainException {
        Attempt attempt = findAttempt(attemptId);
        Quiz quiz = findOwnedQuiz(userId, attempt.getQuizId());
        if (attempt.getFinishedAt() != null) {
            throw new ValidationException("Percobaan ini sudah selesai");
        }

        List<AttemptAnswer> answers = new ArrayList<>();
        int correctCount = 0;
        for (Question question : quiz.getQuestions()) {
            Integer selected = selectedOptions.get(question.getId());
            if (selected != null && question.getOptions().stream()
                    .noneMatch(option -> option.getId().equals(selected))) {
                throw new ValidationException("Opsi jawaban tidak valid");
            }
            boolean correct = selected != null && question.getCorrectOption().getId().equals(selected);
            if (correct) {
                correctCount++;
            }
            answers.add(new AttemptAnswer(null, attemptId, question.getId(), selected, correct));
        }

        attempt.setAnswers(answers);
        attempt.setScore(correctCount * 100.0 / quiz.getQuestions().size());
        attempt.setFinishedAt(LocalDateTime.now(clock));
        return attemptRepository.save(attempt);
    }

    /** Percobaan yang sudah selesai milik userId, terbaru di atas. */
    public List<Attempt> getHistory(int userId) {
        List<Attempt> result = new ArrayList<>();
        for (Quiz quiz : quizRepository.findByUserId(userId)) {
            result.addAll(attemptRepository.findByQuizId(quiz.getId()));
        }
        return result.stream()
                .filter(attempt -> attempt.getFinishedAt() != null)
                .sorted(Comparator.comparing(Attempt::getFinishedAt).reversed())
                .toList();
    }

    public Attempt getAttempt(int userId, int attemptId) throws DomainException {
        Attempt attempt = findAttempt(attemptId);
        findOwnedQuiz(userId, attempt.getQuizId());
        return attempt;
    }

    /**
     * Statistik satu kuis dari percobaan yang sudah selesai: jumlah, rata-rata skor, dan soal yang
     * paling sering dijawab salah. Jawaban untuk soal yang sudah dihapus diabaikan.
     */
    public QuizStatistics getStatistics(int userId, int quizId) throws DomainException {
        Quiz quiz = findOwnedQuiz(userId, quizId);
        List<Attempt> finished = attemptRepository.findByQuizId(quizId).stream()
                .filter(attempt -> attempt.getFinishedAt() != null)
                .toList();
        if (finished.isEmpty()) {
            return new QuizStatistics(0, 0.0, List.of());
        }
        double average = finished.stream().mapToDouble(Attempt::getScore).average().orElse(0.0);

        // idSoal -> {jumlah salah, jumlah jawaban}
        Map<Integer, int[]> counts = new HashMap<>();
        for (Attempt attempt : finished) {
            for (AttemptAnswer answer : attempt.getAnswers()) {
                int[] count = counts.computeIfAbsent(answer.getQuestionId(), id -> new int[2]);
                count[1]++;
                if (!answer.isCorrect()) {
                    count[0]++;
                }
            }
        }

        List<QuestionMiss> missed = new ArrayList<>();
        for (Question question : quiz.getQuestions()) {
            int[] count = counts.get(question.getId());
            if (count != null && count[0] > 0) {
                missed.add(new QuestionMiss(question.getId(), question.getText(), count[0], count[1]));
            }
        }
        missed.sort(Comparator.comparingInt(QuestionMiss::missCount).reversed()
                .thenComparingInt(QuestionMiss::questionId));
        return new QuizStatistics(finished.size(), average, missed.stream().limit(TOP_MISSED).toList());
    }

    private Attempt findAttempt(int attemptId) throws EntityNotFoundException {
        return attemptRepository.findById(attemptId)
                .orElseThrow(() -> new EntityNotFoundException("Percobaan tidak ditemukan"));
    }

    private Quiz findOwnedQuiz(int userId, int quizId) throws DomainException {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new EntityNotFoundException("Kuis tidak ditemukan"));
        Validation.requireOwner(quiz, userId);
        return quiz;
    }
}