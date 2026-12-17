package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import java.util.Comparator;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.adapter.presenter.QuizPresenter;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.SortOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.UserUseCase;

/** Khusus ADMIN: daftar kuis milik satu pengguna (hanya baca) di /user-quizzes/{userId}. */
@Route(value = "user-quizzes", layout = MainLayout.class)
@PageTitle("Kuis Pengguna | OtakOn")
public class UserQuizzesView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private final AuthSession authSession;
    private final UserUseCase userUseCase;
    private final QuizUseCase quizUseCase;

    private final H1 title = new H1();
    private final Span note = new Span();
    private final Grid<Quiz> grid = new Grid<>();

    private Integer ownerId;

    public UserQuizzesView(AuthSession authSession, UserUseCase userUseCase, QuizUseCase quizUseCase,
                           QuizPresenter presenter) {
        getElement().setAttribute("role", "main");
        this.authSession = authSession;
        this.userUseCase = userUseCase;
        this.quizUseCase = quizUseCase;

        setSizeFull();
        grid.addColumn(Quiz::getTitle).setHeader("Judul").setSortable(true).setFlexGrow(2);
        grid.addColumn(Quiz::getCategory).setHeader("Kategori").setSortable(true);
        grid.addColumn(quiz -> quiz.getDifficulty().getLabel()).setHeader("Kesulitan")
                .setComparator(Comparator.comparing(Quiz::getDifficulty));
        grid.addColumn(quiz -> presenter.formatQuestionCount(quiz.getQuestions().size())).setHeader("Soal");
        grid.addColumn(quiz -> presenter.formatDuration(quiz.getDurationMinutes())).setHeader("Durasi");
        grid.addColumn(quiz -> presenter.formatSource(quiz.getSource())).setHeader("Sumber");
        grid.addColumn(quiz -> presenter.formatDateTime(quiz.getCreatedAt())).setHeader("Dibuat")
                .setComparator(Comparator.comparing(Quiz::getCreatedAt));
        grid.addComponentColumn(quiz -> {
            Button view = new Button("Lihat soal", event ->
                    UI.getCurrent().navigate(QuizEditorView.class, quiz.getId()));
            view.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            return view;
        }).setHeader("Aksi").setFlexGrow(0).setWidth("150px");
        GridStyles.apply(grid);
        grid.setHeightFull();

        PageCard card = new PageCard(new RouterLink("← Kembali ke daftar pengguna", UsersView.class),
                title, note, grid);
        card.addClassName("wide");
        add(card);
        setFlexGrow(1, card);
    }

    @Override
    public void setParameter(BeforeEvent event, Integer parameter) {
        this.ownerId = parameter;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User user = authSession.currentUser();
        if (user == null) {
            return; // MainLayout yang mengalihkan ke /login
        }
        if (!user.isAdmin()) {
            event.forwardTo(QuizView.class);
            return;
        }
        try {
            User owner = userUseCase.getUser(ownerId);
            List<Quiz> quizzes = quizUseCase.listQuizzes(user, ownerId, null, null, null, SortOption.NEWEST);
            title.setText("Kuis milik " + owner.getFullName() + " (" + owner.getUsername() + ")");
            note.setText("Mode hanya baca · " + quizzes.size() + " kuis");
            grid.setItems(quizzes);
        } catch (DomainException e) {
            Toast.error(e.getMessage());
            event.forwardTo(UsersView.class);
        }
    }
}