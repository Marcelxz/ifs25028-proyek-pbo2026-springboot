package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AiGeneratedQuestion;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.usecase.QuestionInput;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizAiUseCase;

/**
 * Dialog dua tahap: (1) isian permintaan (dari topik atau dari file materi), lalu proses AI async
 * dengan ProgressBar; (2) preview draf soal yang bisa dicentang/diedit, lalu simpan sebagai kuis.
 */
public class AiGenerateDialog extends Dialog {

    private static final ExecutorService AI_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    private static final int POLL_INTERVAL_MS = 500;
    private static final int MAX_CATEGORY_LENGTH = 100;

    private enum TypeChoice {
        MIXED("Campuran", null),
        MULTIPLE_CHOICE("Pilihan ganda", QuestionType.PILIHAN_GANDA),
        TRUE_FALSE("Benar/Salah", QuestionType.BENAR_SALAH);

        private final String label;
        private final QuestionType type;

        TypeChoice(String label, QuestionType type) {
            this.label = label;
            this.type = type;
        }
    }

    /** Hasil kerja di thread latar: salah satunya terisi. */
    private record Outcome(List<AiGeneratedQuestion> drafts, String error) {
    }

    /** Pekerjaan AI yang dijalankan di thread latar (topik atau materi). */
    @FunctionalInterface
    private interface AiCall {
        List<AiGeneratedQuestion> run() throws DomainException;
    }

    private static final class DraftRow {
        private final AiGeneratedQuestion draft;
        private final Checkbox include = new Checkbox("Pakai soal ini", true);
        private final TextArea text = new TextArea("Teks soal");

        private DraftRow(AiGeneratedQuestion draft) {
            this.draft = draft;
            text.setValue(draft.text());
            text.setWidthFull();
        }
    }

    private final QuizAiUseCase quizAiUseCase;
    private final int userId;
    private final int maxUploadMb;
    private final Runnable onSaved;

    // tahap 1
    private final Tab topicTab = new Tab("Dari topik");
    private final Tab materialTab = new Tab("Dari materi (PDF/PPTX)");
    private final Tabs modeTabs = new Tabs(topicTab, materialTab);
    private final TextField topic = new TextField("Topik");
    private final VerticalLayout materialPanel = new VerticalLayout();
    private final Span fileInfo = new Span("Belum ada file dipilih");
    private final IntegerField count = new IntegerField("Jumlah soal");
    private final Select<TypeChoice> type = new Select<>();
    private final Select<Difficulty> difficulty = new Select<>();
    private final VerticalLayout formPanel = new VerticalLayout();

    // tahap 2
    private final TextField quizTitle = new TextField("Judul kuis");
    private final TextField quizCategory = new TextField("Kategori");
    private final VerticalLayout previewBox = new VerticalLayout();
    private final VerticalLayout previewPanel = new VerticalLayout();

    private final ProgressBar progress = new ProgressBar();
    private final Button cancelButton = new Button("Batal", event -> close());
    private final Button generateButton = new Button("Proses AI");
    private final Button backButton = new Button("Kembali");
    private final Button saveButton = new Button("Simpan sebagai kuis");

    private final List<DraftRow> rows = new ArrayList<>();

    // file materi diisi dari thread upload dan dibaca di thread UI: nama + isi diganti sekaligus
    private final AtomicReference<PendingUpload> material = new AtomicReference<>();

    // data permintaan terakhir yang berhasil, dipakai saat menyimpan
    private String subjectUsed;
    private String descriptionUsed;
    private QuizSource sourceUsed;
    private Difficulty difficultyUsed;

    public AiGenerateDialog(QuizAiUseCase quizAiUseCase, int userId, int maxUploadMb, Runnable onSaved) {
        this.quizAiUseCase = quizAiUseCase;
        this.userId = userId;
        this.maxUploadMb = maxUploadMb;
        this.onSaved = onSaved;

        setHeaderTitle("Generate Kuis dengan AI");
        setWidth("min(94vw, 720px)");

        buildFormPanel();
        buildPreviewPanel();

        progress.setIndeterminate(true);
        progress.setVisible(false);
        add(formPanel, previewPanel, progress);

        generateButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        generateButton.addClickListener(event -> generate());
        backButton.addClickListener(event -> showStage(false));
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(event -> saveQuiz());
        getFooter().add(cancelButton, backButton, generateButton, saveButton);

        showStage(false);
        updateMode();
    }

