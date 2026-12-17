package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.UserUseCase;

@Route(value = "users", layout = MainLayout.class)
@PageTitle("Pengguna | OtakOn")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final UserUseCase userUseCase;
    private final Grid<User> grid = new Grid<>();

    public UsersView(AuthSession authSession, UserUseCase userUseCase) {
        getElement().setAttribute("role", "main");
        this.authSession = authSession;
        this.userUseCase = userUseCase;

        grid.addColumn(User::getId).setHeader("ID").setSortable(true).setFlexGrow(0);
        grid.addColumn(User::getUsername).setHeader("Username").setSortable(true);
        grid.addColumn(User::getFullName).setHeader("Nama lengkap").setSortable(true);
        grid.addColumn(user -> user.getRole().name()).setHeader("Role").setSortable(true);
        grid.addComponentColumn(user -> {
            Button quizzes = new Button("Kuis", event ->
                    UI.getCurrent().navigate(UserQuizzesView.class, user.getId()));
            quizzes.addThemeVariants(ButtonVariant.LUMO_SMALL);
            return quizzes;
        }).setHeader("Aksi").setFlexGrow(0).setWidth("120px");
        GridStyles.apply(grid);

        add(new PageCard(new H1("Daftar Pengguna"), grid));
    }

    /** Hanya ADMIN. Pengguna biasa dialihkan ke halaman utama. */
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
        grid.setItems(userUseCase.listUsers());
    }
}