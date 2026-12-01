package com.pylo.view.pages.teacher.niveau;

import com.pylo.domain.learning.Niveau;
import com.pylo.service.CatalogueService;
import com.pylo.view.pages.teacher.common.NiveauStatus;
import com.pylo.view.pages.teacher.common.TeacherUi;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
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
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Formulaire centré création / modification d'un niveau — fidèle à la modale PYLO du prototype
 * (hover jaune #FFD65A sur les boutons + calendrier DatePicker stylisé PYLO).
 *
 * Affiché seul, centré, dans {@code NiveauView.FormDialog} (fenêtre modale transparente).
 */
class NiveauFormView extends VBox {

    private static final int DEFAULT_DURATION = 7;
    private static final int DEFAULT_THRESHOLD = 70;
    private static final String STATUS_DRAFT = "Brouillon — En préparation";
    private static final String STATUS_PUBLISHED = "Publié — Visible par les apprenants";

    private final CatalogueService service = CatalogueService.getInstance();
    private final Niveau level;
    private final Runnable onClose;
    private final Consumer<String> onSaved;
    private final String cssUrl;

    /* Mise en page responsive : deux colonnes → une colonne */
    private final List<Runnable> responsive = new ArrayList<>();
    private boolean narrow;

    private final Label errorBanner = new Label();
    private final TextField codeField = new TextField();
    private final Spinner<Integer> orderSpinner;
    private final TextArea descriptionArea = new TextArea();
    private final DatePicker planDatePicker;
    private final DatePicker valDatePicker;
    private final ComboBox<String> statusCombo = new ComboBox<>();

    NiveauFormView(Niveau level, int nextOrder, Runnable onClose, Consumer<String> onSaved) {
        this(level, nextOrder, onClose, onSaved, null);
    }

    NiveauFormView(Niveau level, int nextOrder, Runnable onClose, Consumer<String> onSaved, Runnable ignored) {
        super(0);
        this.level = level;
        this.onClose = onClose;
        this.onSaved = onSaved;

        URL css = getClass().getResource(NiveauView.CSS_PATH);
        this.cssUrl = css == null ? null : css.toExternalForm();

        /* Racine transparente : uniquement les variables de charte (lv-vars), aucun fond de page */
        getStyleClass().add("lv-vars");
        setStyle("-fx-background-color: transparent;");
        setAlignment(Pos.TOP_CENTER);
        setFillWidth(true);
        setMaxWidth(580);
        if (cssUrl != null) {
            getStylesheets().add(cssUrl);
        }

        int initOrder = level == null ? Math.max(1, nextOrder) : Math.max(1, level.getOrdre());
        LocalDate initPlan = level == null || level.getDateDebut() == null ? LocalDate.now() : level.getDateDebut();
        LocalDate initVal = level == null ? null : level.getDateFin();

        orderSpinner = TeacherUi.spinner(1, 99, initOrder);
        planDatePicker = new DatePicker(initPlan);
        valDatePicker = new DatePicker(initVal);

        configureFields();
        loadValues();
        wireClearErrorListeners();

        VBox modalCard = buildModalCard();
        modalCard.setMaxWidth(580);
        modalCard.setMinWidth(0);
        getChildren().add(modalCard);
    }

    /* ===================== CARTE FORMULAIRE CENTRÉE ===================== */

    private VBox buildModalCard() {
        Label kicker = lbl(level == null ? "NOUVEAU NIVEAU" : "MODIFICATION DU NIVEAU", "lv-modal-kicker");
        Label title = lbl(level == null ? "Créer un niveau" : "Modifier — " + safeName(), "lv-modal-title");
        Label sub = lbl("Renseignez les informations essentielles de ce palier.", "lv-modal-sub");
        sub.setWrapText(true);

        VBox titleCopy = new VBox(3, kicker, title, sub);
        HBox.setHgrow(titleCopy, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("lv-close-btn");
        closeBtn.setOnAction(e -> onClose.run());

        HBox header = new HBox(12, titleCopy, closeBtn);
        header.setAlignment(Pos.TOP_LEFT);
        header.getStyleClass().add("lv-modal-head");

        errorBanner.getStyleClass().add("lv-error-banner");
        errorBanner.setWrapText(true);
        errorBanner.setMaxWidth(Double.MAX_VALUE);
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);

        GridPane row1 = twoCols(
                field("Code du niveau", true, null, codeField),
                field("Ordre du niveau", true, null, orderSpinner));

        VBox row2 = field("Description", true, null, descriptionArea);

        GridPane row3 = twoCols(
                field("Date de planification", true, "Début", planDatePicker),
                field("Date de validation prévue", false, "Cible", valDatePicker));

        VBox row4 = field("Statut de publication", false, null, statusCombo);

        VBox fields = new VBox(14, row1, row2, row3, row4);

        Button cancelBtn = actionBtn("Annuler", "btn-secondary", onClose);
        Button saveBtn = actionBtn("Enregistrer le niveau", "btn-primary", this::save);

        HBox footer = new HBox(10, cancelBtn, saveBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("lv-modal-footer");

        VBox card = new VBox(18, header, errorBanner, fields, footer);
        card.getStyleClass().add("lv-modal-card");
        card.setFillWidth(true);

        /* Responsive : une seule colonne quand la carte est étroite */
        card.widthProperty().addListener((o, a, w) -> {
            boolean n = w.doubleValue() > 0 && w.doubleValue() < 500;
            if (n != narrow) {
                narrow = n;
                responsive.forEach(Runnable::run);
            }
        });
        return card;
    }

    /* ===================== CONFIGURATION DES CHAMPS ===================== */

    private void configureFields() {
        codeField.getStyleClass().add("pylo-input");
        codeField.setPromptText("Ex: LVL-01 — Débutant");
        codeField.setMaxWidth(Double.MAX_VALUE);

        orderSpinner.getStyleClass().add("pylo-input");
        orderSpinner.setMaxWidth(Double.MAX_VALUE);
        bindFocus(orderSpinner, orderSpinner.getEditor());
        orderSpinner.getEditor().focusedProperty().addListener((o, a, focused) -> {
            if (!focused) {
                commitSpinner(orderSpinner);
            }
        });

        descriptionArea.getStyleClass().add("pylo-input");
        descriptionArea.setPromptText("Décrivez les objectifs pédagogiques et notions clés de ce niveau...");
        descriptionArea.setWrapText(true);
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setMaxWidth(Double.MAX_VALUE);

        styleDatePicker(planDatePicker, "jj/mm/aaaa");
        styleDatePicker(valDatePicker, "jj/mm/aaaa");

        statusCombo.getStyleClass().add("pylo-select");
        statusCombo.setMaxWidth(Double.MAX_VALUE);
        statusCombo.getItems().setAll(STATUS_DRAFT, STATUS_PUBLISHED);
        if (cssUrl != null) {
            statusCombo.getStylesheets().add(cssUrl);
            statusCombo.setOnShowing(e -> attachCssToScene(statusCombo.getScene()));
            statusCombo.sceneProperty().addListener((o, a, s) -> attachCssToScene(s));
        }
    }

    private void loadValues() {
        if (level == null) {
            statusCombo.getSelectionModel().select(STATUS_DRAFT);
            return;
        }
        codeField.setText(level.getNom() == null ? "" : level.getNom());
        descriptionArea.setText(level.getDescription() == null ? "" : level.getDescription());
        statusCombo.getSelectionModel().select(NiveauStatus.isComplete(level) ? STATUS_PUBLISHED : STATUS_DRAFT);
    }

    private void wireClearErrorListeners() {
        codeField.textProperty().addListener((o, a, b) -> clearErr(codeField));
        descriptionArea.textProperty().addListener((o, a, b) -> clearErr(descriptionArea));
        orderSpinner.valueProperty().addListener((o, a, b) -> clearErr(orderSpinner));
        planDatePicker.valueProperty().addListener((o, a, b) -> {
            clearErr(planDatePicker);
            clearErr(valDatePicker);
        });
        valDatePicker.valueProperty().addListener((o, a, b) -> clearErr(valDatePicker));
    }

    /* ===================== VALIDATION & SAUVEGARDE ===================== */

    private void save() {
        hideError();
        clearErr(codeField);
        clearErr(descriptionArea);
        clearErr(orderSpinner);
        clearErr(planDatePicker);
        clearErr(valDatePicker);
        commitSpinner(orderSpinner);

        try {
            String rawCode = trim(codeField);
            String desc = trim(descriptionArea);
            int ord = TeacherUi.intValue(orderSpinner);
            LocalDate start = planDatePicker.getValue();
            LocalDate end = valDatePicker.getValue();

            if (rawCode.isBlank()) {
                fail(codeField, "Veuillez saisir le code du niveau.");
            }
            if (ord < 1) {
                fail(orderSpinner, "Veuillez indiquer un ordre valide (supérieur ou égal à 1).");
            }
            if (desc.isBlank()) {
                fail(descriptionArea, "Veuillez saisir une description.");
            }
            if (start == null) {
                fail(planDatePicker, "Veuillez choisir une date de planification.");
            }
            if (end != null && end.isBefore(start)) {
                fail(valDatePicker, "La date de validation prévue doit être postérieure ou égale à la date de planification.");
            }

            int fallbackDays = level == null ? DEFAULT_DURATION : Math.max(1, level.getDuree());
            LocalDate effectiveEnd = end != null ? end : start.plusDays(fallbackDays);
            int days = (int) Math.max(1, ChronoUnit.DAYS.between(start, effectiveEnd));
            int threshold = level == null ? DEFAULT_THRESHOLD : (int) Math.round(level.getSeuilReussite());

            if (level == null) {
                service.creerNiveau(TeacherUi.currentTeacher(), rawCode, desc, ord, start, effectiveEnd, threshold, days);
                onSaved.accept("Niveau « " + rawCode + " » créé.");
            } else {
                service.modifierNiveau(level, rawCode, desc, ord, start, effectiveEnd, threshold, days);
                onSaved.accept("Niveau « " + rawCode + " » mis à jour.");
            }
        } catch (IllegalArgumentException e) {
            errorBanner.setText(e.getMessage());
            errorBanner.setVisible(true);
            errorBanner.setManaged(true);
        }
    }

    /* ===================== CALENDRIER & HELPERS ===================== */

    private void styleDatePicker(DatePicker picker, String prompt) {
        picker.getStyleClass().add("pylo-date-input");
        picker.setPromptText(prompt);
        picker.setMaxWidth(Double.MAX_VALUE);
        picker.setConverter(dateConverter());
        bindFocus(picker, picker.getEditor());

        if (cssUrl != null) {
            picker.getStylesheets().add(cssUrl);
            picker.setOnShowing(e -> attachCssToScene(picker.getScene()));
            picker.sceneProperty().addListener((o, a, s) -> attachCssToScene(s));
        }
    }

    private void attachCssToScene(Scene scene) {
        if (scene != null && cssUrl != null && !scene.getStylesheets().contains(cssUrl)) {
            scene.getStylesheets().add(cssUrl);
        }
    }

    private static StringConverter<LocalDate> dateConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : date.format(TeacherUi.DATE);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), TeacherUi.DATE);
                } catch (DateTimeParseException ignored) {
                    try {
                        return LocalDate.parse(text.trim());
                    } catch (DateTimeParseException ex) {
                        return null;
                    }
                }
            }
        };
    }

    private static VBox field(String labelText, boolean required, String rightTag, Node control) {
        HBox labelRow = new HBox(3, lbl(labelText, "pylo-field-label"));
        if (required) {
            labelRow.getChildren().add(lbl("*", "pylo-required"));
        }
        if (rightTag != null && !rightTag.isBlank()) {
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            labelRow.getChildren().addAll(spacer, lbl(rightTag, "pylo-field-tag"));
        }
        labelRow.setAlignment(Pos.CENTER_LEFT);

        VBox group = new VBox(6, labelRow, control);
        group.getStyleClass().add("pylo-field-group");
        HBox.setHgrow(group, Priority.ALWAYS);
        return group;
    }

    /** Deux champs côte à côte ; empilés en une colonne quand la carte est étroite. */
    private GridPane twoCols(Node left, Node right) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(14);
        grid.setMaxWidth(Double.MAX_VALUE);
        if (left instanceof Region) {
            ((Region) left).setMaxWidth(Double.MAX_VALUE);
        }
        if (right instanceof Region) {
            ((Region) right).setMaxWidth(Double.MAX_VALUE);
        }

        Runnable layout = () -> {
            grid.getChildren().clear();
            grid.getColumnConstraints().clear();
            int cols = narrow ? 1 : 2;
            for (int i = 0; i < cols; i++) {
                ColumnConstraints cc = new ColumnConstraints();
                cc.setPercentWidth(100.0 / cols);
                cc.setHgrow(Priority.ALWAYS);
                grid.getColumnConstraints().add(cc);
            }
            grid.add(left, 0, 0);
            grid.add(right, narrow ? 0 : 1, narrow ? 1 : 0);
        };
        responsive.add(layout);
        layout.run();
        return grid;
    }

    private static void bindFocus(Node wrapper, Node editor) {
        if (editor != null) {
            editor.focusedProperty().addListener((o, a, focused) -> {
                if (focused) {
                    if (!wrapper.getStyleClass().contains("lv-focused")) {
                        wrapper.getStyleClass().add("lv-focused");
                    }
                } else {
                    wrapper.getStyleClass().remove("lv-focused");
                }
            });
        }
    }

    private static void commitSpinner(Spinner<Integer> s) {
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
        if (!target.getStyleClass().contains("lv-error")) {
            target.getStyleClass().add("lv-error");
        }
        target.requestFocus();
        throw new IllegalArgumentException(msg);
    }

    private void hideError() {
        errorBanner.setText("");
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);
    }

    private static Button actionBtn(String text, String style, Runnable action) {
        Button b = new Button(text);
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.getStyleClass().add(style);
        b.setOnAction(e -> action.run());
        return b;
    }

    private static Label lbl(String text, String... classes) {
        Label l = new Label(text);
        l.getStyleClass().addAll(classes);
        return l;
    }

    private String safeName() {
        return level == null || level.getNom() == null || level.getNom().isBlank() ? "Sans nom" : level.getNom();
    }

    private static void clearErr(Node n) { n.getStyleClass().remove("lv-error"); }
    private static String trim(TextInputControl c) { return c.getText() == null ? "" : c.getText().trim(); }
}