    private boolean isMaterialMode() {
        return modeTabs.getSelectedTab() == materialTab;
    }

    private void buildFormPanel() {
        modeTabs.setWidthFull();
        modeTabs.addSelectedChangeListener(event -> updateMode());

        topic.setWidthFull();
        topic.setPlaceholder("Contoh: Protokol DNS dan cara kerjanya");
        topic.setHelperText("Jelaskan topik sespesifik mungkin supaya soal lebih tepat");

        buildMaterialPanel();

        count.setMin(1);
        count.setMax(QuizAiUseCase.MAX_QUESTIONS);
        count.setValue(5);
        count.setStepButtonsVisible(true);
        count.setHelperText("Maksimal " + QuizAiUseCase.MAX_QUESTIONS + " soal");
        count.setWidthFull();

        type.setLabel("Tipe soal");
        type.setItems(TypeChoice.values());
        type.setItemLabelGenerator(choice -> choice.label);
        type.setValue(TypeChoice.MIXED);
        type.setWidthFull();

        difficulty.setLabel("Tingkat kesulitan");
        difficulty.setItems(Difficulty.values());
        difficulty.setItemLabelGenerator(Difficulty::getLabel);
        difficulty.setValue(Difficulty.SEDANG);
        difficulty.setWidthFull();

        formPanel.setPadding(false);
        formPanel.add(modeTabs, topic, materialPanel, count, type, difficulty);
    }

