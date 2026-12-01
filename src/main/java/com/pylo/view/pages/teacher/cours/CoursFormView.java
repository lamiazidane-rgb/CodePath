package com.pylo.view.pages.teacher.cours;

import static com.pylo.view.pages.teacher.cours.CoursView.attachStyles;
import static com.pylo.view.pages.teacher.cours.CoursView.blankToNull;
import static com.pylo.view.pages.teacher.cours.CoursView.chooseFile;
import static com.pylo.view.pages.teacher.cours.CoursView.cover;
import static com.pylo.view.pages.teacher.cours.CoursView.hookPopup;
import static com.pylo.view.pages.teacher.cours.CoursView.lbl;
import static com.pylo.view.pages.teacher.cours.CoursView.orDefault;

import com.pylo.domain.learning.Cours;
import com.pylo.domain.learning.Cours.Chapitre;
import com.pylo.domain.learning.Cours.StatutCours;
import com.pylo.domain.learning.Niveau;
import com.pylo.service.CatalogueService;
import com.pylo.view.pages.teacher.common.TeacherUi;
import com.pylo.view.pages.teacher.cours.CoursView.CoursFlow;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.net.URL;
import java.util.List;
import java.util.function.Consumer;

/**
 * Formulaire « Créer un nouveau cours » (et modification) et formulaire de chapitre.
 * Même carte et même charte que le formulaire d'exercice (teacher-exercise-form.css).
 * Affiché seul, centré, dans la fenêtre modale transparente.
 */
class CoursFormView extends VBox {

    private static final String FORM_CSS_PATH = "/css/pages/teacher-exercise-form.css";
    private static final String LEVEL_CSS_PATH = "/css/pages/teacher-level-edit.css";

    private static final String ST_DRAFT = "Brouillon (préparation des leçons)";
    private static final String ST_PUBLISHED = "Publié (visible aux apprenants)";

    private static final String PRESET_PYTHON = "https://images.unsplash.com/photo-1526379095098-d400fd0bf935?auto=format&fit=crop&w=800&q=80";
    private static final String PRESET_ALGO = "https://images.unsplash.com/photo-1555066931-4365d14bab8c?auto=format&fit=crop&w=800&q=80";
    private static final String PRESET_TERM = "https://images.unsplash.com/photo-1515879218367-8466d910aaa4?auto=format&fit=crop&w=800&q=80";

    private final CatalogueService service = CatalogueService.getInstance();
    private final CoursFlow flow;
    private final Cours course;
    private final String initialStatus;

    private Runnable dismiss = () -> { };

    private final Label errorBanner = TeacherUi.messageLabel();
    private final TextField titleField = new TextField();
    private final TextArea descriptionArea = new TextArea();
    private final ComboBox<Niveau> levelCombo = new ComboBox<>();
    private final Spinner<Integer> orderSpinner;
    private final Spinner<Integer> hoursSpinner;
    private final TextField imageField = new TextField();
    private final StackPane previewPane = new StackPane();
    private final ComboBox<String> statusCombo = new ComboBox<>();

    CoursFormView(CoursFlow flow, Cours course, List<Niveau> levels, Niveau selectedLevel) {
        super(16);
        this.flow = flow;
        this.course = course;

        applyCardStyle(this, 620);
        attachStyles(this);   // classes de couverture (cr-cover…) pour l'aperçu d'image

        int initOrder = course == null ? 1 : Math.max(1, course.getOrdre());
        int initHours = course == null ? 5 : Math.max(1, (course.getDureeMinutes() + 30) / 60);
        orderSpinner = TeacherUi.spinner(1, 99, initOrder);
        hoursSpinner = TeacherUi.spinner(1, 500, initHours);

        configureFields(levels);
        loadValues(levels, selectedLevel);
        initialStatus = statusCombo.getValue();
        wireClearErrorListeners();

        buildForm();
    }

    /** Appelé par la fenêtre modale : ferme (avec animation) le formulaire. */
    void setOnDismiss(Runnable dismiss) {
        this.dismiss = dismiss == null ? () -> { } : dismiss;
    }

