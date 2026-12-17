package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.radiobutton.RadioGroupVariant;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.shared.Registration;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.adapter.presenter.QuizPresenter;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.AttemptUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;

/**
 * Mengerjakan kuis di /play/{quizId}. Tahap 1: layar mulai (opsi acak). Tahap 2: semua soal
 * dalam satu halaman, dengan timer server (polling) bila kuis punya durasi.
 */
@Route(value = "play", layout = MainLayout.class)
@PageTitle("Kerjakan Kuis | OtakOn")
public class QuizPlayView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private static final int POLL_INTERVAL_MS = 1000;
    private static final long WARNING_SECONDS = 60;

    private final AuthSession authSession;
    private final QuizUseCase quizUseCase;
    private final AttemptUseCase attemptUseCase;
    private final QuizPresenter presenter;
    private final Clock clock;

    private final Map<Integer, Integer> selected = new HashMap<>(); // idSoal -> idOpsi
    private final Span progressLabel = new Span();
    private final Span timerLabel = new Span();

    private Integer quizId;
    private User user;
    private Quiz quiz;
    private Attempt attempt;
    private int totalQuestions;
    private LocalDateTime deadline;
    private Registration pollRegistration;

    public QuizPlayView(AuthSession authSession, QuizUseCase quizUseCase, AttemptUseCase attemptUseCase,
                        QuizPresenter presenter, Clock clock) {
        getElement().setAttribute("role", "main");
        this.authSession = authSession;
        this.quizUseCase = quizUseCase;
        this.attemptUseCase = attemptUseCase;
        this.presenter = presenter;
        this.clock = clock;
        setAlignItems(Alignment.CENTER);
    }

    @Override
    public void setParameter(BeforeEvent event, Integer parameter) {
        this.quizId = parameter;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        user = authSession.currentUser();
        if (user == null) {
            return; // MainLayout yang mengalihkan ke /login
        }
        try {
            quiz = quizUseCase.getQuiz(user, quizId);
        } catch (DomainException e) {
            Toast.error(e.getMessage());
            event.forwardTo(QuizView.class);
            return;
        }
        if (!quiz.getUserId().equals(user.getId())) {
            Toast.error("Hanya pemilik kuis yang dapat mengerjakannya");
            event.forwardTo(QuizView.class);
            return;
        }
        stopTimer(UI.getCurrent());
        selected.clear();
        attempt = null;
        showStart();
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        stopTimer(detachEvent.getUI());
        super.onDetach(detachEvent);
    }

    // ---------- tahap 1: layar mulai ----------

    private void showStart() {
        removeAll();
        Checkbox shuffle = new Checkbox("Acak urutan soal dan opsi jawaban");
        Button start = new Button("Mulai", event -> start(shuffle.getValue()));
        start.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        start.setEnabled(!quiz.getQuestions().isEmpty());

        PageCard card = new PageCard(new H1(quiz.getTitle()),
                new Span(presenter.formatQuestionCount(quiz.getQuestions().size()) + " · "
                        + presenter.formatDuration(quiz.getDurationMinutes())));
        if (quiz.getQuestions().isEmpty()) {
            card.add(new Span("Kuis ini belum punya soal."));
        }
        if (quiz.getDurationMinutes() != null) {
            card.add(new Span("Waktu berjalan sejak tombol Mulai ditekan. Bila habis, jawaban "
                    + "dikumpulkan otomatis."));
        }
        card.add(shuffle, start, new RouterLink("← Kembali ke daftar kuis", QuizView.class));
        card.addClassName("start-card");
        add(card);
    }

    private void start(boolean shuffle) {
        try {
            attempt = attemptUseCase.startAttempt(user.getId(), quizId);
        } catch (DomainException e) {
            Toast.error(e.getMessage());
            return;
        }
        showQuestions(shuffle);
        startTimer();
    }

    // ---------- tahap 2: soal ----------

    private void showQuestions(boolean shuffle) {
        removeAll();
        List<Question> questions = new ArrayList<>(quiz.getQuestions());
        if (shuffle) {
            Collections.shuffle(questions);
        }
        totalQuestions = questions.size();

        VerticalLayout list = new VerticalLayout();
        list.setPadding(false);
        list.setWidthFull();
        int number = 1;
        for (Question question : questions) {
            list.add(questionCard(number++, question, shuffle));
        }

        Span title = new Span(quiz.getTitle());
        title.addClassName("play-title");
        HorizontalLayout bar = new HorizontalLayout(title, progressLabel, timerLabel);
        bar.addClassName("play-bar");
        bar.setWidthFull();
        bar.setAlignItems(Alignment.CENTER);
        bar.setJustifyContentMode(JustifyContentMode.BETWEEN);
        updateProgress();

        Button submit = new Button("Kumpulkan jawaban", event -> confirmSubmit());
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        VerticalLayout column = new VerticalLayout(bar, list, submit);
        column.setPadding(false);
        column.addClassName("play-column");
        add(column);
    }

    private Div questionCard(int number, Question question, boolean shuffle) {
        Span numberLabel = new Span("Soal " + number);
        numberLabel.addClassName("question-number");

        List<AnswerOption> options = new ArrayList<>(question.getOptions());
        if (shuffle && question.getType() == QuestionType.PILIHAN_GANDA) {
            Collections.shuffle(options); // BENAR_SALAH tetap berurutan
        }
        RadioButtonGroup<AnswerOption> group = new RadioButtonGroup<>();
        group.setItems(options);
        group.setItemLabelGenerator(AnswerOption::getText);
        group.addThemeVariants(RadioGroupVariant.LUMO_VERTICAL);
        group.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                selected.put(question.getId(), event.getValue().getId());
                updateProgress();
            }
        });

        Div card = new Div(numberLabel, new Paragraph(question.getText()), group);
        card.addClassName("question-card");
        return card;
    }

    private void updateProgress() {
        progressLabel.setText("Terjawab " + selected.size() + " dari " + totalQuestions);
    }

    // ---------- timer (polling server) ----------

    private void startTimer() {
        if (quiz.getDurationMinutes() == null) {
            timerLabel.setVisible(false);
            return;
        }
        deadline = attempt.getStartedAt().plusMinutes(quiz.getDurationMinutes());
        timerLabel.setVisible(true);
        updateTimerLabel(remainingSeconds());
        UI ui = UI.getCurrent();
        ui.setPollInterval(POLL_INTERVAL_MS);
        pollRegistration = ui.addPollListener(event -> tick());
    }

    private long remainingSeconds() {
        return Duration.between(LocalDateTime.now(clock), deadline).getSeconds();
    }

    private void tick() {
        long remaining = remainingSeconds();
        if (remaining <= 0) {
            Toast.error("Waktu habis. Jawaban dikumpulkan otomatis.");
            submit();
            return;
        }
        updateTimerLabel(remaining);
    }

    private void updateTimerLabel(long seconds) {
        timerLabel.setText(String.format("Sisa waktu %02d:%02d", seconds / 60, seconds % 60));
        timerLabel.getClassNames().set("timer-warning", seconds < WARNING_SECONDS);
    }

    private void stopTimer(UI ui) {
        if (pollRegistration != null) {
            pollRegistration.remove();
            pollRegistration = null;
        }
        if (ui != null) {
            ui.setPollInterval(-1);
        }
    }

    // ---------- mengumpulkan ----------

    private void confirmSubmit() {
        int unanswered = totalQuestions - selected.size();
        if (unanswered == 0) {
            submit();
            return;
        }
        Confirm.ask("Kumpulkan jawaban?", unanswered + " soal belum dijawab dan akan dihitung salah.",
                "Kumpulkan", "primary", this::submit);
    }

    private void submit() {
        stopTimer(UI.getCurrent());
        try {
            Attempt result = attemptUseCase.submitAttempt(user.getId(), attempt.getId(), selected);
            UI.getCurrent().navigate(ResultView.class, result.getId());
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }
}