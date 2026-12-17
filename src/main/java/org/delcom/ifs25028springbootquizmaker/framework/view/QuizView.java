package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.util.Comparator;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.adapter.presenter.QuizPresenter;
import org.delcom.ifs25028springbootquizmaker.adapter.storage.FileStorage;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuizSource;
import org.delcom.ifs25028springbootquizmaker.domain.entity.SortOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizAiUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;
import org.springframework.beans.factory.annotation.Value;

/** Halaman utama (dashboard): ringkasan dan daftar kuis milik pengguna yang login. */
@Route(value = "", layout = MainLayout.class)
@PageTitle("OtakOn - Nyalakan Otakmu!")
public class QuizView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final QuizUseCase quizUseCase;
    private final QuizAiUseCase quizAiUseCase;
    private final QuizPresenter presenter;
    private final FileStorage fileStorage;
    private final int maxUploadMb;

    private final TextField search = new TextField();
    private final ComboBox<String> category = new ComboBox<>();
    private final ComboBox<Difficulty> difficulty = new ComboBox<>();
    private final Select<SortOption> sort = new Select<>();
    private final Grid<Quiz> grid = new Grid<>();
    private final Span summary = new Span();
    private final H1 greeting = new H1("Kuis Saya");

    private final Span totalQuizzes = new Span("0");
    private final Span totalQuestions = new Span("0");
    private final Span totalAi = new Span("0");

    // diisi di beforeEnter (konstruktor bisa berjalan sebelum login terverifikasi)
    private User user;
    private boolean updating;

    public QuizView(AuthSession authSession, QuizUseCase quizUseCase, QuizAiUseCase quizAiUseCase,
                    QuizPresenter presenter, FileStorage fileStorage,
                    @Value("${app.max-upload-mb}") int maxUploadMb) {
        getElement().setAttribute("role", "main");
        this.authSession = authSession;
        this.quizUseCase = quizUseCase;
        this.quizAiUseCase = quizAiUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.maxUploadMb = maxUploadMb;

        setSizeFull();

        search.setPlaceholder("Cari judul kuis");
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);

        category.setPlaceholder("Semua kategori");
        category.setClearButtonVisible(true);

        difficulty.setPlaceholder("Semua kesulitan");
        difficulty.setClearButtonVisible(true);
        difficulty.setItems(Difficulty.values());
        difficulty.setItemLabelGenerator(Difficulty::getLabel);

        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::getLabel);
        sort.setValue(SortOption.NEWEST);

        search.addValueChangeListener(event -> refresh());
        category.addValueChangeListener(event -> refresh());
        difficulty.addValueChangeListener(event -> refresh());
        sort.addValueChangeListener(event -> refresh());

        Button reload = new Button("Muat ulang", VaadinIcon.REFRESH.create(), event -> refresh());

        HorizontalLayout toolbar = new HorizontalLayout(search, category, difficulty, sort, reload,
                createButton());
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.END);
        toolbar.getStyle().set("flex-wrap", "wrap");

        configureGrid();

        PageCard card = new PageCard(toolbar, summary, grid);
        card.addClassName("wide");

        add(header(), statRow(), card);
        setFlexGrow(1, card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        user = authSession.currentUser();
        if (user == null) {
            return; // MainLayout yang mengalihkan ke /login
        }
        greeting.setText("Halo, " + firstName(user.getFullName()) + "!");
        refresh();
    }

    // ---------- bagian atas halaman ----------

    private Div header() {
        greeting.addClassName("page-title");
        Span subtitle = new Span("Ini kuis-kuismu. Buat sendiri atau minta AI, lalu kerjakan.");
        subtitle.addClassName("page-subtitle");
        Div text = new Div(greeting, subtitle);
        text.addClassName("page-header");

        Image mascot = BrandImage.mark("");
        mascot.getElement().setAttribute("aria-hidden", "true");
        mascot.addClassName("hero-mascot");

        Div hero = new Div(text, mascot);
        hero.addClassName("hero");
        return hero;
    }

    private static String firstName(String fullName) {
        String trimmed = fullName == null ? "" : fullName.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

    private Div statRow() {
        Div row = new Div(
                statCard("Total kuis", totalQuizzes, VaadinIcon.LIST_UL, "tone-blue"),
                statCard("Total soal", totalQuestions, VaadinIcon.QUESTION_CIRCLE, "tone-green"),
                statCard("Dibuat dengan AI", totalAi, VaadinIcon.MAGIC, "tone-violet"));
        row.addClassName("stat-row");
        return row;
    }

    private Div statCard(String label, Span value, VaadinIcon icon, String tone) {
        value.addClassName("stat-value");
        Span labelText = new Span(label);
        labelText.addClassName("stat-label");
        Div text = new Div(value, labelText);
        text.addClassName("stat-text");

        Div bubble = new Div(icon.create());
        bubble.addClassNames("stat-icon", tone);

        Div card = new Div(bubble, text);
        card.addClassName("stat-card");
        return card;
    }

    /** Satu tombol: klik lalu pilih membuat kuis manual atau hasil generate AI. */
    private Button createButton() {
        Button create = new Button("Buat Kuis", VaadinIcon.PLUS.create());
        create.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        ContextMenu menu = new ContextMenu(create);
        menu.setOpenOnClick(true);
        menu.addItem(menuItem(VaadinIcon.EDIT, "Buat manual"), event -> openCreateDialog());
        menu.addItem(menuItem(VaadinIcon.MAGIC, "Generate dengan AI"), event -> openAiDialog());
        return create;
    }

    private Component menuItem(VaadinIcon icon, String text) {
        Div item = new Div(icon.create(), new Span(text));
        item.addClassName("menu-item");
        return item;
    }

    // ---------- tabel ----------

    private void configureGrid() {
        grid.addComponentColumn(this::coverCell).setHeader("Cover").setFlexGrow(0).setWidth("80px");
        grid.addComponentColumn(this::titleCell).setHeader("Kuis").setWidth("240px").setFlexGrow(3)
                .setComparator(Comparator.comparing(Quiz::getTitle));
        grid.addComponentColumn(this::difficultyBadge).setHeader("Kesulitan").setAutoWidth(true)
                .setFlexGrow(0).setComparator(Comparator.comparing(Quiz::getDifficulty));
        grid.addColumn(quiz -> presenter.formatQuestionCount(quiz.getQuestions().size())).setHeader("Soal")
                .setAutoWidth(true).setFlexGrow(0)
                .setComparator(Comparator.comparingInt((Quiz quiz) -> quiz.getQuestions().size()));
        grid.addColumn(quiz -> presenter.formatDuration(quiz.getDurationMinutes())).setHeader("Durasi")
                .setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::sourceBadge).setHeader("Sumber").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(quiz -> presenter.formatDateTime(quiz.getCreatedAt())).setHeader("Dibuat")
                .setAutoWidth(true).setFlexGrow(0)
                .setComparator(Comparator.comparing(Quiz::getCreatedAt));
        grid.addComponentColumn(this::actionCell).setHeader("Aksi").setAutoWidth(true).setFlexGrow(0);
        grid.setEmptyStateText("Belum ada kuis. Klik \"Buat Kuis\" untuk memulai.");
        GridStyles.apply(grid);
        grid.setHeightFull();
    }

    private Component coverCell(Quiz quiz) {
        if (quiz.getCoverPath() == null) {
            return new Span("-");
        }
        String url = "/uploads/" + quiz.getCoverPath();
        Image image = new Image(url, "Cover " + quiz.getTitle());
        image.setHeight("40px");
        image.addClassName("clickable-image");
        image.addClickListener(event -> new ImagePreviewDialog(quiz.getTitle(), url).open());
        return image;
    }

    private Component titleCell(Quiz quiz) {
        Span title = new Span(quiz.getTitle());
        title.addClassName("cell-title");
        Span meta = new Span(quiz.getCategory());
        meta.addClassName("cell-meta");
        Div box = new Div(title, meta);
        box.addClassName("cell-stack");
        box.getElement().setProperty("title", quiz.getTitle());
        return box;
    }

    private Component difficultyBadge(Quiz quiz) {
        String tone = switch (quiz.getDifficulty().name()) {
            case "MUDAH" -> "badge-success";
            case "SEDANG" -> "badge-warn";
            default -> "badge-error";
        };
        Span badge = new Span(quiz.getDifficulty().getLabel());
        badge.addClassNames("badge", tone);
        return badge;
    }

    private Component sourceBadge(Quiz quiz) {
        Span badge = new Span(presenter.formatSource(quiz.getSource()));
        badge.addClassNames("badge", quiz.getSource() == QuizSource.MANUAL ? "badge-neutral" : "badge-ai");
        return badge;
    }

    private Component actionCell(Quiz quiz) {
        Button play = new Button("Kerjakan", VaadinIcon.PLAY.create(), event ->
                UI.getCurrent().navigate(QuizPlayView.class, quiz.getId()));
        play.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_SMALL);
        play.setEnabled(!quiz.getQuestions().isEmpty());

        Button manage = iconButton(VaadinIcon.LIST_UL, "Kelola soal", event ->
                UI.getCurrent().navigate(QuizEditorView.class, quiz.getId()));
        Button edit = iconButton(VaadinIcon.EDIT, "Ubah kuis", event -> openEditDialog(quiz));
        Button delete = iconButton(VaadinIcon.TRASH, "Hapus kuis", event -> confirmDelete(quiz));
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);

        Div actions = new Div(play, manage, edit, delete);
        actions.addClassName("row-actions");
        return actions;
    }

    private Button iconButton(VaadinIcon icon, String tooltip,
                              com.vaadin.flow.component.ComponentEventListener<
                                      com.vaadin.flow.component.ClickEvent<Button>> listener) {
        Button button = new Button(icon.create(), listener);
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        button.setTooltipText(tooltip);
        button.setAriaLabel(tooltip);
        return button;
    }

    // ---------- dialog ----------

    private void openCreateDialog() {
        if (user != null) {
            new QuizFormDialog(quizUseCase, fileStorage, maxUploadMb, user.getId(), null, this::refresh).open();
        }
    }

    private void openAiDialog() {
        if (user != null) {
            new AiGenerateDialog(quizAiUseCase, user.getId(), maxUploadMb, this::refresh).open();
        }
    }

    private void openEditDialog(Quiz quiz) {
        new QuizFormDialog(quizUseCase, fileStorage, maxUploadMb, user.getId(), quiz, this::refresh).open();
    }

    private void confirmDelete(Quiz quiz) {
        Confirm.delete("Hapus kuis?",
                "Kuis \"" + quiz.getTitle() + "\" beserta semua soal dan riwayat pengerjaannya akan dihapus permanen.",
                () -> {
                    try {
                        quizUseCase.deleteQuiz(user.getId(), quiz.getId());
                        fileStorage.delete(quiz.getCoverPath());
                        Toast.success("Kuis berhasil dihapus");
                        refresh();
                    } catch (DomainException e) {
                        Toast.error(e.getMessage());
                    }
                });
    }

    /** Memuat ulang daftar sesuai filter. Flag updating mencegah perulangan saat isi filter diperbarui. */
    private void refresh() {
        if (user == null || updating) {
            return;
        }
        updating = true;
        try {
            List<Quiz> quizzes = quizUseCase.listQuizzes(user, user.getId(), search.getValue(),
                    category.getValue(), difficulty.getValue(), sort.getValue());
            grid.setItems(quizzes);
            summary.setText(quizzes.isEmpty() ? "Belum ada kuis yang cocok." : quizzes.size() + " kuis ditampilkan");

            updateStats();

            String selected = category.getValue();
            List<String> categories = quizUseCase.listCategories(user, user.getId());
            category.setItems(categories);
            if (selected != null && categories.contains(selected)) {
                category.setValue(selected);
            }
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        } finally {
            updating = false;
        }
    }

    /** Kartu statistik dihitung dari semua kuis milik pengguna, tidak terpengaruh filter. */
    private void updateStats() throws DomainException {
        List<Quiz> all = quizUseCase.listQuizzes(user, user.getId(), "", null, null, SortOption.NEWEST);
        totalQuizzes.setText(String.valueOf(all.size()));
        totalQuestions.setText(String.valueOf(all.stream().mapToInt(quiz -> quiz.getQuestions().size()).sum()));
        totalAi.setText(String.valueOf(all.stream().filter(quiz -> quiz.getSource() != QuizSource.MANUAL).count()));
    }
}