    /** Même carte que ExerciceFormView : fond blanc, bord arrondi, ombre (via teacher-exercise-form.css). */
    private static void applyCardStyle(VBox card, double maxWidth) {
        for (String path : new String[]{FORM_CSS_PATH, LEVEL_CSS_PATH}) {
            URL css = CoursFormView.class.getResource(path);
            if (css != null) {
                card.getStylesheets().add(css.toExternalForm());
            }
        }
        card.getStyleClass().addAll("ex-form", "lv-vars", "lv-modal-card");
        card.setFillWidth(true);
        card.setMaxWidth(maxWidth);
    }

    private static HBox formHeader(String kicker, String title, String subtitle) {
        Label subtitleLabel = TeacherUi.label(subtitle, "card-text");
        subtitleLabel.setWrapText(true);
        VBox copy = new VBox(5,
                TeacherUi.label(kicker, "ex-kicker"),
                TeacherUi.label(title, "page-title"),
                subtitleLabel);
        HBox.setHgrow(copy, Priority.ALWAYS);
        HBox header = new HBox(copy);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("lv-modal-head");
        return header;
    }

    private static HBox actions(Node... nodes) {
        HBox row = new HBox(10, nodes);
        row.getStyleClass().add("ex-form-actions");
        row.setAlignment(Pos.CENTER_RIGHT);
        return row;
    }

    /* ===================== FORMULAIRE COURS ===================== */

    private void buildForm() {
        errorBanner.getStyleClass().add("ex-validation-message");
        hideError();

        VBox general = TeacherUi.card(
                TeacherUi.label("Informations générales", "card-title"),
                TeacherUi.label("Donnez un titre clair et décrivez ce que l'apprenant va découvrir.", "card-text"),
                TeacherUi.field("Titre du cours *", titleField),
                TeacherUi.field("Description du cours *", descriptionArea));
        general.getStyleClass().add("ex-form-card");

        VBox settings = TeacherUi.card(
                TeacherUi.label("Paramètres", "card-title"),
                TeacherUi.label("Niveau, position du cours dans le niveau, durée et statut.", "card-text"),
                TeacherUi.row(
                        TeacherUi.field("Niveau associé *", levelCombo),
                        TeacherUi.field("Ordre du cours *", orderSpinner)),
                TeacherUi.row(
                        TeacherUi.field("Durée estimée (heures)", hoursSpinner),
                        TeacherUi.field("Statut *", statusCombo)));
        settings.getStyleClass().add("ex-form-card");

        Button browse = TeacherUi.secondaryButton("Ajouter une image", "fth-image", this::chooseImageFile);
        HBox.setHgrow(imageField, Priority.ALWAYS);
        HBox urlRow = new HBox(10, imageField, browse);
        urlRow.setAlignment(Pos.CENTER_LEFT);

        previewPane.setMinSize(96, 56);
        previewPane.setPrefSize(96, 56);
        previewPane.setMaxSize(96, 56);
        refreshPreview();

        HBox presets = new HBox(6,
                presetChip("Python Code", PRESET_PYTHON),
                presetChip("Algorithmique", PRESET_ALGO),
                presetChip("Terminal", PRESET_TERM));
        presets.setAlignment(Pos.CENTER_LEFT);
        HBox previewRow = new HBox(12, previewPane, presets);
        previewRow.setAlignment(Pos.CENTER_LEFT);

        VBox image = TeacherUi.card(
                TeacherUi.label("Image du cours", "card-title"),
                TeacherUi.label("Facultative : collez un lien image ou ajoutez un fichier.", "card-text"),
                urlRow,
                previewRow);
        image.getStyleClass().add("ex-form-card");

        Button cancel = TeacherUi.secondaryButton("Annuler", "fth-x", this::close);
        Button save = TeacherUi.primaryButton(
                course == null ? "Créer le cours" : "Enregistrer les modifications", "fth-check", this::save);

        getChildren().setAll(
                formHeader(course == null ? "NOUVEAU COURS" : "MODIFICATION DU COURS",
                        course == null ? "Créer un nouveau cours" : "Modifier le cours",
                        course == null
                                ? "Remplissez les informations, puis choisissez le statut du cours."
                                : course.getTitre()),
                general,
                settings,
                image,
                errorBanner,
                actions(cancel, save));
    }

