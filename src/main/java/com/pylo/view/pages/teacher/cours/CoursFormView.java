package com.pylo.view.pages.teacher.cours;

import static com.pylo.view.pages.teacher.cours.CoursView.attachStyles;
import static com.pylo.view.pages.teacher.cours.CoursView.blankToNull;
import static com.pylo.view.pages.teacher.cours.CoursView.btn;
import static com.pylo.view.pages.teacher.cours.CoursView.chooseFile;
import static com.pylo.view.pages.teacher.cours.CoursView.cover;
import static com.pylo.view.pages.teacher.cours.CoursView.createGrid;
import static com.pylo.view.pages.teacher.cours.CoursView.hookPopup;
import static com.pylo.view.pages.teacher.cours.CoursView.lbl;
import static com.pylo.view.pages.teacher.cours.CoursView.orDefault;
import static com.pylo.view.pages.teacher.cours.CoursView.spacer;
import static com.pylo.view.pages.teacher.cours.CoursView.wrap;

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
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.List;
import java.util.function.Consumer;

/**
 * Formulaire « Créer un nouveau cours » (et modification) — reproduction exacte
 * de la modale NEW COURSE PYLO en 3 sections encadrées (#F8F8FA) :
 * 1. Informations générales · 2. Image du cours · 3. Publication.
 *
 * Affiché seul, centré, dans {@code CoursView.FormDialog} (fenêtre modale transparente).
 */
class CoursFormView extends VBox {

    private static final String ST_DRAFT = "Draft (Brouillon — préparation des leçons)";
    private static final String ST_PUBLISHED = "Published (Publié — visible aux apprenants)";

    private static final String PRESET_PYTHON = "https://images.unsplash.com/photo-1526379095098-d400fd0bf935?auto=format&fit=crop&w=800&q=80";
    private static final String PRESET_ALGO = "https://images.unsplash.com/photo-1555066931-4365d14bab8c?auto=format&fit=crop&w=800&q=80";
    private static final String PRESET_TERM = "https://images.unsplash.com/photo-1515879218367-8466d910aaa4?auto=format&fit=crop&w=800&q=80";

    private final CatalogueService service = CatalogueService.getInstance();
    private final CoursFlow flow;
    private final Cours course;
    private final String initialStatus;

    private Runnable dismiss = () -> { };

    private final Label errorBanner = new Label();
    private final TextField titleField = new TextField();
    private final TextArea descriptionArea = new TextArea();
    private final ComboBox<Niveau> levelCombo = new ComboBox<>();
    private final Spinner<Integer> orderSpinner;
    private final Spinner<Integer> hoursSpinner;
    private final TextField imageField = new TextField();
    private final StackPane previewPane = new StackPane();
    private final ComboBox<String> statusCombo = new ComboBox<>();

    private final GridPane metaGrid = new GridPane();
    private Node[] metaFields;
    private boolean compact;

    CoursFormView(CoursFlow flow, Cours course, List<Niveau> levels, Niveau selectedLevel) {
        super(0);
        this.flow = flow;
        this.course = course;

        /* Racine transparente : uniquement les variables de charte (cr-vars), aucun fond de page */
        getStyleClass().add("cr-vars");
        setStyle("-fx-background-color: transparent;");
        setAlignment(Pos.TOP_CENTER);
        setFillWidth(true);
        setMaxWidth(620);
        attachStyles(this);

        int initOrder = course == null ? 1 : Math.max(1, course.getOrdre());
        int initHours = course == null ? 5 : Math.max(1, (course.getDureeMinutes() + 30) / 60);
        orderSpinner = TeacherUi.spinner(1, 99, initOrder);
        hoursSpinner = TeacherUi.spinner(1, 500, initHours);

        configureFields(levels);
        loadValues(levels, selectedLevel);
        initialStatus = statusCombo.getValue();
        wireClearErrorListeners();

        VBox card = buildModalCard();
        card.setMaxWidth(620);
        card.setMinWidth(0);
        getChildren().add(card);
    }

    /** Appelé par la fenêtre modale : ferme (avec animation) le formulaire. */
    void setOnDismiss(Runnable dismiss) {
        this.dismiss = dismiss == null ? () -> { } : dismiss;
    }

