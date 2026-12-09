package org.delcom.ifs25028springbootquizmaker.usecase;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.SortOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizRepository;

public class QuizUseCase {

    private static final int MAX_TITLE = 500;
    private static final int MAX_CATEGORY = 100;
    private static final int MC_OPTION_COUNT = 4;

    private final IQuizRepository quizRepository;
    private final Clock clock;

    public QuizUseCase(IQuizRepository quizRepository, Clock clock) {
        this.quizRepository = quizRepository;
        this.clock = clock;
    }

    // ---------- Kuis ----------

    public Quiz createQuiz(int userId, String title, String description, String category,
                           Difficulty difficulty, Integer durationMinutes, String coverPath,
                           QuizSource source) throws DomainException {
        return quizRepository.save(buildQuiz(userId, title, description, category, difficulty,
                durationMinutes, coverPath, source));
    }

    /**
     * Membuat kuis beserta semua soalnya dalam satu kali simpan. Semua data divalidasi dulu,
     * jadi bila ada satu soal tidak valid, tidak ada kuis setengah jadi yang tersimpan.
     */
    public Quiz createQuizWithQuestions(int userId, String title, String description, String category,
                                        Difficulty difficulty, Integer durationMinutes, String coverPath,
                                        QuizSource source, List<QuestionInput> inputs)
            throws DomainException {
        if (inputs == null || inputs.isEmpty()) {
            throw new ValidationException("Kuis harus memiliki minimal satu soal");
        }
        List<Question> questions = new ArrayList<>();
        for (QuestionInput input : inputs) {
            questions.add(buildQuestion(null, input));
        }
        Quiz quiz = buildQuiz(userId, title, description, category, difficulty, durationMinutes,
                coverPath, source);
        quiz.setQuestions(questions);
        return quizRepository.save(quiz);
    }

    public Quiz updateQuiz(int userId, int quizId, String title, String description, String category,
                           Difficulty difficulty, Integer durationMinutes, String coverPath)
            throws DomainException {
        Quiz quiz = findOwnedQuiz(userId, quizId);
        String validTitle = Validation.requireText(title, "Judul kuis", MAX_TITLE);
        String validCategory = Validation.requireText(category, "Kategori", MAX_CATEGORY);
        Validation.requireNotNull(difficulty, "Tingkat kesulitan");
        checkDuration(durationMinutes);
        quiz.setTitle(validTitle);
        quiz.setDescription(cleanDescription(description));
        quiz.setCategory(validCategory);
        quiz.setDifficulty(difficulty);
        quiz.setDurationMinutes(durationMinutes);
        quiz.setCoverPath(coverPath);
        return quizRepository.save(quiz);
    }

    public void deleteQuiz(int userId, int quizId) throws DomainException {
        findOwnedQuiz(userId, quizId);
        quizRepository.deleteById(quizId);
    }

    /** Pemilik atau ADMIN boleh membaca. */
    public Quiz getQuiz(User requester, int quizId) throws DomainException {
        Quiz quiz = findQuiz(quizId);
        if (!requester.isAdmin()) {
            Validation.requireOwner(quiz, requester.getId());
        }
        return quiz;
    }

    /**
     * Daftar kuis milik ownerId. Filter yang null/kosong diabaikan.
     * Pemilik atau ADMIN boleh melihat.
     */
    public List<Quiz> listQuizzes(User requester, int ownerId, String keyword, String category,
                                  Difficulty difficulty, SortOption sort) throws ValidationException {
        checkCanView(requester, ownerId);
        String key = keyword == null ? "" : keyword.trim().toLowerCase();
        SortOption order = sort == null ? SortOption.NEWEST : sort;
        return quizRepository.findByUserId(ownerId).stream()
                .filter(q -> key.isEmpty() || q.getTitle().toLowerCase().contains(key))
                .filter(q -> category == null || category.isBlank()
                        || q.getCategory().equalsIgnoreCase(category.trim()))
                .filter(q -> difficulty == null || q.getDifficulty() == difficulty)
                .sorted(order.getComparator())
                .toList();
    }