    private Button presetChip(String label, String url) {
        Button b = new Button(label);
        b.getStyleClass().add("cr-preset-chip");
        b.setOnAction(e -> {
            imageField.setText(url);
            refreshPreview();
        });
        return b;
    }

    /* ===================== CONFIGURATION DES CHAMPS ===================== */

    private void configureFields(List<Niveau> levels) {
        titleField.getStyleClass().addAll("t-input", "ex-input", "pylo-input");
        titleField.setPromptText("Ex. : Introduction à Python");
        titleField.setMaxWidth(Double.MAX_VALUE);

        descriptionArea.getStyleClass().addAll("t-input", "ex-input", "pylo-input");
        descriptionArea.setPromptText("Découvrir le langage Python et apprendre à écrire ses premiers programmes.");
        descriptionArea.setWrapText(true);
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setMaxWidth(Double.MAX_VALUE);

        levelCombo.getStyleClass().addAll("t-input", "ex-input", "pylo-select");
        levelCombo.setPromptText("Sélectionner un niveau");
        levelCombo.setMaxWidth(Double.MAX_VALUE);
        levelCombo.getItems().setAll(levels);
        levelCombo.setConverter(new StringConverter<>() {
            @Override public String toString(Niveau n) { return n == null ? "" : TeacherUi.levelLabel(n); }
            @Override public Niveau fromString(String s) { return null; }
        });
        hookPopup(levelCombo);

        styleSpinner(orderSpinner);
        styleSpinner(hoursSpinner);
        orderSpinner.getStyleClass().add("ex-input");
        hoursSpinner.getStyleClass().add("ex-input");

        imageField.getStyleClass().addAll("t-input", "ex-input", "pylo-input");
        imageField.setPromptText("https://images.unsplash.com/... ou fichier local");
        imageField.setMaxWidth(Double.MAX_VALUE);
        imageField.textProperty().addListener((o, a, b) -> refreshPreview());

        statusCombo.getStyleClass().addAll("t-input", "ex-input", "pylo-select");
        statusCombo.setMaxWidth(Double.MAX_VALUE);
        statusCombo.getItems().setAll(ST_DRAFT, ST_PUBLISHED);
        hookPopup(statusCombo);
    }

    private void loadValues(List<Niveau> levels, Niveau selectedLevel) {
        if (course == null) {
            if (!levels.isEmpty()) {
                Niveau initial = levels.contains(selectedLevel) ? selectedLevel : levels.get(0);
                levelCombo.getSelectionModel().select(initial);
                orderSpinner.getValueFactory().setValue(Math.max(1, service.prochainOrdreCours(initial)));
            }
            levelCombo.valueProperty().addListener((o, a, lvl) -> {
                if (lvl != null) {
                    orderSpinner.getValueFactory().setValue(Math.max(1, service.prochainOrdreCours(lvl)));
                }
            });
            statusCombo.getSelectionModel().select(ST_DRAFT);
            return;
        }
        titleField.setText(orDefault(course.getTitre(), ""));
        descriptionArea.setText(orDefault(course.getDescription(), ""));
        levelCombo.getSelectionModel().select(course.getNiveau());
        imageField.setText(orDefault(course.getImageCouverture(), ""));
        statusCombo.getSelectionModel().select(course.getStatut() == StatutCours.PUBLIE ? ST_PUBLISHED : ST_DRAFT);
    }

    private void wireClearErrorListeners() {
        titleField.textProperty().addListener((o, a, b) -> clearErr(titleField));
        descriptionArea.textProperty().addListener((o, a, b) -> clearErr(descriptionArea));
        levelCombo.valueProperty().addListener((o, a, b) -> clearErr(levelCombo));
        orderSpinner.valueProperty().addListener((o, a, b) -> clearErr(orderSpinner));
    }

    private void chooseImageFile() {
        chooseFile(this, "Image de couverture", "*.png", "*.jpg", "*.jpeg", "*.gif").ifPresent(file -> {
            imageField.setText(file.getAbsolutePath());
            refreshPreview();
        });
    }

    private void refreshPreview() {
        previewPane.getChildren().setAll(cover(blankToNull(imageField.getText()), 56, false));
    }