    /* ===================== CARTE FORMULAIRE (3 SECTIONS) ===================== */

    private VBox buildModalCard() {
        Label kicker = lbl(course == null ? "NEW COURSE" : "MODIFICATION DU COURS", "lv-modal-kicker");
        Label title = lbl(course == null ? "Créer un nouveau cours" : "Modifier le cours : " + course.getTitre(),
                "cr-modal-title", "lv-modal-title");
        Label sub = wrap(lbl("Remplissez les informations du cours.", "cr-muted", "lv-modal-sub"));
        VBox headCopy = new VBox(5, kicker, title, sub);
        HBox.setHgrow(headCopy, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().addAll("cr-del-btn", "lv-close-btn");
        closeBtn.setOnAction(e -> close());

        HBox header = new HBox(12, headCopy, closeBtn);
        header.setAlignment(Pos.TOP_LEFT);
        header.getStyleClass().addAll("cr-modal-head", "lv-modal-head");

        errorBanner.getStyleClass().add("cr-error-banner");
        errorBanner.setWrapText(true);
        errorBanner.setMaxWidth(Double.MAX_VALUE);
        hideError();

        /* 1. Informations générales (grille responsive : 3 colonnes → 1 colonne) */
        metaGrid.setHgap(12);
        metaGrid.setVgap(10);
        metaFields = new Node[] {
                field("Niveau associé", true, levelCombo),
                field("Ordre du cours", true, orderSpinner),
                field("Durée estimée (heures)", false, hoursSpinner)
        };
        layoutMeta(false);

        VBox sec1 = sectionBox("1. INFORMATIONS GÉNÉRALES", null,
                field("Titre du cours", true, titleField),
                field("Description du cours", true, descriptionArea),
                metaGrid);

        /* 2. Image du cours */
        Button browseBtn = btn("+ Ajouter une image", null, "btn-secondary", this::chooseImageFile);
        HBox.setHgrow(imageField, Priority.ALWAYS);
        HBox urlRow = new HBox(10, imageField, browseBtn);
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

        VBox sec2 = sectionBox("2. IMAGE DU COURS", "Facultative",
                lbl("Image de couverture (facultative)", "pylo-field-label"),
                wrap(lbl("Une illustration pour identifier le cours. Collez un lien image ou cliquez sur « Ajouter une image ».", "cr-subtle")),
                urlRow,
                previewRow);

        /* 3. Publication */
        VBox sec3 = sectionBox("3. PUBLICATION", null,
                field("Statut", true, statusCombo));

        Button cancelBtn = btn("Annuler", null, "btn-secondary", this::close);
        Button saveBtn = btn(course == null ? "Créer le cours" : "Enregistrer les modifications", null, "btn-primary", this::save);
        HBox footer = new HBox(10, cancelBtn, saveBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().addAll("cr-modal-footer", "lv-modal-footer");

        VBox card = new VBox(16, header, errorBanner, sec1, sec2, sec3, footer);
        card.getStyleClass().addAll("cr-modal-card", "lv-modal-card");
        card.setFillWidth(true);

        /* Responsive : une seule colonne quand la carte est étroite */
        card.widthProperty().addListener((o, a, w) -> {
            boolean narrow = w.doubleValue() > 0 && w.doubleValue() < 540;
            if (narrow != compact) {
                layoutMeta(narrow);
            }
        });
        return card;
    }

    private void layoutMeta(boolean compactMode) {
        compact = compactMode;
        metaGrid.getChildren().clear();
        metaGrid.getColumnConstraints().clear();
        int cols = compactMode ? 1 : 3;
        for (int i = 0; i < cols; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / cols);
            cc.setHgrow(Priority.ALWAYS);
            metaGrid.getColumnConstraints().add(cc);
        }
        for (int i = 0; i < metaFields.length; i++) {
            metaGrid.add(metaFields[i], compactMode ? 0 : i, compactMode ? i : 0);
        }
    }

    private static VBox sectionBox(String title, String rightNote, Node... content) {
        HBox head = new HBox(8, lbl(title, "cr-section-kicker"));
        if (rightNote != null) {
            head.getChildren().addAll(spacer(), lbl(rightNote, "cr-subtle"));
        }
        head.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(10, head);
        box.getChildren().addAll(content);
        box.getStyleClass().add("cr-form-box");
        box.setFillWidth(true);
        return box;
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
        titleField.getStyleClass().add("pylo-input");
        titleField.setPromptText("Ex: Introduction à Python");
        titleField.setMaxWidth(Double.MAX_VALUE);

        descriptionArea.getStyleClass().add("pylo-input");
        descriptionArea.setPromptText("Découvrir le langage Python et apprendre à écrire ses premiers programmes.");
        descriptionArea.setWrapText(true);
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setMaxWidth(Double.MAX_VALUE);

        levelCombo.getStyleClass().add("pylo-select");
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

        imageField.getStyleClass().add("pylo-input");
        imageField.setPromptText("https://images.unsplash.com/... ou fichier local");
        imageField.setMaxWidth(Double.MAX_VALUE);
        imageField.textProperty().addListener((o, a, b) -> refreshPreview());

        statusCombo.getStyleClass().add("pylo-select");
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

    /** Fermeture simple (✕ / Annuler) : la page Cours reste telle quelle derrière. */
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
            errorBanner.setText(e.getMessage());
            errorBanner.setVisible(true);
            errorBanner.setManaged(true);
        }
    }