    /** Kategori unik milik ownerId, untuk isi dropdown filter. */
    public List<String> listCategories(User requester, int ownerId) throws ValidationException {
        checkCanView(requester, ownerId);
        return quizRepository.findByUserId(ownerId).stream()
                .map(Quiz::getCategory)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    // ---------- Soal ----------

    public Question addQuestion(int userId, int quizId, QuestionInput input) throws DomainException {
        Quiz quiz = findOwnedQuiz(userId, quizId);
        Question question = buildQuestion(null, input);
        quiz.getQuestions().add(question);
        quizRepository.save(quiz);
        return question;
    }

    public Question updateQuestion(int userId, int quizId, int questionId, QuestionInput input)
            throws DomainException {
        Quiz quiz = findOwnedQuiz(userId, quizId);
        int index = indexOfQuestion(quiz, questionId);
        Question question = buildQuestion(questionId, input);
        quiz.getQuestions().set(index, question);
        quizRepository.save(quiz);
        return question;
    }

    public void deleteQuestion(int userId, int quizId, int questionId) throws DomainException {
        Quiz quiz = findOwnedQuiz(userId, quizId);
        quiz.getQuestions().remove(indexOfQuestion(quiz, questionId));
        quizRepository.save(quiz);
    }

    // ---------- Helper privat ----------

    private Quiz buildQuiz(int userId, String title, String description, String category,
                           Difficulty difficulty, Integer durationMinutes, String coverPath,
                           QuizSource source) throws ValidationException {
        String validTitle = Validation.requireText(title, "Judul kuis", MAX_TITLE);
        String validCategory = Validation.requireText(category, "Kategori", MAX_CATEGORY);
        Validation.requireNotNull(difficulty, "Tingkat kesulitan");
        Validation.requireNotNull(source, "Sumber kuis");
        checkDuration(durationMinutes);
        return new Quiz(null, userId, validTitle, cleanDescription(description), validCategory,
                difficulty, durationMinutes, coverPath, source, LocalDateTime.now(clock));
    }

    private Quiz findQuiz(int quizId) throws EntityNotFoundException {
        return quizRepository.findById(quizId)
                .orElseThrow(() -> new EntityNotFoundException("Kuis tidak ditemukan"));
    }

    private Quiz findOwnedQuiz(int userId, int quizId) throws DomainException {
        Quiz quiz = findQuiz(quizId);
        Validation.requireOwner(quiz, userId);
        return quiz;
    }

    private void checkCanView(User requester, int ownerId) throws ValidationException {
        if (!requester.isAdmin() && !requester.getId().equals(ownerId)) {
            throw new ValidationException("Anda tidak berhak melihat kuis pengguna lain");
        }
    }

    private void checkDuration(Integer durationMinutes) throws ValidationException {
        if (durationMinutes != null && durationMinutes <= 0) {
            throw new ValidationException("Durasi harus lebih dari 0 menit");
        }
    }

    private String cleanDescription(String description) {
        return description == null ? "" : description.trim();
    }

    private int indexOfQuestion(Quiz quiz, int questionId) throws EntityNotFoundException {
        for (int i = 0; i < quiz.getQuestions().size(); i++) {
            if (quiz.getQuestions().get(i).getId().equals(questionId)) {
                return i;
            }
        }
        throw new EntityNotFoundException("Soal tidak ditemukan");
    }

    private Question buildQuestion(Integer id, QuestionInput input) throws ValidationException {
        String text = Validation.requireText(input.text(), "Teks soal", Validation.NO_LIMIT);
        String explanation = Validation.requireText(input.explanation(), "Penjelasan", Validation.NO_LIMIT);
        Validation.requireNotNull(input.type(), "Tipe soal");
        Validation.requireNotNull(input.difficulty(), "Tingkat kesulitan");

        List<String> optionTexts = new ArrayList<>();
        if (input.type() == QuestionType.BENAR_SALAH) {
            optionTexts.add("Benar");
            optionTexts.add("Salah");
        } else {
            if (input.optionTexts() == null || input.optionTexts().size() != MC_OPTION_COUNT) {
                throw new ValidationException("Soal pilihan ganda harus punya " + MC_OPTION_COUNT + " opsi");
            }
            for (String optionText : input.optionTexts()) {
                optionTexts.add(Validation.requireText(optionText, "Opsi jawaban", Validation.NO_LIMIT));
            }
        }
        if (input.correctIndex() < 0 || input.correctIndex() >= optionTexts.size()) {
            throw new ValidationException("Kunci jawaban tidak valid");
        }

        String reference = input.sourceReference() == null || input.sourceReference().isBlank()
                ? null : input.sourceReference().trim();
        Question question = new Question(id, null, text, input.type(), explanation,
                input.difficulty(), reference);
        List<AnswerOption> options = new ArrayList<>();
        for (int i = 0; i < optionTexts.size(); i++) {
            options.add(new AnswerOption(null, null, i + 1, optionTexts.get(i), i == input.correctIndex()));
        }
        question.setOptions(options);
        return question;
    }
}