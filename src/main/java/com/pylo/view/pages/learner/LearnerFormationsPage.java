package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.Formation;
import com.pylo.service.FormationCatalogService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.util.List;
import java.util.Locale;

public class LearnerFormationsPage extends VBox {

    private final FormationCatalogService catalog = FormationCatalogService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();

    public LearnerFormationsPage() {
        super(16);
        getStyleClass().add("page");
        setMinWidth(0);
        loadStylesheet("/css/pages/learner-station.css");
        loadStylesheet("/css/pages/learner-formations.css");

        getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(buildHeader(), buildCurrentBanner(), buildCatalog());
    }

    private void loadStylesheet(String path) {
        URL stylesheet = getClass().getResource(path);
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : " + path);
        }
        getStylesheets().add(stylesheet.toExternalForm());
    }

    private VBox buildHeader() {
        Label kicker = new Label("CATALOGUE DES PARCOURS");
        kicker.getStyleClass().add("formations-kicker");
        Label title = new Label("Formations");
        title.getStyleClass().add("formations-title");
        Text subtitle = new Text("Découvre les parcours créés par les enseignants, consulte leur mini-map de niveaux et choisis ta prochaine formation quand ton parcours actuel sera terminé.");
        subtitle.getStyleClass().add("formations-subtitle");
        subtitle.setWrappingWidth(680);
        VBox header = new VBox(5, kicker, title, subtitle);
        header.getStyleClass().add("formations-header");
        return header;
    }

    private HBox buildCurrentBanner() {
        Formation current = catalog.getCurrentFormation();
        int progress = catalog.getCurrentProgress();

        FontIcon icon = new FontIcon("fth-compass");
        icon.getStyleClass().add("formations-current-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("formations-current-icon-box");
        iconBox.setMinSize(42, 42);
        iconBox.setPrefSize(42, 42);
        iconBox.setMaxSize(42, 42);

        Label title = new Label("Formation en cours : " + current.title() + " — Progression : " + progress + " %");
        title.getStyleClass().add("formations-current-title");
        title.setWrapText(true);
        Label rule = new Label("Tu ne peux suivre qu'une seule formation à la fois. Termine ta formation actuelle pour t'inscrire à un nouveau parcours.");
        rule.getStyleClass().add("formations-current-rule");
        rule.setWrapText(true);

        VBox copy = new VBox(4, title, rule);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Label progressBadge = new Label(progress >= 100 ? "Terminée" : "Inscription verrouillée");
        progressBadge.getStyleClass().addAll("formations-state-badge",
                progress >= 100 ? "formations-state-done" : "formations-state-locked");

        HBox banner = new HBox(14, iconBox, copy, progressBadge);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().addAll("card", "formations-current-banner");
        return banner;
    }

    private VBox buildCatalog() {
        Label title = new Label("Parcours proposés");
        title.getStyleClass().add("section-title");
        Label hint = new Label("Clique sur « Voir le programme » pour afficher la mini-map des niveaux.");
        hint.getStyleClass().add("results-section-detail");
        HBox header = new HBox(12, title, hint);

        FlowPane grid = new FlowPane(14, 14);
        for (Formation formation : catalog.getFormations()) {
            grid.getChildren().add(buildFormationCard(formation));
        }

        VBox box = new VBox(12, header, grid);
        return box;
    }

    private VBox buildFormationCard(Formation formation) {
        boolean current = catalog.isCurrent(formation);

        Label level = new Label(formation.level());
        level.getStyleClass().add("formations-level-chip");
        Label badge = new Label(current ? "Inscrit — En cours" : "Formation enseignant");
        badge.getStyleClass().addAll("formations-card-badge",
                current ? "formations-badge-current" : "formations-badge-other");
        HBox top = new HBox(8, level, spacer(), badge);
        top.setAlignment(Pos.CENTER_LEFT);

        Label name = new Label(formation.title());
        name.getStyleClass().add("formations-card-title");
        name.setWrapText(true);
        Label teacher = new Label("Par " + formation.teacher());
        teacher.getStyleClass().add("formations-teacher");

        Text desc = new Text(formation.description());
        desc.getStyleClass().add("formations-desc");
        desc.setWrappingWidth(300);

        HBox meta = new HBox(10,
                meta("fth-clock", formation.duration()),
                meta("fth-layers", formation.levelCount() + " niveaux"),
                meta("fth-book-open", formation.courseCount() + " cours"));
        meta.setAlignment(Pos.CENTER_LEFT);

        Label rating = new Label(String.format(Locale.FRENCH, "★ %.1f / 5", formation.rating()));
        rating.getStyleClass().add("formations-rating");

        FlowPane skills = new FlowPane(6, 6);
        for (String skill : formation.skills()) {
            Label chip = new Label(skill);
            chip.getStyleClass().add("formations-skill-chip");
            skills.getChildren().add(chip);
        }

        Button view = new Button("Voir le programme");
        view.getStyleClass().add("station-secondary-button");
        view.setOnAction(e -> showProgramModal(formation));

        Button enroll = buildEnrollButton(formation, null);

        HBox actions = new HBox(10, view, enroll);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, top, name, teacher, desc, meta, rating, skills, actions);
        card.getStyleClass().addAll("card", "formation-card");
        if (current) {
            card.getStyleClass().add("formation-card-current");
        }
        card.setPrefWidth(340);
        return card;
    }

    private HBox meta(String iconCode, String text) {
        FontIcon icon = new FontIcon(iconCode);
        icon.getStyleClass().add("formations-meta-icon");
        Label label = new Label(text);
        label.getStyleClass().add("formations-meta-text");
        HBox box = new HBox(5, icon, label);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private Button buildEnrollButton(Formation formation, Runnable afterAction) {
        boolean current = catalog.isCurrent(formation);
        Button button = new Button(current ? "Continuer la formation" : "S'inscrire");
        button.getStyleClass().add(current ? "station-primary-button" : "station-secondary-button");

        if (current) {
            button.setOnAction(e -> {
                if (afterAction != null) afterAction.run();
                navigation.navigateTo(Route.MY_LEVELS);
            });
            return button;
        }

        if (catalog.canEnroll(formation)) {
            button.setOnAction(e -> {
                catalog.enroll(formation);
                if (afterAction != null) afterAction.run();
                navigation.navigateTo(Route.MY_LEVELS);
            });
            return button;
        }

        button.getStyleClass().add("formations-enroll-locked");
        button.setGraphic(new FontIcon("fth-lock"));
        button.setTooltip(new Tooltip(catalog.enrollmentBlockMessage()));
        button.setOnAction(e -> showBlockedAlert());
        return button;
    }

    private void showBlockedAlert() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, catalog.enrollmentBlockMessage(), ButtonType.OK);
        alert.setTitle("Inscription bloquée");
        alert.setHeaderText("Formation en cours");
        alert.showAndWait();
    }

    private void showProgramModal(Formation formation) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Programme de la formation");
        dialog.initModality(Modality.WINDOW_MODAL);
        if (getScene() != null && getScene().getWindow() != null) {
            dialog.initOwner(getScene().getWindow());
        }

        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().add(ButtonType.CLOSE);
        pane.setContent(buildDetail(formation, dialog::close));
        pane.getStyleClass().add("formation-modal-pane");
        pane.setPrefWidth(920);
        pane.setMaxWidth(920);

        Button close = (Button) pane.lookupButton(ButtonType.CLOSE);
        close.setText("Fermer");
        close.getStyleClass().add("station-secondary-button");

        URL css = getClass().getResource("/css/pages/learner-formations.css");
        if (css != null) {
            pane.getStylesheets().add(css.toExternalForm());
        }
        URL stationCss = getClass().getResource("/css/pages/learner-station.css");
        if (stationCss != null) {
            pane.getStylesheets().add(stationCss.toExternalForm());
        }

        pane.getScene().setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ESCAPE -> dialog.close();
                default -> { }
            }
        });

        dialog.showAndWait();
    }

    private VBox buildDetail(Formation formation, Runnable closeModal) {
        Label kicker = new Label("PROGRAMME DE LA FORMATION");
        kicker.getStyleClass().add("formations-kicker");
        Label title = new Label(formation.title());
        title.getStyleClass().add("section-title");
        Label by = new Label("Enseignant : " + formation.teacher() + " — " + formation.teacherBio());
        by.getStyleClass().add("formations-detail-teacher");
        by.setWrapText(true);

        VBox about = infoBlock("Description", formation.description());
        VBox prereq = listBlock("Prérequis", formation.prerequisites(), "fth-check-circle");
        VBox objectives = listBlock("Objectifs pédagogiques", formation.objectives(), "fth-target");
        VBox map = buildMiniMap(formation);

        HBox columns = new HBox(14, new VBox(12, about, prereq, objectives), map);
        HBox.setHgrow(columns.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(map, Priority.ALWAYS);
        ((VBox) columns.getChildren().get(0)).setMaxWidth(Double.MAX_VALUE);

        Button enroll = buildEnrollButton(formation, closeModal);
        HBox actions = new HBox(10, enroll);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, kicker, title, by, columns, actions);
        card.getStyleClass().addAll("card", "formation-detail");
        card.setPadding(new Insets(4));
        return card;
    }

    private VBox infoBlock(String title, String text) {
        Label t = new Label(title);
        t.getStyleClass().add("formations-block-title");
        Label body = new Label(text);
        body.getStyleClass().add("formations-block-text");
        body.setWrapText(true);
        return new VBox(4, t, body);
    }

    private VBox listBlock(String title, List<String> items, String iconCode) {
        Label t = new Label(title);
        t.getStyleClass().add("formations-block-title");
        VBox rows = new VBox(6);
        for (String item : items) {
            FontIcon icon = new FontIcon(iconCode);
            icon.getStyleClass().add("formations-list-icon");
            Label label = new Label(item);
            label.getStyleClass().add("formations-block-text");
            label.setWrapText(true);
            HBox row = new HBox(8, icon, label);
            row.setAlignment(Pos.TOP_LEFT);
            rows.getChildren().add(row);
        }
        return new VBox(6, t, rows);
    }

    private VBox buildMiniMap(Formation formation) {
        Label title = new Label("Mini-map des niveaux");
        title.getStyleClass().add("formations-block-title");
        Label hint = new Label("Les étapes et seuils prévus par l'enseignant.");
        hint.getStyleClass().add("results-section-detail");

        VBox steps = new VBox(0);
        List<Formation.FormationLevel> levels = formation.levels();
        for (int i = 0; i < levels.size(); i++) {
            Formation.FormationLevel level = levels.get(i);
            boolean last = i == levels.size() - 1;

            Label dot = new Label(String.valueOf(i + 1));
            dot.getStyleClass().add("formation-map-dot");
            if (last) dot.getStyleClass().add("formation-map-dot-final");

            Region line = new Region();
            line.setMinWidth(2);
            line.setPrefWidth(2);
            line.setMaxWidth(2);
            line.setMinHeight(last ? 0 : 24);
            line.setPrefHeight(last ? 0 : 24);
            line.getStyleClass().add("formation-map-line");
            if (last) { line.setVisible(false); line.setManaged(false); }

            VBox rail = new VBox(dot, line);
            rail.setAlignment(Pos.TOP_CENTER);
            rail.setMinWidth(28);

            Label name = new Label(level.name());
            name.getStyleClass().add("formation-map-name");
            name.setWrapText(true);
            Label threshold = new Label(level.threshold());
            threshold.getStyleClass().add("formation-map-threshold");
            threshold.setWrapText(true);
            VBox text = new VBox(2, name, threshold);
            text.setPadding(new javafx.geometry.Insets(2, 0, last ? 0 : 14, 0));

            HBox row = new HBox(10, rail, text);
            row.setAlignment(Pos.TOP_LEFT);
            steps.getChildren().add(row);
        }

        VBox box = new VBox(8, title, hint, steps);
        box.getStyleClass().add("formation-map");
        box.setMinWidth(280);
        return box;
    }

    private Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }
}

