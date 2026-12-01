package com.pylo.view.pages.teacher.exercice;

import com.pylo.domain.enums.Difficulte;
import com.pylo.domain.enums.TypeExercice;
import com.pylo.domain.learning.Cours;
import com.pylo.domain.learning.Exercice;
import com.pylo.domain.learning.PropositionReponse;
import com.pylo.domain.learning.QuestionExercice;
import com.pylo.service.CatalogueService;
import com.pylo.view.pages.teacher.common.DataTable;
import com.pylo.view.pages.teacher.common.DataTable.Column;
import com.pylo.view.pages.teacher.common.TeacherUi;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Assistant en deux étapes : informations générales, puis questions QCM. */
public final class ExerciceFormView extends VBox {

    private static final String LEVEL_CSS_PATH = "/css/pages/teacher-level-edit.css";
    private static final String FORM_CSS_PATH = "/css/pages/teacher-exercise-form.css";

    private final CatalogueService catalogue = CatalogueService.getInstance();
    private final Cours course;
    private final Exercice exercise;
    private final Runnable onClose;
    private final Consumer<String> onSaved;
    private final List<QuestionExercice> questions = new ArrayList<>();

    private final TextField title = new TextField();
    private final TextArea description = new TextArea();
    private final ComboBox<Difficulte> difficulty = new ComboBox<>();
    private final ComboBox<TypeExercice> type = new ComboBox<>();
    private final Spinner<Integer> duration;
    private final Spinner<Double> maximumScore;
    private final Label error = TeacherUi.messageLabel();
    private final Label questionCount = TeacherUi.label("0 question", "ex-question-count");

    private final DataTable questionsTable = new DataTable(
            Column.fixed("N°", 48),
            Column.grow("Consigne"),
            Column.flex("Réponses", 100),
            Column.grow("Correction"),
            Column.fixed("Actions", 86));

    public ExerciceFormView(Cours course, Exercice exercise, Runnable onClose, Consumer<String> onSaved) {
        this.course = course;
        this.exercise = exercise;
        this.onClose = onClose;
        this.onSaved = onSaved;
        this.duration = TeacherUi.spinner(1, 600, exercise == null ? 15 : exercise.getDureeMinutes());
        this.maximumScore = TeacherUi.decimalSpinner(1, 1000, exercise == null ? 10 : exercise.getBareme());

        URL css = ExerciceFormView.class.getResource(FORM_CSS_PATH);
        if (css != null) {
            getStylesheets().add(css.toExternalForm());
        }
        URL levelCss = ExerciceFormView.class.getResource(LEVEL_CSS_PATH);
        if (levelCss != null) {
            getStylesheets().add(levelCss.toExternalForm());
        }
        // Carte seule : le fond, le flou et le centrage viennent de FormDialog
        getStyleClass().addAll("ex-form", "lv-vars", "lv-modal-card");
        setSpacing(16);
        setFillWidth(true);
        setMaxWidth(720);
        error.getStyleClass().add("ex-validation-message");

        difficulty.getStyleClass().add("t-input");
        difficulty.getItems().setAll(Difficulte.values());
        difficulty.setConverter(new StringConverter<>() {
            @Override
            public String toString(Difficulte value) {
                return value == null ? "" : value.getLibelle();
            }

            @Override
            public Difficulte fromString(String value) {
                return null;
            }
        });
        difficulty.getSelectionModel().select(Difficulte.FACILE);

        type.getStyleClass().add("t-input");
        type.getItems().setAll(TypeExercice.values());
        type.setConverter(new StringConverter<>() {
            @Override
            public String toString(TypeExercice value) {
                return value == null ? "" : value.getLibelle();
            }

            @Override
            public TypeExercice fromString(String value) {
                return null;
            }
        });
        type.getSelectionModel().select(TypeExercice.QCM);

        title.getStyleClass().addAll("t-input", "ex-input", "pylo-input");
        title.setPromptText("Ex. : Les variables en Python");
        description.getStyleClass().addAll("t-input", "ex-input", "pylo-input");
        description.setPromptText("Déclarer des variables et afficher leurs valeurs.");
        description.setWrapText(true);
        description.setPrefRowCount(5);
        difficulty.getStyleClass().addAll("ex-input", "pylo-select");
        type.getStyleClass().addAll("ex-input", "pylo-select");
        duration.getStyleClass().addAll("ex-input", "pylo-input");
        maximumScore.getStyleClass().addAll("ex-input", "pylo-input");
        title.textProperty().addListener((obs, oldValue, newValue) -> clearValidationMessage());
        description.textProperty().addListener((obs, oldValue, newValue) -> clearValidationMessage());
        difficulty.valueProperty().addListener((obs, oldValue, newValue) -> clearValidationMessage());
        type.valueProperty().addListener((obs, oldValue, newValue) -> clearValidationMessage());
        duration.getEditor().textProperty().addListener((obs, oldValue, newValue) -> clearValidationMessage());
        maximumScore.getEditor().textProperty().addListener((obs, oldValue, newValue) -> clearValidationMessage());

        if (exercise != null) {
            title.setText(exercise.getTitre());
            description.setText(exercise.getEnonce());
            difficulty.getItems().stream()
                    .filter(value -> value.getLibelle().equals(exercise.getDifficulte()))
                    .findFirst().ifPresent(difficulty.getSelectionModel()::select);
            type.getSelectionModel().select(exercise.getType());
            copyQuestions(exercise);
        }

        buildInformationStep();
    }