    private void buildMaterialPanel() {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            material.set(new PendingUpload(metadata.fileName(), data));
            getUI().ifPresent(ui -> ui.access(() -> fileInfo.setText("File dipilih: " + metadata.fileName())));
        }));
        upload.setMaxFiles(1);
        upload.setMaxFileSize(maxUploadMb * 1024 * 1024);
        upload.setAcceptedFileTypes(".pdf", ".pptx", "application/pdf",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation");
        upload.setUploadButton(new Button("Pilih file PDF / PPTX"));
        upload.addFileRemovedListener(event -> {
            material.set(null);
            fileInfo.setText("Belum ada file dipilih");
        });

        Span helper = new Span("Soal dibuat hanya dari teks di file. Yang dibaca AI maksimal sekitar "
                + QuizAiUseCase.MAX_SOURCE_CHARS + " karakter pertama; file scan/gambar tidak didukung.");
        helper.addClassName("question-explanation");

        materialPanel.setPadding(false);
        materialPanel.add(upload, fileInfo, helper);
    }

    private void updateMode() {
        boolean materialMode = isMaterialMode();
        topic.setVisible(!materialMode);
        materialPanel.setVisible(materialMode);
    }

    private void buildPreviewPanel() {
        quizTitle.setWidthFull();
        quizCategory.setWidthFull();
        previewBox.setPadding(false);
        previewBox.addClassName("ai-preview");
        previewPanel.setPadding(false);
        previewPanel.add(new H4("Periksa draf soal"), quizTitle, quizCategory, previewBox);
    }

    private void showStage(boolean preview) {
        formPanel.setVisible(!preview);
        generateButton.setVisible(!preview);
        previewPanel.setVisible(preview);
        backButton.setVisible(preview);
        saveButton.setVisible(preview);
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        generateButton.setEnabled(!busy);
        formPanel.setEnabled(!busy);
    }

    // ---------- tahap 1: proses AI di latar belakang ----------

    private void generate() {
        // semua nilai dibaca di thread UI; thread latar tidak menyentuh komponen atau sesi
        Integer countValue = count.getValue();
        Difficulty difficultyValue = difficulty.getValue();
        QuestionType typeValue = type.getValue().type;
        if (countValue == null) {
            Toast.error("Jumlah soal wajib diisi");
            return;
        }

        AiCall call;
        String subject;
        String description;
        QuizSource source;
        if (isMaterialMode()) {
            PendingUpload file = material.get();
            if (file == null) {
                Toast.error("Pilih file PDF atau PPTX terlebih dahulu");
                return;
            }
            String fileName = file.name();
            byte[] fileData = file.data();
            call = () -> quizAiUseCase.generateFromMaterial(fileName, fileData, countValue, difficultyValue,
                    typeValue);
            subject = fileName.replaceFirst("\\.[^.]+$", "");
            description = "Dibuat dengan AI dari materi: " + fileName;
            source = QuizSource.AI_MATERI;
        } else {
            String topicValue = topic.getValue();
            call = () -> quizAiUseCase.generateFromTopic(topicValue, countValue, difficultyValue, typeValue);
            subject = topicValue.trim();
            description = "Dibuat dengan AI dari topik: " + subject;
            source = QuizSource.AI_TOPIK;
        }

        UI ui = UI.getCurrent();
        setBusy(true);
        ui.setPollInterval(POLL_INTERVAL_MS); // tanpa push, polling inilah yang membawa hasil ke browser

        CompletableFuture
                .supplyAsync(() -> callAi(call), AI_EXECUTOR)
                .whenComplete((outcome, failure) -> ui.access(() -> {
                    ui.setPollInterval(-1);
                    Outcome result = failure == null
                            ? outcome
                            : new Outcome(List.of(), "Terjadi kesalahan tak terduga saat memproses AI");
                    onGenerated(result, subject, description, source, difficultyValue);
                }));
    }

    private Outcome callAi(AiCall call) {
        try {
            return new Outcome(call.run(), null);
        } catch (DomainException e) {
            return new Outcome(List.of(), e.getMessage());
        }
    }

    private void onGenerated(Outcome outcome, String subject, String description, QuizSource source,
                             Difficulty difficultyValue) {
        setBusy(false);
        if (!isOpened()) {
            return; // dialog sudah ditutup selama menunggu
        }
        if (outcome.error() != null) {
            Toast.error(outcome.error());
            return;
        }
        subjectUsed = subject;
        descriptionUsed = description;
        sourceUsed = source;
        difficultyUsed = difficultyValue;
        showPreview(outcome.drafts());
    }

    // ---------- tahap 2: preview dan simpan ----------

    private void showPreview(List<AiGeneratedQuestion> drafts) {
        quizTitle.setValue("Kuis: " + subjectUsed);
        quizCategory.setValue(subjectUsed.length() > MAX_CATEGORY_LENGTH
                ? subjectUsed.substring(0, MAX_CATEGORY_LENGTH) : subjectUsed);

        rows.clear();
        previewBox.removeAll();
        for (AiGeneratedQuestion draft : drafts) {
            DraftRow row = new DraftRow(draft);
            rows.add(row);
            previewBox.add(draftCard(row));
        }
        showStage(true);
    }

    private Div draftCard(DraftRow row) {
        Div card = new Div(row.include, row.text);
        card.addClassName("ai-draft");
        AiGeneratedQuestion draft = row.draft;
        for (int i = 0; i < draft.options().size(); i++) {
            boolean correct = i == draft.correctIndex();
            Span line = new Span((correct ? "✔ " : "• ") + draft.options().get(i));
            line.addClassName(correct ? "option-correct" : "option-normal");
            card.add(line);
        }
        Span explanation = new Span("Penjelasan: " + draft.explanation());
        explanation.addClassName("question-explanation");
        card.add(explanation);
        if (draft.source() != null) {
            card.add(new Span("Sumber: " + draft.source()));
        }
        return card;
    }

    private void saveQuiz() {
        List<QuestionInput> approved = new ArrayList<>();
        for (DraftRow row : rows) {
            if (row.include.getValue()) {
                QuestionInput base = QuizAiUseCase.toInput(row.draft, difficultyUsed);
                approved.add(new QuestionInput(row.text.getValue(), base.type(), base.explanation(),
                        base.difficulty(), base.sourceReference(), base.optionTexts(), base.correctIndex()));
            }
        }
        if (approved.isEmpty()) {
            Toast.error("Pilih minimal satu soal untuk disimpan");
            return;
        }
        try {
            quizAiUseCase.saveDraft(userId, quizTitle.getValue(), descriptionUsed,
                    quizCategory.getValue(), difficultyUsed, null, sourceUsed, approved);
            close();
            Toast.success("Kuis berhasil dibuat dengan " + approved.size() + " soal");
            onSaved.run();
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }
}