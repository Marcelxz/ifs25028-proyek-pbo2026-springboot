package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.adapter.presenter.QuizPresenter;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Attempt;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.AttemptUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.QuestionMiss;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizStatistics;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;

/** Riwayat percobaan dan statistik per kuis di /history. */
@Route(value = "history", layout = MainLayout.class)
@PageTitle("Riwayat | OtakOn")
public class HistoryView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final QuizUseCase quizUseCase;
    private final AttemptUseCase attemptUseCase;
    private final QuizPresenter presenter;

    private final Grid<Attempt> grid = new Grid<>();
    private final ComboBox<Quiz> statsQuiz = new ComboBox<>("Pilih kuis untuk melihat statistik");
    private final VerticalLayout statsBox = new VerticalLayout();
    private final Span summary = new Span();

    private User user;
    private final Map<Integer, String> titles = new HashMap<>();

    public HistoryView(AuthSession authSession, QuizUseCase quizUseCase, AttemptUseCase attemptUseCase,
                       QuizPresenter presenter) {
        getElement().setAttribute("role", "main");
        this.authSession = authSession;
        this.quizUseCase = quizUseCase;
        this.attemptUseCase = attemptUseCase;
        this.presenter = presenter;

        grid.addColumn(attempt -> titles.getOrDefault(attempt.getQuizId(), "-")).setHeader("Kuis")
                .setFlexGrow(2);
        grid.addColumn(attempt -> presenter.formatDateTime(attempt.getFinishedAt())).setHeader("Selesai")
                .setComparator(Comparator.comparing(Attempt::getFinishedAt));
        grid.addColumn(attempt -> presenter.formatScore(attempt.getScore())).setHeader("Skor")
                .setComparator(Comparator.comparingDouble(Attempt::getScore));
        grid.addColumn(attempt -> presenter.formatElapsed(attempt.getStartedAt(), attempt.getFinishedAt()))
                .setHeader("Waktu");
        grid.addComponentColumn(attempt -> {
            Button view = new Button("Lihat hasil", event ->
                    UI.getCurrent().navigate(ResultView.class, attempt.getId()));
            view.addThemeVariants(ButtonVariant.LUMO_SMALL);
            return view;
        }).setHeader("Aksi").setFlexGrow(0).setWidth("150px");
        GridStyles.apply(grid);
        grid.setHeight("340px");

        statsQuiz.setItemLabelGenerator(Quiz::getTitle);
        statsQuiz.setWidth("320px");
        statsQuiz.addValueChangeListener(event -> showStatistics(event.getValue()));
        statsBox.setPadding(false);

        H2 statsTitle = new H2("Statistik kuis");
        statsTitle.addClassName("section-title");
        PageCard historyCard = new PageCard(new H1("Riwayat Pengerjaan"), summary, grid);
        PageCard statsCard = new PageCard(statsTitle, statsQuiz, statsBox);
        statsCard.getStyle().set("max-width", "100%");
        add(historyCard, statsCard);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        user = authSession.currentUser();
        if (user == null) {
            return; // MainLayout yang mengalihkan ke /login
        }
        try {
            List<Quiz> quizzes = quizUseCase.listQuizzes(user, user.getId(), null, null, null, null);
            titles.clear();
            quizzes.forEach(quiz -> titles.put(quiz.getId(), quiz.getTitle()));
            statsQuiz.setItems(quizzes);

            List<Attempt> attempts = attemptUseCase.getHistory(user.getId());
            grid.setItems(attempts);
            summary.setText(attempts.isEmpty() ? "Belum ada percobaan yang diselesaikan."
                    : attempts.size() + " percobaan");
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }

    private void showStatistics(Quiz quiz) {
        statsBox.removeAll();
        if (quiz == null) {
            return;
        }
        try {
            QuizStatistics stats = attemptUseCase.getStatistics(user.getId(), quiz.getId());
            if (stats.attemptCount() == 0) {
                statsBox.add(new Span("Belum ada percobaan selesai untuk kuis ini."));
                return;
            }
            statsBox.add(new Span(stats.attemptCount() + " percobaan · rata-rata skor "
                    + presenter.formatScore(stats.averageScore())));
            H3 missedTitle = new H3("Soal yang paling sering salah");
            missedTitle.addClassName("mini-title");
            statsBox.add(missedTitle);
            if (stats.mostMissed().isEmpty()) {
                statsBox.add(new Span("Belum ada soal yang dijawab salah."));
            }
            for (QuestionMiss miss : stats.mostMissed()) {
                statsBox.add(new Span(miss.missCount() + " dari " + miss.answerCount()
                        + " jawaban salah: " + miss.questionText()));
            }
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }
}