    private void buildInformationStep() {
        TeacherUi.show(error, null, false);
        String courseTitle = course == null ? "Aucun cours sélectionné" : course.getTitre();
        VBox courseContext = new VBox(4,
                TeacherUi.label("COURS SÉLECTIONNÉ", "ex-kicker"),
                TeacherUi.label(courseTitle, "ex-course-title"),
                TeacherUi.label("Cet exercice sera rattaché à ce cours.", "ex-help"));
        courseContext.getStyleClass().add("ex-course-context");

        VBox content = TeacherUi.card(
                TeacherUi.label("Informations générales", "card-title"),
                TeacherUi.label("Donnez un titre clair et décrivez ce que l’apprenant va pratiquer.", "card-text"),
                TeacherUi.field("Titre de l'exercice *", title),
                TeacherUi.field("Description de l'exercice *", description));
        content.getStyleClass().add("ex-form-card");

        VBox settings = TeacherUi.card(
                TeacherUi.label("Paramètres", "card-title"),
                TeacherUi.label("Ces informations seront visibles dans la fiche de l’exercice.", "card-text"),
                TeacherUi.row(
                        TeacherUi.field("Difficulté *", difficulty),
                        TeacherUi.field("Type d'exercice *", type)),
                TeacherUi.row(
                        TeacherUi.field("Durée estimée (minutes) *", duration),
                        TeacherUi.field("Note maximale *", maximumScore)));
        settings.getStyleClass().add("ex-form-card");

        Button cancel = TeacherUi.secondaryButton("Annuler", "fth-x", onClose);
        Button next = TeacherUi.primaryButton("Continuer : ajouter les questions", "fth-arrow-right", () -> {
            try {
                validateGeneralInformation();
                TeacherUi.show(error, null, false);
                buildQuestionStep();
            } catch (IllegalArgumentException exception) {
                TeacherUi.show(error, exception.getMessage(), true);
                focusFirstInvalidField();
            }
        });
        HBox actions = actions(cancel, next);
        getChildren().setAll(
                formHeader(exercise == null ? "Ajouter un exercice" : "Modifier l'exercice",
                        "Renseignez les informations, puis ajoutez les questions de votre exercice."),
                stepIndicator(1),
                courseContext,
                content,
                settings,
                error,
                actions);
    }

    private void buildQuestionStep() {
        TeacherUi.show(error, null, false);
        String courseTitle = course == null ? "Aucun cours sélectionné" : course.getTitre();
        Label courseLabel = TeacherUi.label("Cours · " + courseTitle, "ex-course-caption");
        Button addQuestion = TeacherUi.primaryButton("Ajouter une question", "fth-plus",
                () -> openQuestionDialog(null));
        HBox questionHeader = new HBox(12,
                new VBox(3,
                        TeacherUi.label("Questions de l'exercice", "card-title"),
                        TeacherUi.label("Ajoutez au moins une question QCM.", "card-text")),
                questionCount,
                spacer(),
                addQuestion);
        questionHeader.setAlignment(Pos.CENTER_LEFT);
        refreshQuestions();

        VBox questionCard = TeacherUi.card(courseLabel, questionHeader,
                TeacherUi.label("Chaque question doit comporter une consigne, deux propositions minimum, une bonne réponse et une correction.",
                        "ex-help"),
                questionsTable);
        questionCard.getStyleClass().add("ex-form-card");
        Button back = TeacherUi.secondaryButton("Retour aux informations", "fth-arrow-left",
                this::buildInformationStep);
        Button cancel = TeacherUi.secondaryButton("Annuler", "fth-x", onClose);
        Button saveDraft = TeacherUi.secondaryButton("Enregistrer comme brouillon", "fth-save",
                () -> save(false));
        Button publish = TeacherUi.primaryButton("Enregistrer et publier", "fth-upload-cloud",
                () -> save(true));
        HBox actions = actions(back, cancel, spacer(), saveDraft, publish);
        getChildren().setAll(
                formHeader(exercise == null ? "Ajouter les questions" : "Modifier les questions",
                        "Vérifiez les questions, puis choisissez de garder un brouillon ou de publier l’exercice."),
                stepIndicator(2),
                questionCard,
                error,
                actions);
    }

