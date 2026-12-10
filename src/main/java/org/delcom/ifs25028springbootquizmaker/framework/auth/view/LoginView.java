package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.ValidationException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.AuthUseCase;

@Route("login")
@PageTitle("OtakOn - Nyalakan Otakmu!")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final AuthSession authSession;

    private final TextField username = new TextField("Username");
    private final PasswordField password = new PasswordField("Password");
    private final Button loginButton = new Button("Masuk");
    private final ProgressBar progress = new ProgressBar();

    public LoginView(AuthUseCase authUseCase, AuthSession authSession) {
        this.authUseCase = authUseCase;
        this.authSession = authSession;

        setSizeFull();
        getElement().setAttribute("role", "main"); // landmark utama halaman
        addClassName("auth-page");
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        username.setWidthFull();
        username.setAutofocus(true);
        password.setWidthFull();

        loginButton.setId("login-submit");
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.setWidthFull();
        loginButton.addClickShortcut(Key.ENTER);
        loginButton.addClickListener(event -> login());

        progress.setIndeterminate(true);
        progress.setVisible(false);

        RouterLink registerLink = new RouterLink("Daftar di sini", RegisterView.class);
        Image logo = BrandImage.logo(MainLayout.APP_NAME);
        logo.addClassName("auth-logo");
        logo.getElement().setAttribute("fetchpriority", "high"); // gambar terbesar (LCP)
        H1 slogan = new H1(MainLayout.SLOGAN);
        slogan.addClassName("auth-slogan");
        Span intro = new Span("Masuk untuk membuat dan mengerjakan kuis.");
        intro.addClassName("auth-sub");
        Div switchLine = new Div(new Span("Belum punya akun? "), registerLink);
        switchLine.addClassName("auth-switch");
        add(new PageCard(logo, slogan, intro, username, password, progress, loginButton, switchLine));
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        InputIds.assign(username, "login-username");
        InputIds.assign(password, "login-password");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authSession.currentUser() != null) {
            event.forwardTo(QuizView.class);
        }
    }

    private void login() {
        setBusy(true);
        try {
            User user = authUseCase.login(username.getValue(), password.getValue());
            authSession.login(user);
            UI.getCurrent().navigate(QuizView.class);
        } catch (ValidationException e) {
            Toast.error(e.getMessage());
            password.clear();
        } finally {
            setBusy(false);
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        loginButton.setEnabled(!busy);
    }
}