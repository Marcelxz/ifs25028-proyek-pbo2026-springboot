package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import java.util.ArrayList;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.entity.AnswerOption;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Difficulty;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Question;
import org.delcom.ifs25028springbootquizmaker.domain.entity.QuestionType;
import org.delcom.ifs25028springbootquizmaker.domain.entity.Quiz;
import org.delcom.ifs25028springbootquizmaker.domain.exception.DomainException;
import org.delcom.ifs25028springbootquizmaker.usecase.QuestionInput;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;

/** Dialog tambah soal (editing == null) atau ubah soal. */
public class QuestionFormDialog extends Dialog {

    private static final int OPTION_COUNT = 4;

    private final QuizUseCase quizUseCase;
    private final int userId;
    private final int quizId;
    private final Question editing;
    private final Runnable onSaved;

    private final TextArea text = new TextArea("Teks soal");
    private final Select<QuestionType> type = new Select<>();
    private final List<TextField> optionFields = new ArrayList<>();
    private final RadioButtonGroup<Integer> multipleChoiceAnswer = new RadioButtonGroup<>("Jawaban benar");
    private final RadioButtonGroup<Integer> trueFalseAnswer = new RadioButtonGroup<>("Jawaban benar");
    private final TextArea explanation = new TextArea("Penjelasan jawaban");
    private final Select<Difficulty> difficulty = new Select<>();
    private final TextField source = new TextField("Sumber (opsional, mis. Slide 12)");

    public QuestionFormDialog(QuizUseCase quizUseCase, int userId, Quiz quiz, Question editing,
                              Runnable onSaved) {
        this.quizUseCase = quizUseCase;
        this.userId = userId;
        this.quizId = quiz.getId();
        this.editing = editing;
        this.onSaved = onSaved;

        setHeaderTitle(editing == null ? "Tambah Soal" : "Ubah Soal");
        setWidth("min(94vw, 600px)");

        text.setWidthFull();
        type.setLabel("Tipe soal");
        type.setWidthFull();
        type.setItems(QuestionType.values());
        type.setItemLabelGenerator(t -> t == QuestionType.BENAR_SALAH ? "Benar/Salah" : "Pilihan ganda");
        difficulty.setLabel("Tingkat kesulitan");
        difficulty.setWidthFull();
        difficulty.setItems(Difficulty.values());
        difficulty.setItemLabelGenerator(Difficulty::getLabel);
        explanation.setWidthFull();
        source.setWidthFull();

        VerticalLayout content = new VerticalLayout(text, type);
        content.setPadding(false);
        for (int i = 0; i < OPTION_COUNT; i++) {
            TextField field = new TextField("Opsi " + optionLetter(i));
            field.setWidthFull();
            optionFields.add(field);
            content.add(field);
        }
        multipleChoiceAnswer.setItems(0, 1, 2, 3);
        multipleChoiceAnswer.setItemLabelGenerator(QuestionFormDialog::optionLetter);
        trueFalseAnswer.setItems(0, 1);
        trueFalseAnswer.setItemLabelGenerator(i -> i == 0 ? "Benar" : "Salah");
        content.add(multipleChoiceAnswer, trueFalseAnswer, explanation, difficulty, source);
        add(content);

        type.addValueChangeListener(event -> updateVisibleFields());
        bindInitialValues(quiz);
        updateVisibleFields();

        Button cancel = new Button("Batal", event -> close());
        Button save = new Button("Simpan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(event -> save());
        getFooter().add(cancel, save);
    }

    private static String optionLetter(int index) {
        return String.valueOf((char) ('A' + index));
    }

    private void bindInitialValues(Quiz quiz) {
        multipleChoiceAnswer.setValue(0);
        trueFalseAnswer.setValue(0);
        if (editing == null) {
            type.setValue(QuestionType.PILIHAN_GANDA);
            difficulty.setValue(quiz.getDifficulty());
            return;
        }
        text.setValue(editing.getText());
        type.setValue(editing.getType());
        explanation.setValue(editing.getExplanation());
        difficulty.setValue(editing.getDifficulty());
        source.setValue(editing.getSourceReference() == null ? "" : editing.getSourceReference());

        List<AnswerOption> options = editing.getOptions();
        for (int i = 0; i < options.size(); i++) {
            AnswerOption option = options.get(i);
            if (editing.getType() == QuestionType.PILIHAN_GANDA) {
                optionFields.get(i).setValue(option.getText());
                if (option.isCorrect()) {
                    multipleChoiceAnswer.setValue(i);
                }
            } else if (option.isCorrect()) {
                trueFalseAnswer.setValue(i);
            }
        }
    }

    private void updateVisibleFields() {
        boolean multipleChoice = type.getValue() == QuestionType.PILIHAN_GANDA;
        optionFields.forEach(field -> field.setVisible(multipleChoice));
        multipleChoiceAnswer.setVisible(multipleChoice);
        trueFalseAnswer.setVisible(!multipleChoice);
    }

    private void save() {
        QuestionType selectedType = type.getValue();
        List<String> optionTexts = null;
        int correctIndex;
        if (selectedType == QuestionType.PILIHAN_GANDA) {
            optionTexts = optionFields.stream().map(TextField::getValue).toList();
            correctIndex = multipleChoiceAnswer.getValue();
        } else {
            correctIndex = trueFalseAnswer.getValue();
        }
        QuestionInput input = new QuestionInput(text.getValue(), selectedType, explanation.getValue(),
                difficulty.getValue(), source.getValue(), optionTexts, correctIndex);
        try {
            if (editing == null) {
                quizUseCase.addQuestion(userId, quizId, input);
            } else {
                quizUseCase.updateQuestion(userId, quizId, editing.getId(), input);
            }
            close();
            Toast.success(editing == null ? "Soal berhasil ditambahkan" : "Soal berhasil diubah");
            onSaved.run();
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }
}