    /** Fermeture simple (Annuler) : la page Cours reste telle quelle derrière. */
    private void close() {
        dismiss.run();
    }

    /* ===================== VALIDATION & SAUVEGARDE ===================== */

    private void save() {
        hideError();
        clearErr(titleField);
        clearErr(descriptionArea);
        clearErr(levelCombo);
        clearErr(orderSpinner);
        commitSpinner(orderSpinner);
        commitSpinner(hoursSpinner);

        try {
            String name = trim(titleField);
            String summary = trim(descriptionArea);
            Niveau level = levelCombo.getValue();
            int rank = TeacherUi.intValue(orderSpinner);
            int minutes = Math.max(1, TeacherUi.intValue(hoursSpinner)) * 60;
            String img = blankToNull(imageField.getText());
            boolean wantsPub = ST_PUBLISHED.equals(statusCombo.getValue());
            boolean statusChanged = !statusCombo.getValue().equals(initialStatus);

            if (name.isBlank()) {
                fail(titleField, "Veuillez saisir le titre du cours.");
            }
            if (summary.isBlank()) {
                fail(descriptionArea, "Veuillez saisir la description du cours.");
            }
            if (level == null) {
                fail(levelCombo, "Veuillez sélectionner un niveau.");
            }
            if (rank < 1) {
                fail(orderSpinner, "Veuillez indiquer un ordre valide (supérieur ou égal à 1).");
            }

            if (course == null) {
                Cours created = service.creerCours(level, name, summary, "", rank);
                created.setObjectifs(summary);
                created.setDureeMinutes(minutes);
                created.setImageCouverture(img);

                String msg = "Cours « " + name + " » créé en brouillon.";
                if (wantsPub) {
                    try {
                        created.changerStatut(StatutCours.PUBLIE);
                        msg = "Cours « " + name + " » créé et publié.";
                    } catch (IllegalStateException ex) {
                        msg = "Cours « " + name + " » créé en brouillon : ajoutez des leçons pour pouvoir le publier.";
                    }
                }
                flow.save(created);
                flow.courseSaved(created, true, msg);
            } else {
                if (statusChanged && wantsPub && !course.estPubliable()) {
                    List<String> problems = course.verifierPublication();
                    throw new IllegalArgumentException("Impossible de publier ce cours : "
                            + (problems.isEmpty() ? "le cours n'est pas encore complet." : problems.get(0)));
                }
                service.modifierCours(course, level, name, summary, course.afficherContenu(), rank);
                course.setDureeMinutes(minutes);
                course.setImageCouverture(img);
                if (statusChanged) {
                    course.changerStatut(wantsPub ? StatutCours.PUBLIE : StatutCours.BROUILLON);
                }
                flow.save(course);
                flow.courseSaved(course, false, "Cours « " + name + " » mis à jour.");
            }
            dismiss.run();   // succès : la page de détails est déjà affichée derrière, on ferme le formulaire
        } catch (IllegalArgumentException | IllegalStateException e) {
            TeacherUi.show(errorBanner, e.getMessage(), true);
        }
    }

    /* ===================== FORMULAIRE DE CHAPITRE ===================== */

