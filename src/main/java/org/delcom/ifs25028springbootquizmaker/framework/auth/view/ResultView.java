package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.adapter.presenter.QuizPresenter;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AttemptAnswer;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.AttemptUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;

/** Hasil satu percobaan beserta review jawaban di /result/{attemptId}. */
@Route(value = "result", layout = MainLayout.class)
@PageTitle("Hasil Kuis | OtakOn")
public class ResultView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private static final double GOOD_SCORE = 80;
    private static final double OK_SCORE = 60;

    private final AuthSession authSession;
    private final QuizUseCase quizUseCase;
    private final AttemptUseCase attemptUseCase;
    private final QuizPresenter presenter;

    private Integer attemptId;

    public ResultView(AuthSession authSession, QuizUseCase quizUseCase, AttemptUseCase attemptUseCase,
                      QuizPresenter presenter) {
        getElement().setAttribute("role", "main");
        this.authSession = authSession;
        this.quizUseCase = quizUseCase;
        this.attemptUseCase = attemptUseCase;
        this.presenter = presenter;
        setAlignItems(Alignment.CENTER);
    }

    @Override
    public void setParameter(BeforeEvent event, Integer parameter) {
        this.attemptId = parameter;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User user = authSession.currentUser();
        if (user == null) {
            return; // MainLayout yang mengalihkan ke /login
        }
        Attempt attempt;
        Quiz quiz;
        try {
            attempt = attemptUseCase.getAttempt(user.getId(), attemptId);
            quiz = quizUseCase.getQuiz(user, attempt.getQuizId());
        } catch (DomainException e) {
            Toast.error(e.getMessage());
            event.forwardTo(HistoryView.class);
            return;
        }
        if (attempt.getFinishedAt() == null) {
            Toast.error("Percobaan ini belum diselesaikan");
            event.forwardTo(QuizView.class);
            return;
        }
        render(attempt, quiz);
    }

    private void render(Attempt attempt, Quiz quiz) {
        removeAll();
        int total = attempt.getAnswers().size();
        long correct = attempt.getAnswers().stream().filter(AttemptAnswer::isCorrect).count();
        long wrong = total - correct;
        double score = attempt.getScore();

        add(hero(attempt, quiz, correct, wrong, score), reviewPanel(quiz, attempt));
    }

    // ---------- ringkasan nilai ----------

    private PageCard hero(Attempt attempt, Quiz quiz, long correct, long wrong, double score) {
        Span scoreText = new Span(presenter.formatScore(score));
        scoreText.addClassName("ring-score");
        Span scoreLabel = new Span("Nilai");
        scoreLabel.addClassName("ring-label");
        Div inner = new Div(scoreText, scoreLabel);
        inner.addClassName("ring-inner");

        Div ring = new Div(inner);
        ring.addClassNames("score-ring", tier(score));
        double percent = Math.max(0, Math.min(100, score));
        ring.getStyle().set("--score", String.format(Locale.ROOT, "%.1f%%", percent));

        Span eyebrow = new Span("Hasil kuis");
        eyebrow.addClassName("result-eyebrow");
        H1 title = new H1(quiz.getTitle());
        title.addClassName("result-title");
        Span message = new Span(message(score));
        message.addClassName("result-message");

        Div stats = new Div(
                miniStat("Benar", String.valueOf(correct), "stat-good"),
                miniStat("Salah", String.valueOf(wrong), "stat-bad"),
                miniStat("Waktu", presenter.formatElapsed(attempt.getStartedAt(), attempt.getFinishedAt()),
                        "stat-time"));
        stats.addClassName("result-stats");

        Span finished = new Span("Selesai: " + presenter.formatDateTime(attempt.getFinishedAt()));
        finished.addClassName("result-finished");

        Button again = new Button("Kerjakan lagi", event ->
                UI.getCurrent().navigate(QuizPlayView.class, quiz.getId()));
        again.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button history = new Button("Riwayat", event -> UI.getCurrent().navigate(HistoryView.class));
        Button list = new Button("Daftar kuis", event -> UI.getCurrent().navigate(QuizView.class));
        Div actions = new Div(again, history, list);
        actions.addClassName("result-actions");

        Div info = new Div(eyebrow, title, message, stats, finished, actions);
        info.addClassName("result-info");

        PageCard hero = new PageCard(ring, info);
        hero.addClassName("result-hero");
        return hero;
    }

    private Div miniStat(String label, String value, String tone) {
        Span valueText = new Span(value);
        valueText.addClassName("mini-stat-value");
        Span labelText = new Span(label);
        labelText.addClassName("mini-stat-label");
        Div stat = new Div(valueText, labelText);
        stat.addClassNames("mini-stat", tone);
        return stat;
    }

    private String tier(double score) {
        if (score >= GOOD_SCORE) {
            return "tier-good";
        }
        return score >= OK_SCORE ? "tier-ok" : "tier-low";
    }

    private String message(double score) {
        if (score >= GOOD_SCORE) {
            return "Luar biasa! Pemahamanmu sudah kuat.";
        }
        if (score >= OK_SCORE) {
            return "Bagus, sedikit lagi menuju sempurna.";
        }
        return "Jangan menyerah. Pelajari review di bawah lalu coba lagi.";
    }

    // ---------- review jawaban ----------

    private PageCard reviewPanel(Quiz quiz, Attempt attempt) {
        VerticalLayout review = new VerticalLayout();
        review.setPadding(false);
        Map<Integer, Question> questions = new HashMap<>();
        quiz.getQuestions().forEach(question -> questions.put(question.getId(), question));
        int number = 0;
        for (AttemptAnswer answer : attempt.getAnswers()) {
            Question question = questions.get(answer.getQuestionId());
            if (question == null) {
                continue; // soal sudah dihapus setelah percobaan ini
            }
            review.add(reviewCard(++number, question, answer));
        }

        H2 reviewTitle = new H2("Review jawaban");
        reviewTitle.addClassName("section-title");
        PageCard panel = new PageCard(reviewTitle, review);
        panel.addClassName("medium");
        return panel;
    }

    private Div reviewCard(int number, Question question, AttemptAnswer answer) {
        Span num = new Span(String.valueOf(number));
        num.addClassName("review-num");
        Span pill = new Span(answer.isCorrect() ? "✔ Benar" : "✘ Salah");
        pill.addClassNames("review-pill", answer.isCorrect() ? "pill-correct" : "pill-wrong");
        Div head = new Div(num, pill);
        head.addClassName("review-head");

        Paragraph text = new Paragraph(question.getText());
        text.addClassName("review-question");

        Div card = new Div(head, text);
        card.add(answerLine("Jawaban Anda:", optionText(question, answer.getSelectedOptionId()),
                answer.isCorrect() ? "value-right" : "value-wrong"));
        if (!answer.isCorrect()) {
            card.add(answerLine("Jawaban benar:", question.getCorrectOption().getText(), "value-right"));
        }

        Div explanation = new Div(new Span("Penjelasan: " + question.getExplanation()));
        explanation.addClassName("review-explain");
        card.add(explanation);

        card.addClassNames("review-card", answer.isCorrect() ? "review-correct" : "review-wrong");
        return card;
    }

    private Div answerLine(String label, String value, String tone) {
        Span labelText = new Span(label);
        labelText.addClassName("answer-label");
        Span valueText = new Span(value);
        valueText.addClassNames("answer-value", tone);
        Div line = new Div(labelText, valueText);
        line.addClassName("answer-line");
        return line;
    }

    private String optionText(Question question, Integer optionId) {
        if (optionId == null) {
            return "Tidak dijawab";
        }
        for (AnswerOption option : question.getOptions()) {
            if (option.getId().equals(optionId)) {
                return option.getText();
            }
        }
        return "(opsi sudah diubah)";
    }
}