package org.delcom.ifs25028springbootquizmaker.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.QuizRepository;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Role;
import org.delcom.ifs25028springbootquizmaker.domain.entity.SortOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EntityNotFoundException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuizUseCaseTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-24T08:00:00Z"), ZoneId.of("UTC"));
    private final User owner = new User(1, "owner", "h", "Owner", Role.USER, null);
    private final User other = new User(2, "other", "h", "Other", Role.USER, null);
    private final User admin = new User(3, "admin", "h", "Admin", Role.ADMIN, null);

    private QuizUseCase quizUseCase;

    @BeforeEach
    void setUp() {
        quizUseCase = new QuizUseCase(new QuizRepository(), clock);
    }

    private Quiz newQuiz(String title, String category, Difficulty difficulty) throws Exception {
        return quizUseCase.createQuiz(1, title, "deskripsi", category, difficulty, null, null, QuizSource.MANUAL);
    }

    private QuestionInput mcInput(String text) {
        return new QuestionInput(text, QuestionType.PILIHAN_GANDA, "Penjelasan", Difficulty.MUDAH,
                "Slide 3", List.of("A", "B", "C", "D"), 1);
    }

    // ---------- kuis ----------

    @Test
    void createQuizStoresTrimmedData() throws Exception {
        Quiz quiz = quizUseCase.createQuiz(1, "  Java Dasar ", null, " Java ", Difficulty.MUDAH, 30,
                null, QuizSource.AI_TOPIK);

        assertNotNull(quiz.getId());
        assertEquals("Java Dasar", quiz.getTitle());
        assertEquals("Java", quiz.getCategory());
        assertEquals("", quiz.getDescription());
        assertEquals(30, quiz.getDurationMinutes());
        assertEquals(QuizSource.AI_TOPIK, quiz.getSource());
        assertEquals(1, quiz.getUserId());
    }

    @Test
    void createQuizRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> quizUseCase.createQuiz(1, " ", "d", "Java",
                Difficulty.MUDAH, null, null, QuizSource.MANUAL));
        assertThrows(ValidationException.class, () -> quizUseCase.createQuiz(1, "x".repeat(501), "d", "Java",
                Difficulty.MUDAH, null, null, QuizSource.MANUAL));
        assertThrows(ValidationException.class, () -> quizUseCase.createQuiz(1, "Judul", "d", "",
                Difficulty.MUDAH, null, null, QuizSource.MANUAL));
        assertThrows(ValidationException.class, () -> quizUseCase.createQuiz(1, "Judul", "d", "Java",
                null, null, null, QuizSource.MANUAL));
        assertThrows(ValidationException.class, () -> quizUseCase.createQuiz(1, "Judul", "d", "Java",
                Difficulty.MUDAH, null, null, null));
        assertThrows(ValidationException.class, () -> quizUseCase.createQuiz(1, "Judul", "d", "Java",
                Difficulty.MUDAH, 0, null, QuizSource.MANUAL));
    }

    @Test
    void updateQuizChangesFieldsForOwnerOnly() throws Exception {
        Quiz quiz = newQuiz("Lama", "Java", Difficulty.MUDAH);

        Quiz updated = quizUseCase.updateQuiz(1, quiz.getId(), "Baru", "desk", "Database",
                Difficulty.SULIT, 45, "cover.png");
        assertEquals("Baru", updated.getTitle());
        assertEquals("Database", updated.getCategory());
        assertEquals(Difficulty.SULIT, updated.getDifficulty());
        assertEquals(45, updated.getDurationMinutes());
        assertEquals("cover.png", updated.getCoverPath());

        assertThrows(ValidationException.class, () -> quizUseCase.updateQuiz(2, quiz.getId(), "X", "d",
                "Java", Difficulty.MUDAH, null, null));
        assertThrows(ValidationException.class, () -> quizUseCase.updateQuiz(1, quiz.getId(), " ", "d",
                "Java", Difficulty.MUDAH, null, null));
        assertThrows(EntityNotFoundException.class, () -> quizUseCase.updateQuiz(1, 999, "X", "d",
                "Java", Difficulty.MUDAH, null, null));
    }

    @Test
    void deleteQuizOnlyByOwner() throws Exception {
        Quiz quiz = newQuiz("Java", "Java", Difficulty.MUDAH);
        assertThrows(ValidationException.class, () -> quizUseCase.deleteQuiz(2, quiz.getId()));

        quizUseCase.deleteQuiz(1, quiz.getId());
        assertThrows(EntityNotFoundException.class, () -> quizUseCase.getQuiz(owner, quiz.getId()));
    }

    @Test
    void getQuizAllowsOwnerAndAdminButNotOthers() throws Exception {
        Quiz quiz = newQuiz("Java", "Java", Difficulty.MUDAH);

        assertEquals(quiz.getId(), quizUseCase.getQuiz(owner, quiz.getId()).getId());
        assertEquals(quiz.getId(), quizUseCase.getQuiz(admin, quiz.getId()).getId());
        assertThrows(ValidationException.class, () -> quizUseCase.getQuiz(other, quiz.getId()));
    }

    @Test
    void listQuizzesFiltersAndSorts() throws Exception {
        newQuiz("Java Dasar", "Java", Difficulty.MUDAH);
        newQuiz("Basis Data", "Database", Difficulty.SULIT);
        newQuiz("Java Lanjut", "java", Difficulty.SULIT);

        assertEquals(3, quizUseCase.listQuizzes(owner, 1, null, null, null, null).size());
        assertEquals(3, quizUseCase.listQuizzes(owner, 1, " ", " ", null, null).size());
        assertEquals(2, quizUseCase.listQuizzes(owner, 1, "JAVA", null, null, null).size());
        assertEquals(1, quizUseCase.listQuizzes(owner, 1, null, "database", null, null).size());
        assertEquals(2, quizUseCase.listQuizzes(owner, 1, null, null, Difficulty.SULIT, null).size());
        assertEquals("Basis Data",
                quizUseCase.listQuizzes(owner, 1, null, null, null, SortOption.TITLE_ASC).get(0).getTitle());
        assertEquals("Java Lanjut",
                quizUseCase.listQuizzes(owner, 1, null, null, null, SortOption.TITLE_DESC).get(0).getTitle());
    }

    @Test
    void listQuizzesChecksPermission() throws Exception {
        newQuiz("Java", "Java", Difficulty.MUDAH);

        assertEquals(1, quizUseCase.listQuizzes(admin, 1, null, null, null, null).size());
        assertThrows(ValidationException.class,
                () -> quizUseCase.listQuizzes(other, 1, null, null, null, null));
        assertThrows(ValidationException.class, () -> quizUseCase.listCategories(other, 1));
    }

    @Test
    void listCategoriesReturnsDistinctSortedValues() throws Exception {
        newQuiz("A", "Java", Difficulty.MUDAH);
        newQuiz("B", "Database", Difficulty.MUDAH);
        newQuiz("C", "Java", Difficulty.MUDAH);

        assertEquals(List.of("Database", "Java"), quizUseCase.listCategories(owner, 1));
    }

    // ---------- soal ----------

    @Test
    void addMultipleChoiceQuestion() throws Exception {
        Quiz quiz = newQuiz("Java", "Java", Difficulty.MUDAH);
        Question question = quizUseCase.addQuestion(1, quiz.getId(), mcInput("  Apa itu JVM? "));

        assertNotNull(question.getId());
        assertEquals("Apa itu JVM?", question.getText());
        assertEquals("Slide 3", question.getSourceReference());
        assertEquals(4, question.getOptions().size());
        assertEquals("B", question.getCorrectOption().getText());
        assertEquals(1, quiz.getQuestions().size());
    }

    @Test
    void addTrueFalseQuestionCreatesFixedOptions() throws Exception {
        Quiz quiz = newQuiz("Java", "Java", Difficulty.MUDAH);
        QuestionInput input = new QuestionInput("Java kompilasi ke bytecode.", QuestionType.BENAR_SALAH,
                "Betul.", Difficulty.MUDAH, " ", null, 0);

        Question question = quizUseCase.addQuestion(1, quiz.getId(), input);

        assertEquals(List.of("Benar", "Salah"),
                question.getOptions().stream().map(o -> o.getText()).toList());
        assertEquals("Benar", question.getCorrectOption().getText());
        assertNull(question.getSourceReference());
    }

    @Test
    void addQuestionRejectsInvalidInput() throws Exception {
        Quiz quiz = newQuiz("Java", "Java", Difficulty.MUDAH);
        int id = quiz.getId();

        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id, mcInput(" ")));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id,
                new QuestionInput("S?", QuestionType.PILIHAN_GANDA, " ", Difficulty.MUDAH, null,
                        List.of("A", "B", "C", "D"), 0)));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id,
                new QuestionInput("S?", null, "P", Difficulty.MUDAH, null, List.of("A", "B", "C", "D"), 0)));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id,
                new QuestionInput("S?", QuestionType.PILIHAN_GANDA, "P", null, null,
                        List.of("A", "B", "C", "D"), 0)));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id,
                new QuestionInput("S?", QuestionType.PILIHAN_GANDA, "P", Difficulty.MUDAH, null,
                        List.of("A", "B", "C"), 0)));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id,
                new QuestionInput("S?", QuestionType.PILIHAN_GANDA, "P", Difficulty.MUDAH, null, null, 0)));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id,
                new QuestionInput("S?", QuestionType.PILIHAN_GANDA, "P", Difficulty.MUDAH, null,
                        List.of("A", "B", "C", " "), 0)));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id,
                new QuestionInput("S?", QuestionType.PILIHAN_GANDA, "P", Difficulty.MUDAH, null,
                        List.of("A", "B", "C", "D"), 4)));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(1, id,
                new QuestionInput("S?", QuestionType.PILIHAN_GANDA, "P", Difficulty.MUDAH, null,
                        List.of("A", "B", "C", "D"), -1)));
        assertThrows(ValidationException.class, () -> quizUseCase.addQuestion(2, id, mcInput("Soal")));
        assertTrue(quiz.getQuestions().isEmpty());
    }

    @Test
    void updateQuestionReplacesContentAndKeepsId() throws Exception {
        Quiz quiz = newQuiz("Java", "Java", Difficulty.MUDAH);
        Question original = quizUseCase.addQuestion(1, quiz.getId(), mcInput("Lama"));
        int questionId = original.getId();

        Question updated = quizUseCase.updateQuestion(1, quiz.getId(), questionId, mcInput("Baru"));

        assertEquals(questionId, updated.getId());
        assertEquals("Baru", quiz.getQuestions().get(0).getText());
        assertEquals(1, quiz.getQuestions().size());
        assertThrows(EntityNotFoundException.class,
                () -> quizUseCase.updateQuestion(1, quiz.getId(), 999, mcInput("X")));
        assertThrows(ValidationException.class,
                () -> quizUseCase.updateQuestion(1, quiz.getId(), questionId, mcInput(" ")));
    }

    @Test
    void deleteQuestionRemovesItOrThrows() throws Exception {
        Quiz quiz = newQuiz("Java", "Java", Difficulty.MUDAH);
        Question question = quizUseCase.addQuestion(1, quiz.getId(), mcInput("Soal"));

        assertThrows(EntityNotFoundException.class, () -> quizUseCase.deleteQuestion(1, quiz.getId(), 999));
        quizUseCase.deleteQuestion(1, quiz.getId(), question.getId());
        assertFalse(quiz.getQuestions().contains(question));
    }
}