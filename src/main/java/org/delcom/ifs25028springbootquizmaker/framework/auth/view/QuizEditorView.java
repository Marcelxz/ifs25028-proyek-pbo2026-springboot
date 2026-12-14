package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.adapter.presenter.QuizPresenter;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;

/**
 * Editor soal satu kuis di /quiz/{id}. Pemilik bisa mengubah; ADMIN hanya melihat
 * (aturannya dijaga di use case, tombol hanya disembunyikan untuk kenyamanan).
 */
@Route(value = "quiz", layout = MainLayout.class)
@PageTitle("Kelola Kuis | OtakOn")
public class QuizEditorView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private final AuthSession authSession;
    private final QuizUseCase quizUseCase;
    private final QuizPresenter presenter;

    private Integer quizId;
    private User user;
    private Quiz quiz;

    public QuizEditorView(AuthSession authSession, QuizUseCase quizUseCase, QuizPresenter presenter) {
        getElement().setAttribute("role", "main");
        this.authSession = authSession;
        this.quizUseCase = quizUseCase;
        this.presenter = presenter;
        setSizeFull();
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
        render();
    }

    private void reload() {
        try {
            quiz = quizUseCase.getQuiz(user, quizId);
            render();
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }

    private boolean canEdit() {
        return quiz.getUserId().equals(user.getId());
    }

    private void render() {
        removeAll();

        List<Question> questions = quiz.getQuestions();
        Grid<Question> grid = new Grid<>();
        grid.addColumn(question -> questions.indexOf(question) + 1).setHeader("No")
                .setFlexGrow(0).setWidth("70px");
        grid.addColumn(Question::getText).setHeader("Soal").setFlexGrow(3);
        grid.addColumn(question -> presenter.formatType(question.getType())).setHeader("Tipe");
        grid.addColumn(question -> question.getCorrectOption().getText()).setHeader("Kunci jawaban");
        grid.addColumn(question -> question.getDifficulty().getLabel()).setHeader("Kesulitan");
        grid.addColumn(question -> question.getSourceReference() == null ? "-" : question.getSourceReference())
                .setHeader("Sumber");
        if (canEdit()) {
            grid.addComponentColumn(this::actionCell).setHeader("Aksi").setFlexGrow(0).setWidth("180px");
        }
        // klik baris untuk melihat semua opsi dan penjelasan
        grid.setItemDetailsRenderer(new ComponentRenderer<>(this::detail));
        GridStyles.apply(grid);
        grid.setItems(questions);
        grid.setHeightFull();

        RouterLink back = new RouterLink("← Kembali ke daftar kuis", QuizView.class);
        Span info = new Span(quiz.getCategory() + " · " + quiz.getDifficulty().getLabel() + " · "
                + presenter.formatDuration(quiz.getDurationMinutes()) + " · "
                + presenter.formatQuestionCount(questions.size()));
        info.addClassName("quiz-info");

        HorizontalLayout toolbar = new HorizontalLayout(info);
        toolbar.setWidthFull();
        if (canEdit()) {
            Button add = new Button("Tambah Soal", VaadinIcon.PLUS.create(), event -> openDialog(null));
            add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            toolbar.add(add);
        }

        PageCard card = new PageCard(back, new H1(quiz.getTitle()), toolbar);
        if (!quiz.getDescription().isEmpty()) {
            card.add(new Paragraph(quiz.getDescription()));
        }
        if (questions.isEmpty()) {
            card.add(new Span("Belum ada soal."));
        }
        card.add(grid);
        card.addClassName("wide");
        add(card);
        setFlexGrow(1, card);
    }

    private Component actionCell(Question question) {
        Button edit = new Button("Ubah", event -> openDialog(question));
        edit.addThemeVariants(ButtonVariant.LUMO_SMALL);
        Button delete = new Button("Hapus", event -> confirmDelete(question));
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        return new HorizontalLayout(edit, delete);
    }

    private Component detail(Question question) {
        Div box = new Div();
        box.addClassName("question-detail");
        for (AnswerOption option : question.getOptions()) {
            Span line = new Span((option.isCorrect() ? "✔ " : "• ") + option.getText());
            line.addClassName(option.isCorrect() ? "option-correct" : "option-normal");
            box.add(line);
        }
        Span explanation = new Span("Penjelasan: " + question.getExplanation());
        explanation.addClassName("question-explanation");
        box.add(explanation);
        return box;
    }

    private void openDialog(Question editing) {
        new QuestionFormDialog(quizUseCase, user.getId(), quiz, editing, this::reload).open();
    }

    private void confirmDelete(Question question) {
        Confirm.delete("Hapus soal?", "Soal ini akan dihapus dari kuis.", () -> {
            try {
                quizUseCase.deleteQuestion(user.getId(), quizId, question.getId());
                Toast.success("Soal berhasil dihapus");
                reload();
            } catch (DomainException e) {
                Toast.error(e.getMessage());
            }
        });
    }
}