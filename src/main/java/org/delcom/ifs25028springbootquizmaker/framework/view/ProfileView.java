package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import java.io.ByteArrayInputStream;
import org.delcom.ifs25028springbootquizmaker.adapter.storage.FileStorage;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil | OtakOn")
public class ProfileView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final UserUseCase userUseCase;
    private final FileStorage fileStorage;

    private final Avatar avatar = new Avatar();
    private final TextField fullName = new TextField("Nama lengkap");
    private final PasswordField newPassword = new PasswordField("Password baru (kosongkan bila tidak diubah)");
    private final PasswordField confirmPassword = new PasswordField("Ulangi password baru");
    private final Button saveButton = new Button("Simpan");
    private final ProgressBar progress = new ProgressBar();
    private final Upload upload;

    // diisi di beforeEnter: konstruktor bisa berjalan sebelum pengguna terverifikasi login
    private Integer userId;
    private String photoPath;

    public ProfileView(AuthSession authSession, UserUseCase userUseCase, FileStorage fileStorage,
                       @Value("${app.max-upload-mb}") int maxUploadMb) {
        getElement().setAttribute("role", "main");
        this.authSession = authSession;
        this.userUseCase = userUseCase;
        this.fileStorage = fileStorage;

        avatar.setWidth("96px");
        avatar.setHeight("96px");

        upload = new Upload(UploadHandler.inMemory((metadata, data) -> onPhotoUploaded(metadata.fileName(), data)));
        upload.setMaxFiles(1);
        upload.setMaxFileSize(maxUploadMb * 1024 * 1024);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setUploadButton(new Button("Pilih foto"));

        fullName.setWidthFull();
        newPassword.setWidthFull();
        confirmPassword.setWidthFull();
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(event -> save());
        progress.setIndeterminate(true);
        progress.setVisible(false);

        H2 photoTitle = new H2("Foto profil");
        photoTitle.addClassName("mini-title");
        H2 accountTitle = new H2("Data akun");
        accountTitle.addClassName("mini-title");

        add(new PageCard(
                new H1("Profil"),
                photoTitle, avatar, upload,
                accountTitle, fullName, newPassword, confirmPassword, progress, saveButton));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User user = authSession.currentUser();
        if (user == null) {
            return; // MainLayout yang mengalihkan ke /login
        }
        userId = user.getId();
        photoPath = user.getPhotoPath();
        fullName.setValue(user.getFullName());
        showAvatar(user.getFullName());
    }

    private void showAvatar(String name) {
        avatar.setName(name);
        avatar.setImage(photoPath == null ? null : "/uploads/" + photoPath);
    }

    private void save() {
        if (userId == null) {
            return;
        }
        if (!newPassword.getValue().equals(confirmPassword.getValue())) {
            Toast.error("Konfirmasi password tidak sama");
            return;
        }
        progress.setVisible(true);
        saveButton.setEnabled(false);
        try {
            User updated = userUseCase.updateProfile(userId, fullName.getValue(), newPassword.getValue());
            fullName.setValue(updated.getFullName());
            showAvatar(updated.getFullName());
            newPassword.clear();
            confirmPassword.clear();
            refreshLayout();
            Toast.success("Profil berhasil disimpan");
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        } finally {
            progress.setVisible(false);
            saveButton.setEnabled(true);
        }
    }

    /** Dipanggil saat upload selesai. Hanya memakai id yang sudah disimpan, tidak mengakses sesi. */
    private void onPhotoUploaded(String originalName, byte[] data) {
        Integer id = userId;
        String oldPhoto = photoPath;
        String stored = null;
        String errorMessage = null;
        try {
            stored = fileStorage.save(originalName, new ByteArrayInputStream(data));
            userUseCase.updatePhoto(id, stored);
            fileStorage.delete(oldPhoto);
        } catch (DomainException e) {
            fileStorage.delete(stored); // jangan tinggalkan file yatim bila DB gagal
            stored = null;
            errorMessage = e.getMessage();
        }
        String newPhoto = stored;
        String error = errorMessage;
        getUI().ifPresent(ui -> ui.access(() -> {
            if (error != null) {
                Toast.error(error);
            } else {
                photoPath = newPhoto;
                showAvatar(fullName.getValue());
                refreshLayout();
                Toast.success("Foto profil diperbarui");
            }
            upload.clearFileList();
        }));
    }

    private void refreshLayout() {
        getParent().filter(MainLayout.class::isInstance)
                .map(MainLayout.class::cast)
                .ifPresent(MainLayout::refreshUser);
    }
}