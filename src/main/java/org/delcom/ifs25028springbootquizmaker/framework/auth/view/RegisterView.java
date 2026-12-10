package org.delcom.ifs25028springbootquizmaker.framework.view;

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
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.AuthUseCase;

@Route("register")
@PageTitle("Daftar | OtakOn")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final AuthSession authSession;

    private final TextField fullName = new TextField("Nama lengkap");
    private final TextField username = new TextField("Username");
    private final PasswordField password = new PasswordField("Password (minimal 6 karakter)");
    private final PasswordField confirmPassword = new PasswordField("Ulangi password");
    private final Button registerButton = new Button("Daftar");
    private final ProgressBar progress = new ProgressBar();

    public RegisterView(AuthUseCase authUseCase, AuthSession authSession) {
        this.authUseCase = authUseCase;
        this.authSession = authSession;

        setSizeFull();
        getElement().setAttribute("role", "main"); // landmark utama halaman
        addClassName("auth-page");
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        fullName.setWidthFull();
        username.setWidthFull();
        password.setWidthFull();
        confirmPassword.setWidthFull();

        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerButton.setWidthFull();
        registerButton.addClickShortcut(Key.ENTER);
        registerButton.addClickListener(event -> register());

        progress.setIndeterminate(true);
        progress.setVisible(false);

        RouterLink loginLink = new RouterLink("Masuk", LoginView.class);
        Image mark = BrandImage.mark(MainLayout.APP_NAME);
        mark.addClassName("auth-mark");
        mark.getElement().setAttribute("fetchpriority", "high"); // gambar terbesar (LCP)
        Span intro = new Span("Daftar gratis, lalu nyalakan otakmu.");
        intro.addClassName("auth-sub");
        Div switchLine = new Div(new Span("Sudah punya akun? "), loginLink);
        switchLine.addClassName("auth-switch");
        add(new PageCard(mark, new H1("Buat akun"), intro,
                fullName, username, password, confirmPassword, progress, registerButton, switchLine));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authSession.currentUser() != null) {
            event.forwardTo(QuizView.class);
        }
    }

    private void register() {
        if (!password.getValue().equals(confirmPassword.getValue())) {
            Toast.error("Konfirmasi password tidak sama");
            return;
        }
        setBusy(true);
        try {
            User user = authUseCase.register(username.getValue(), password.getValue(), fullName.getValue());
            authSession.login(user);
            Toast.success("Registrasi berhasil. Selamat datang!");
            UI.getCurrent().navigate(QuizView.class);
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        } finally {
            setBusy(false);
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        registerButton.setEnabled(!busy);
    }
}