    static VBox chapterForm(Cours course, Chapitre existing, Runnable onCancel, Consumer<String> onSaved) {
        TextField title = new TextField(existing == null ? "" : orDefault(existing.getTitre(), ""));
        title.getStyleClass().addAll("t-input", "ex-input", "pylo-input");
        title.setPromptText("Ex. : Fondamentaux des variables");

        TextArea desc = new TextArea(existing == null ? "" : orDefault(existing.getDescription(), ""));
        desc.getStyleClass().addAll("t-input", "ex-input", "pylo-input");
        desc.setPromptText("Présentation du chapitre (facultative)");
        desc.setWrapText(true);
        desc.setPrefRowCount(3);

        Spinner<Integer> mins = TeacherUi.spinner(0, 600, existing == null ? 30 : existing.getDureeMinutes());
        styleSpinner(mins);
        mins.getStyleClass().add("ex-input");

        Label err = TeacherUi.messageLabel();
        err.getStyleClass().add("ex-validation-message");
        TeacherUi.show(err, null, false);
        title.textProperty().addListener((o, a, b) -> TeacherUi.show(err, null, false));

        VBox content = TeacherUi.card(
                TeacherUi.label("Informations du chapitre", "card-title"),
                TeacherUi.label("Donnez un titre clair et une courte présentation.", "card-text"),
                TeacherUi.field("Titre du chapitre *", title),
                TeacherUi.field("Description", desc),
                TeacherUi.field("Durée estimée (minutes)", mins));
        content.getStyleClass().add("ex-form-card");

        Button cancel = TeacherUi.secondaryButton("Annuler", "fth-x", onCancel);
        Button save = TeacherUi.primaryButton("Enregistrer", "fth-check", () -> {
            commitSpinner(mins);
            String name = trim(title);
            if (name.isBlank()) {
                TeacherUi.show(err, "Le titre du chapitre est obligatoire.", true);
                title.requestFocus();
                return;
            }
            String summary = blankToNull(desc.getText());
            int d = TeacherUi.intValue(mins);
            String message;
            if (existing == null) {
                course.ajouterChapitre(new Chapitre(Cours.nouvelId(), name, summary, null, course.nombreChapitres() + 1, d));
                message = "Chapitre « " + name + " » ajouté.";
            } else {
                existing.setTitre(name);
                existing.setDescription(summary);
                existing.setDureeMinutes(d);
                message = "Chapitre « " + name + " » mis à jour.";
            }
            onSaved.accept(message);
        });

        VBox form = new VBox(16,
                formHeader(existing == null ? "NOUVEAU CHAPITRE" : "MODIFICATION DU CHAPITRE",
                        existing == null ? "Ajouter un chapitre" : "Modifier le chapitre",
                        course.getTitre()),
                content,
                err,
                actions(cancel, save));
        applyCardStyle(form, 560);
        attachStyles(form);
        return form;
    }

    /* ===================== UTILITAIRES (utilisés aussi par LeconStudioView) ===================== */

    static VBox field(String labelText, boolean required, Node control) {
        HBox row = new HBox(3, lbl(labelText, "pylo-field-label"));
        if (required) {
            row.getChildren().add(lbl("*", "pylo-required"));
        }
        row.setAlignment(Pos.CENTER_LEFT);
        if (control instanceof Region) {
            ((Region) control).setMaxWidth(Double.MAX_VALUE);
        }
        VBox group = new VBox(5, row, control);
        group.getStyleClass().add("pylo-field-group");
        HBox.setHgrow(group, Priority.ALWAYS);
        return group;
    }

    static void styleSpinner(Spinner<Integer> spinner) {
        spinner.getStyleClass().add("pylo-input");
        spinner.setMaxWidth(Double.MAX_VALUE);
        if (spinner.getEditor() != null) {
            spinner.getEditor().focusedProperty().addListener((o, a, focused) -> {
                if (focused) {
                    if (!spinner.getStyleClass().contains("cr-focused")) {
                        spinner.getStyleClass().add("cr-focused");
                    }
                } else {
                    spinner.getStyleClass().remove("cr-focused");
                    commitSpinner(spinner);
                }
            });
        }
    }

    static void commitSpinner(Spinner<Integer> s) {
        if (s == null || !s.isEditable() || s.getValueFactory() == null) {
            return;
        }
        try {
            Integer v = s.getValueFactory().getConverter().fromString(s.getEditor().getText());
            if (v != null) {
                s.getValueFactory().setValue(v);
            }
        } catch (RuntimeException ignored) {
            if (s.getValue() != null) {
                s.getEditor().setText(String.valueOf(s.getValue()));
            }
        }
    }

    private void fail(Node target, String msg) {
        if (!target.getStyleClass().contains("cr-error")) {
            target.getStyleClass().add("cr-error");
        }
        target.requestFocus();
        throw new IllegalArgumentException(msg);
    }

    private void hideError() {
        TeacherUi.show(errorBanner, null, false);
    }

    private static void clearErr(Node n) { n.getStyleClass().remove("cr-error"); }
    private static String trim(TextInputControl c) { return c.getText() == null ? "" : c.getText().trim(); }
}