    /* ===================== FORMULAIRE DE CHAPITRE ===================== */

    static Node chapterForm(Cours course, Chapitre existing, Runnable onCancel, Consumer<String> onSaved) {
        TextField title = new TextField(existing == null ? "" : orDefault(existing.getTitre(), ""));
        title.getStyleClass().add("pylo-input");
        title.setPromptText("Ex: Fondamentaux des variables");

        TextArea desc = new TextArea(existing == null ? "" : orDefault(existing.getDescription(), ""));
        desc.getStyleClass().add("pylo-input");
        desc.setPromptText("Présentation du chapitre (facultative)");
        desc.setWrapText(true);
        desc.setPrefRowCount(3);

        Spinner<Integer> mins = TeacherUi.spinner(0, 600, existing == null ? 30 : existing.getDureeMinutes());
        styleSpinner(mins);

        Label err = new Label();
        err.getStyleClass().add("cr-error-banner");
        err.setVisible(false);
        err.setManaged(false);

        String heading = existing == null ? "Nouveau chapitre" : "Modifier le chapitre";
        Button close = new Button("✕");
        close.getStyleClass().addAll("cr-del-btn", "lv-close-btn");
        close.setOnAction(event -> onCancel.run());
        VBox headingBox = new VBox(4,
                lbl(heading.toUpperCase(), "cr-section-kicker", "lv-modal-kicker"),
                lbl(course.getTitre(), "cr-modal-title", "lv-modal-title"));
        HBox header = new HBox(12, headingBox, close);
        HBox.setHgrow(headingBox, Priority.ALWAYS);
        header.setAlignment(Pos.TOP_LEFT);
        header.getStyleClass().addAll("cr-modal-head", "lv-modal-head");

        Button cancel = btn("Annuler", null, "btn-secondary", onCancel);
        Button save = btn("Enregistrer", null, "btn-primary", () -> {
            commitSpinner(mins);
            String name = trim(title);
            if (name.isBlank()) {
                err.setText("Le titre du chapitre est obligatoire.");
                err.setVisible(true);
                err.setManaged(true);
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

        HBox footer = new HBox(10, cancel, save);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().addAll("cr-modal-footer", "lv-modal-footer");
        VBox form = new VBox(14,
                header,
                err,
                field("Titre du chapitre", true, title),
                field("Description", false, desc),
                field("Durée estimée (minutes)", false, mins),
                footer);
        form.getStyleClass().addAll("cr-modal-card", "lv-modal-card", "lv-root");
        form.setMaxWidth(620);
        attachStyles(form);
        return form;
    }

    /* ===================== UTILITAIRES ===================== */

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
        errorBanner.setText("");
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);
    }

    private static void clearErr(Node n) { n.getStyleClass().remove("cr-error"); }
    private static String trim(TextInputControl c) { return c.getText() == null ? "" : c.getText().trim(); }
}