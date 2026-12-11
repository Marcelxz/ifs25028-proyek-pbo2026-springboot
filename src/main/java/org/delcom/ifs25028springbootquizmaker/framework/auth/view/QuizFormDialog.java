package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;
import java.io.ByteArrayInputStream;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import org.delcom.ifs25028springbootquizmaker.adapter.storage.FileStorage;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;

/** Dialog buat kuis (editing == null) atau ubah kuis. */
public class QuizFormDialog extends Dialog {

    private final QuizUseCase quizUseCase;
    private final FileStorage fileStorage;
    private final int userId;
    private final Quiz editing;
    private final Runnable onSaved;

    private final TextField title = new TextField("Judul kuis");
    private final TextArea description = new TextArea("Deskripsi (opsional)");
    private final TextField category = new TextField("Kategori");
    private final Select<Difficulty> difficulty = new Select<>();
    private final IntegerField duration = new IntegerField("Durasi (menit, kosongkan bila tanpa batas waktu)");
    private final Span coverInfo = new Span("Belum ada cover baru dipilih");
    private final Checkbox removeCover = new Checkbox("Hapus cover saat ini");
    private final ProgressBar progress = new ProgressBar();
    private final Button saveButton = new Button("Simpan");

    // cover baru ditampung di memori dan baru ditulis ke disk saat Simpan ditekan;
    // diisi dari thread upload dan dibaca di thread UI, jadi nama + isi diganti sekaligus
    private final AtomicReference<PendingUpload> pendingCover = new AtomicReference<>();

    public QuizFormDialog(QuizUseCase quizUseCase, FileStorage fileStorage, int maxUploadMb,
                          int userId, Quiz editing, Runnable onSaved) {
        this.quizUseCase = quizUseCase;
        this.fileStorage = fileStorage;
        this.userId = userId;
        this.editing = editing;
        this.onSaved = onSaved;

        setHeaderTitle(editing == null ? "Buat Kuis" : "Ubah Kuis");
        setWidth("min(92vw, 520px)");

        title.setWidthFull();
        description.setWidthFull();
        category.setWidthFull();
        category.setHelperText("Contoh: Java, Basis Data, Jaringan");
        difficulty.setLabel("Tingkat kesulitan");
        difficulty.setWidthFull();
        difficulty.setItems(Difficulty.values());
        difficulty.setItemLabelGenerator(Difficulty::getLabel);
        duration.setWidthFull();
        duration.setMin(1);
        duration.setStepButtonsVisible(true);

        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            pendingCover.set(new PendingUpload(metadata.fileName(), data));
            getUI().ifPresent(ui -> ui.access(() -> coverInfo.setText("Cover baru: " + metadata.fileName())));
        }));
        upload.setMaxFiles(1);
        upload.setMaxFileSize(maxUploadMb * 1024 * 1024);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setUploadButton(new Button("Pilih cover (opsional)"));

        progress.setIndeterminate(true);
        progress.setVisible(false);

        bindInitialValues();
        removeCover.setVisible(editing != null && editing.getCoverPath() != null);

        VerticalLayout content = new VerticalLayout(title, description, category, difficulty, duration,
                upload, coverInfo, removeCover, progress);
        content.setPadding(false);
        add(content);

        Button cancel = new Button("Batal", event -> close());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(event -> save());
        getFooter().add(cancel, saveButton);
    }

    private void bindInitialValues() {
        if (editing == null) {
            difficulty.setValue(Difficulty.SEDANG);
            return;
        }
        title.setValue(editing.getTitle());
        description.setValue(editing.getDescription());
        category.setValue(editing.getCategory());
        difficulty.setValue(editing.getDifficulty());
        duration.setValue(editing.getDurationMinutes());
    }

    private void save() {
        progress.setVisible(true);
        saveButton.setEnabled(false);
        String oldCover = editing == null ? null : editing.getCoverPath();
        String newStored = null;
        try {
            String coverPath = oldCover;
            PendingUpload cover = pendingCover.get();
            if (cover != null) {
                newStored = fileStorage.save(cover.name(), new ByteArrayInputStream(cover.data()));
                coverPath = newStored;
            } else if (removeCover.getValue()) {
                coverPath = null;
            }

            if (editing == null) {
                quizUseCase.createQuiz(userId, title.getValue(), description.getValue(), category.getValue(),
                        difficulty.getValue(), duration.getValue(), coverPath, QuizSource.MANUAL);
            } else {
                quizUseCase.updateQuiz(userId, editing.getId(), title.getValue(), description.getValue(),
                        category.getValue(), difficulty.getValue(), duration.getValue(), coverPath);
            }
            if (!Objects.equals(coverPath, oldCover)) {
                fileStorage.delete(oldCover); // cover lama sudah tidak dipakai
            }
            close();
            Toast.success(editing == null ? "Kuis berhasil dibuat" : "Kuis berhasil diubah");
            onSaved.run();
        } catch (DomainException e) {
            fileStorage.delete(newStored); // simpan gagal: jangan tinggalkan file yatim
            Toast.error(e.getMessage());
        } finally {
            progress.setVisible(false);
            saveButton.setEnabled(true);
        }
    }
}