    private static HBox stepIndicator(int currentStep) {
        HBox first = stepItem(1, "Informations", "Détails de l’exercice", currentStep);
        Region connector = new Region();
        connector.setMinHeight(2);
        connector.setPrefHeight(2);
        connector.setMaxHeight(2);
        connector.getStyleClass().addAll("ex-step-connector",
                currentStep > 1 ? "ex-step-connector-done" : "ex-step-connector-upcoming");
        HBox.setHgrow(connector, Priority.ALWAYS);
        HBox second = stepItem(2, "Questions", "Consignes et réponses", currentStep);
        HBox indicator = new HBox(12, first, connector, second);
        indicator.getStyleClass().add("ex-step-indicator");
        indicator.setAlignment(Pos.CENTER_LEFT);
        return indicator;
    }

    private static HBox stepItem(int number, String title, String subtitle, int currentStep) {
        Label marker = TeacherUi.label(number < currentStep ? "✓" : String.valueOf(number),
                "ex-step-marker");
        marker.getStyleClass().add(number == currentStep
                ? "ex-step-current" : number < currentStep ? "ex-step-complete" : "ex-step-upcoming");
        VBox copy = new VBox(2,
                TeacherUi.label(title, "ex-step-title"),
                TeacherUi.label(subtitle, "ex-step-subtitle"));
        HBox item = new HBox(10, marker, copy);
        item.getStyleClass().add("ex-step-item");
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private void validateGeneralInformation() {
        if (course == null) {
            throw new IllegalArgumentException("Choisissez un cours pour cet exercice.");
        }
        if (title.getText() == null || title.getText().isBlank()) {
            throw new IllegalArgumentException("Le titre de l'exercice est obligatoire.");
        }
        if (description.getText() == null || description.getText().isBlank()) {
            throw new IllegalArgumentException("La description et la consigne de l'exercice sont obligatoires.");
        }
        if (difficulty.getValue() == null || type.getValue() == null) {
            throw new IllegalArgumentException("Choisissez une difficulté et un type d'exercice.");
        }
        durationValue();
        maximumScoreValue();
    }

    private int durationValue() {
        String raw = duration.getEditor().getText().trim();
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Saisissez une durée entière en minutes.", exception);
        }
        if (value <= 0) {
            throw new IllegalArgumentException("La durée doit être strictement positive.");
        }
        return value;
    }

    private double maximumScoreValue() {
        String raw = maximumScore.getEditor().getText().trim().replace(',', '.');
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Saisissez une note maximale numérique.", exception);
        }
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException("La note maximale doit être strictement positive.");
        }
        return value;
    }

    private void focusFirstInvalidField() {
        if (course == null) {
            return;
        }
        if (title.getText() == null || title.getText().isBlank()) {
            title.requestFocus();
        } else if (description.getText() == null || description.getText().isBlank()) {
            description.requestFocus();
        } else if (difficulty.getValue() == null) {
            difficulty.requestFocus();
        } else if (type.getValue() == null) {
            type.requestFocus();
        } else if (!isDurationValid()) {
            duration.requestFocus();
        } else if (!isMaximumScoreValid()) {
            maximumScore.requestFocus();
        }
    }

    private boolean isDurationValid() {
        try {
            return durationValue() > 0;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean isMaximumScoreValid() {
        try {
            return maximumScoreValue() > 0;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private void save(boolean publish) {
        try {
            validateGeneralInformation();
            if (questions.isEmpty()) {
                throw new IllegalArgumentException("Ajoutez au moins une question avant d'enregistrer l'exercice.");
            }
            String name = title.getText().trim();
            if (exercise == null) {
                catalogue.creerExercice(course, name, description.getText().trim(), difficulty.getValue(),
                        type.getValue(), durationValue(), maximumScoreValue(),
                        List.copyOf(questions), publish);
            } else {
                catalogue.modifierExercice(exercise, name, description.getText().trim(), difficulty.getValue(),
                        type.getValue(), durationValue(), maximumScoreValue(),
                        List.copyOf(questions), publish);
            }
            onSaved.accept("Exercice « " + name + " » "
                    + (exercise == null ? "ajouté" : "mis à jour")
                    + (publish ? " et publié." : " comme brouillon."));
        } catch (IllegalArgumentException | IllegalStateException exception) {
            TeacherUi.show(error, exception.getMessage(), true);
            if (title.getText().isBlank() || description.getText().isBlank()
                    || difficulty.getValue() == null || type.getValue() == null
                    || !isDurationValid() || !isMaximumScoreValid()) {
                focusFirstInvalidField();
            }
        }
    }

    private void copyQuestions(Exercice source) {
        for (QuestionExercice question : source.getQuestions()) {
            List<PropositionReponse> answers = question.getPropositions().stream()
                    .map(answer -> new PropositionReponse(answer.id(), answer.texte(), answer.bonneReponse()))
                    .toList();
            questions.add(new QuestionExercice(
                    question.getId(), question.getEnonce(), question.getCorrection(), answers));
        }
    }

    private void refreshQuestions() {
        questionCount.setText(questions.size() + (questions.size() == 1 ? " question" : " questions"));
        int[] number = {0};
        questionsTable.setItems(List.copyOf(questions), question -> {
            int index = questions.indexOf(question);
            String options = question.getPropositions().stream()
                    .map(answer -> answer.bonneReponse() ? answer.texte() + " ✓" : answer.texte())
                    .reduce((first, second) -> first + " · " + second)
                    .orElse("");
            return new Node[]{
                    DataTable.text(String.valueOf(++number[0])),
                    DataTable.twoLines(question.getEnonce(), ""),
                    DataTable.text(options),
                    DataTable.text(question.getCorrection()),
                    TeacherUi.rowActions(null,
                            () -> openQuestionDialog(question),
                            () -> {
                                questions.remove(index);
                                refreshQuestions();
                            })
            };
        }, "Aucune question : ajoutez une première question QCM.");
    }

    private void openQuestionDialog(QuestionExercice existing) {
        TextArea prompt = new TextArea();
        prompt.setPromptText("Quelle instruction permet d'afficher Bonjour en Python ?");
        prompt.setPrefRowCount(3);
        prompt.setWrapText(true);
        prompt.getStyleClass().addAll("ex-input", "pylo-input");
        TextField[] answers = {new TextField(), new TextField(), new TextField()};
        for (int i = 0; i < answers.length; i++) {
            answers[i].setPromptText("Proposition " + (char) ('A' + i));
            answers[i].getStyleClass().addAll("ex-input", "pylo-input");
        }
        ComboBox<String> correct = new ComboBox<>();
        correct.getStyleClass().addAll("t-input", "ex-input", "pylo-select");
        correct.getItems().setAll("A", "B", "C");
        correct.getSelectionModel().selectFirst();
        TextArea correction = new TextArea();
        correction.setPromptText("Expliquez pourquoi cette réponse est correcte.");
        correction.setPrefRowCount(3);
        correction.setWrapText(true);
        correction.getStyleClass().addAll("ex-input", "pylo-input");

        if (existing != null) {
            prompt.setText(existing.getEnonce());
            correction.setText(existing.getCorrection());
            List<PropositionReponse> current = existing.getPropositions();
            for (int i = 0; i < Math.min(current.size(), answers.length); i++) {
                answers[i].setText(current.get(i).texte());
                if (current.get(i).bonneReponse()) {
                    correct.getSelectionModel().select(String.valueOf((char) ('A' + i)));
                }
            }
        }

        Label questionError = TeacherUi.messageLabel();
        questionError.getStyleClass().add("ex-validation-message");
        Runnable clearQuestionError = () -> TeacherUi.show(questionError, null, false);
        prompt.textProperty().addListener((obs, oldValue, newValue) -> clearQuestionError.run());
        correction.textProperty().addListener((obs, oldValue, newValue) -> clearQuestionError.run());
        correct.valueProperty().addListener((obs, oldValue, newValue) -> clearQuestionError.run());
        for (TextField answer : answers) {
            answer.textProperty().addListener((obs, oldValue, newValue) -> clearQuestionError.run());
        }
        VBox promptSection = TeacherUi.card(
                TeacherUi.label("Consigne de la question", "card-title"),
                TeacherUi.field("Consigne *", prompt));
        VBox answerSection = TeacherUi.card(
                TeacherUi.label("Propositions de réponse", "card-title"),
                TeacherUi.label("Deux propositions minimum. Indiquez laquelle est correcte.", "card-text"),
                TeacherUi.row(TeacherUi.field("A", answers[0]), TeacherUi.field("B", answers[1])),
                TeacherUi.field("C (facultative)", answers[2]),
                TeacherUi.field("Bonne réponse *", correct));
        VBox correctionSection = TeacherUi.card(
                TeacherUi.label("Correction", "card-title"),
                TeacherUi.field("Explication de la bonne réponse *", correction));
        VBox form = new VBox(12, promptSection, answerSection, correctionSection, questionError);
        form.getStyleClass().addAll("ex-dialog-form", "lv-vars", "lv-modal-card");
        URL css = ExerciceFormView.class.getResource(FORM_CSS_PATH);
        if (css != null) {
            form.getStylesheets().add(css.toExternalForm());
        }
        URL levelCss = ExerciceFormView.class.getResource(LEVEL_CSS_PATH);
        if (levelCss != null) {
            form.getStylesheets().add(levelCss.toExternalForm());
        }
        form.setPrefWidth(520);

        boolean saved = TeacherUi.showForm(this,
                existing == null ? "Ajouter une question QCM" : "Modifier la question QCM",
                existing == null ? "Ajouter la question" : "Enregistrer la question",
                form, questionError, () -> {
                    try {
                        QuestionExercice updated = questionFromForm(existing, prompt, answers, correct, correction);
                        if (existing == null) {
                            questions.add(updated);
                        } else {
                            questions.set(questions.indexOf(existing), updated);
                        }
                        return null;
                    } catch (IllegalArgumentException exception) {
                        return exception.getMessage();
                    }
                });
        if (saved) {
            TeacherUi.show(error, null, false);
            refreshQuestions();
        }
    }

    private QuestionExercice questionFromForm(QuestionExercice existing, TextArea prompt,
                                              TextField[] answerFields, ComboBox<String> correct,
                                              TextArea correction) {
        if (prompt.getText() == null || prompt.getText().isBlank()) {
            throw new IllegalArgumentException("La consigne de la question est obligatoire.");
        }
        if (correction.getText() == null || correction.getText().isBlank()) {
            throw new IllegalArgumentException("La correction de la question est obligatoire.");
        }
        List<PropositionReponse> existingAnswers = existing == null ? List.of() : existing.getPropositions();
        List<PropositionReponse> propositions = new ArrayList<>();
        int correctIndex = correct.getSelectionModel().getSelectedIndex();
        for (int i = 0; i < answerFields.length; i++) {
            String answer = answerFields[i].getText();
            if (answer == null || answer.isBlank()) {
                continue;
            }
            int id = i < existingAnswers.size() ? existingAnswers.get(i).id() : Cours.nouvelId();
            propositions.add(new PropositionReponse(id, answer.trim(), i == correctIndex));
        }
        if (propositions.size() < 2) {
            throw new IllegalArgumentException("Un QCM doit contenir au moins deux propositions.");
        }
        if (correctIndex < 0 || answerFields[correctIndex].getText() == null
                || answerFields[correctIndex].getText().isBlank()) {
            throw new IllegalArgumentException("Sélectionnez une bonne réponse qui possède une proposition.");
        }
        return new QuestionExercice(existing == null ? Cours.nouvelId() : existing.getId(),
                prompt.getText().trim(), correction.getText().trim(), propositions);
    }

    private static HBox actions(Node... nodes) {
        HBox row = new HBox(10, nodes);
        row.getStyleClass().add("ex-form-actions");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static HBox formHeader(String title, String subtitle) {
        Label titleLabel = TeacherUi.label(title, "page-title");
        Label subtitleLabel = TeacherUi.label(subtitle, "card-text");
        subtitleLabel.setWrapText(true);
        VBox copy = new VBox(5, titleLabel, subtitleLabel);
        HBox.setHgrow(copy, Priority.ALWAYS);
        HBox header = new HBox(copy);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("lv-modal-head");
        return header;
    }

    private void clearValidationMessage() {
        TeacherUi.show(error, null, false);
    }

    private static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }
}