package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.LearnerAssessmentService;
import com.pylo.service.LearnerAssessmentService.AttemptResult;
import com.pylo.service.LearnerAssessmentService.ResultStatus;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class LearnerAssessmentResultPage extends VBox {

    private static final DateTimeFormatter SENT_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy 'à' HH:mm", Locale.FRENCH);

    private final LearnerAssessmentService assessment = LearnerAssessmentService.getInstance();
    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();

    private final AttemptResult result;
    private final LearnerStation station;

    public LearnerAssessmentResultPage() {
        super(0);
        getStyleClass().add("assessment-page");
        addStylesheet("/css/pages/learner-station.css");
        addStylesheet("/css/pages/assessment.css");

        result = assessment.getLastResult();
        station = result != null ? findStation(result.stationNumber()) : null;

        if (result == null) {
            getChildren().add(buildEmpty());
            return;
        }

        VBox body = buildBody();
        VBox.setVgrow(body, Priority.ALWAYS);
        getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(buildBanner(), body);
    }

    private VBox buildBody() {
        VBox content = new VBox(16);
        content.getStyleClass().add("assessment-result-body");
        content.setMaxWidth(1000);
        content.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(buildHero(), buildStats());

        switch (result.status()) {
            case VALIDATED -> content.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(
                    buildNextStopCard(),
                    buildObjectsCard(),
                    buildValidatedLinks()
            );
            case FAILED -> content.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(
                    buildObjectsCard(),
                    buildFailedActions()
            );
            case WAITING -> content.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(
                    buildWaitingCard(),
                    buildWaitingActions()
            );
        }

        StackPane wrap = new StackPane(content);
        wrap.setAlignment(Pos.TOP_CENTER);
        wrap.setPadding(new Insets(24, 32, 40, 32));
        VBox.setVgrow(wrap, Priority.ALWAYS);
        return new VBox(wrap);
    }

    private HBox buildBanner() {
        FontIcon icon = new FontIcon(statusIcon());
        icon.getStyleClass().add("assessment-banner-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("assessment-banner-icon-box");
        fixSize(iconBox, 38);

        Label kicker = new Label("RÉSULTAT DU TEST");
        kicker.getStyleClass().add("assessment-banner-kicker");
        Label title = new Label("Station " + result.stationNumber() + " : " + result.stationName());
        title.getStyleClass().add("assessment-banner-title");
        title.setWrapText(true);
        VBox copy = new VBox(1, kicker, title);

        HBox left = new HBox(10, iconBox, copy);
        left.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label status = new Label(statusStamp());
        status.getStyleClass().addAll("assessment-status-chip", tone() + "-chip");

        HBox banner = new HBox(14, left, spacer, status);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("assessment-banner");
        return banner;
    }

    private HBox buildHero() {
        Label kicker = new Label(statusKicker());
        kicker.getStyleClass().addAll("assessment-result-kicker", tone() + "-text");

        Label score = new Label(result.score() + " / " + result.totalPoints());
        score.getStyleClass().addAll("assessment-score", tone() + "-text");

        Label note = new Label(result.status() == ResultStatus.WAITING
                ? "Note partielle auto-corrigée" : "Note obtenue");
        note.getStyleClass().add("assessment-score-note");

        Label threshold = new Label("Seuil de réussite : " + result.threshold() + "/" + result.totalPoints());
        threshold.getStyleClass().add("assessment-threshold");

        VBox left = new VBox(3, kicker, score, note, threshold);

        if (result.status() == ResultStatus.VALIDATED) {
            FontIcon check = new FontIcon("fth-check-circle");
            check.getStyleClass().add("assessment-passport-icon");
            Label passport = new Label("Ajouté à ton passeport", check);
            passport.getStyleClass().add("assessment-passport");
            left.getChildren().add(passport);
        } else if (result.status() == ResultStatus.FAILED) {
            FontIcon lock = new FontIcon("fth-lock");
            lock.getStyleClass().add("assessment-locked-icon");
            Label locked = new Label("La station suivante reste verrouillée", lock);
            locked.getStyleClass().add("assessment-locked");
            left.getChildren().add(locked);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label stamp = new Label(statusStamp());
        stamp.getStyleClass().addAll("assessment-stamp", tone() + "-stamp");
        stamp.setRotate(-7);

        HBox hero = new HBox(20, left, spacer, stamp);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().addAll("card", "assessment-result-hero", tone());
        return hero;
    }

    private FlowPane buildStats() {
        FlowPane stats = new FlowPane(12, 12);
        stats.getStyleClass().add("assessment-stats");
        stats.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(
                statCard("Bonnes réponses",
                        result.correctAnswers() + " / " + result.autoQuestionCount() + " QCM",
                        "fth-check-circle", "assessment-stat-green"),
                statCard("Temps utilisé", formatDuration(result.timeUsedSeconds()),
                        "fth-clock", "assessment-stat-violet"),
                statCard("Tentative",
                        result.attemptNumber() + " / " + result.attemptsAllowed(),
                        "fth-repeat", "assessment-stat-gold")
        );
        if (result.status() == ResultStatus.WAITING) {
            stats.getChildren().add(statCard("Envoyé le",
                    result.submittedAt().format(SENT_FORMAT),
                    "fth-calendar", "assessment-stat-blue"));
        }
        return stats;
    }

    private VBox statCard(String label, String value, String iconLiteral, String tone) {
        FontIcon icon = new FontIcon(iconLiteral);
        icon.getStyleClass().add("assessment-stat-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().addAll("assessment-stat-icon-box", tone + "-icon");
        fixSize(iconBox, 34);

        Label labelNode = new Label(label);
        labelNode.getStyleClass().add("assessment-stat-label");
        Label valueNode = new Label(value);
        valueNode.getStyleClass().add("assessment-stat-value");
        valueNode.setWrapText(true);

        VBox card = new VBox(6, iconBox, labelNode, valueNode);
        card.getStyleClass().addAll("assessment-stat-card", tone);
        card.setPrefWidth(220);
        return card;
    }

    private VBox buildNextStopCard() {
        LearnerStation next = station != null ? stationService.getNextStation(station) : null;

        Label kicker = new Label("PROCHAIN ARRÊT");
        kicker.getStyleClass().add("assessment-next-kicker");

        Label stationChip = new Label(next != null ? "STATION " + next.number() : "TERMINUS");
        stationChip.getStyleClass().add("assessment-next-station");
        Label type = new Label(next != null ? "COURS" : "PARCOURS TERMINÉ");
        type.getStyleClass().add("assessment-next-type");
        HBox meta = new HBox(8, stationChip, type);
        meta.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(next != null ? next.name() : "Toutes les stations sont terminées");
        title.getStyleClass().add("assessment-next-title");

        Label description = new Label(next != null
                ? next.description()
                : "Tu as terminé le parcours. Ton passeport est complet.");
        description.getStyleClass().add("assessment-next-text");
        description.setWrapText(true);
        description.setMaxWidth(Double.MAX_VALUE);

        Button action = new Button(next != null ? "Station suivante" : "Terminus");
        action.getStyleClass().add("station-primary-button");
        action.setGraphic(new FontIcon(next != null ? "fth-arrow-right" : "fth-flag"));
        action.setContentDisplay(ContentDisplay.RIGHT);
        action.setGraphicTextGap(8);
        action.setOnAction(e -> {
            if (next != null) {
                stationService.openStation(next);
                navigation.navigateTo(Route.STATION_DETAIL);
            } else {
                navigation.navigateTo(Route.DASHBOARD);
            }
        });

        VBox copy = new VBox(5, kicker, meta, title, description);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox card = new HBox(18, copy, action);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().addAll("card", "assessment-next-card");
        return new VBox(card);
    }

    private VBox buildObjectsCard() {
        FontIcon icon = new FontIcon("fth-search");
        icon.getStyleClass().add("assessment-objects-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("assessment-objects-icon-box");
        fixSize(iconBox, 40);

        Label title = new Label("Objets trouvés");
        title.getStyleClass().add("assessment-objects-title");

        int wrong = result.wrongAnswers();
        Label text = new Label(wrong == 0
                ? "Aucune nouvelle erreur ajoutée à tes Objets trouvés."
                : wrong + " erreur" + (wrong > 1 ? "s" : "") + " ajoutée" + (wrong > 1 ? "s" : "")
                + " à tes Objets trouvés.");
        text.getStyleClass().add("assessment-objects-text");
        text.setWrapText(true);
        text.setMaxWidth(Double.MAX_VALUE);

        Label note = new Label("Les corrigés du test restent masqués.");
        note.getStyleClass().add("assessment-objects-note");

        VBox copy = new VBox(3, title, text, note);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox card = new HBox(14, iconBox, copy);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().addAll("card", "assessment-objects-card");
        return new VBox(card);
    }

    private VBox buildFailedActions() {
        VBox card = new VBox(12);
        card.getStyleClass().addAll("card", "assessment-actions-card");

        if (result.attemptsRemaining() > 0) {
            Label title = new Label("Tentatives restantes");
            title.getStyleClass().add("assessment-actions-title");

            Label counter = new Label(result.attemptsRemaining() + " tentative"
                    + (result.attemptsRemaining() > 1 ? "s" : "") + " restante"
                    + (result.attemptsRemaining() > 1 ? "s" : "")
                    + " sur " + result.attemptsAllowed());
            counter.getStyleClass().add("assessment-attempts-counter");

            long wait = assessment.retryWaitSeconds();
            Label info = new Label();
            info.getStyleClass().add("assessment-actions-text");
            info.setWrapText(true);
            if (wait > 0) {
                info.setText("Un délai est actif. Nouvel essai possible dans " + formatDuration(wait) + ".");
            } else {
                info.setText("Aucun délai d'attente : tu peux repasser le test dès maintenant.");
            }

            HBox actions = new HBox(10);
            actions.setAlignment(Pos.CENTER_LEFT);
            if (assessment.canRetry()) {
                Button retry = new Button("Repasser le test");
                retry.getStyleClass().add("station-primary-button");
                retry.setGraphic(new FontIcon("fth-refresh-cw"));
                retry.setOnAction(e -> {
                    if (assessment.startRetry()) {
                        navigation.navigateTo(Route.ASSESSMENT_TEST);
                    }
                });
                actions.getChildren().add(retry);
            }
            actions.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(buildObjectsButton(), buildStationButton());

            card.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(title, counter, info, actions);
        } else {
            Label title = new Label("Échec définitif");
            title.getStyleClass().add("assessment-actions-title");

            Label counter = new Label("0 / " + result.attemptsAllowed() + " tentatives restantes");
            counter.getStyleClass().add("assessment-attempts-zero");

            Label rule = new Label(result.finalFailureRule());
            rule.getStyleClass().add("assessment-actions-text");
            rule.setWrapText(true);
            rule.setMaxWidth(Double.MAX_VALUE);

            HBox actions = new HBox(10, buildObjectsButton(), buildStationButton());
            actions.setAlignment(Pos.CENTER_LEFT);

            card.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(title, counter, rule, actions);
        }

        return card;
    }

    private VBox buildWaitingCard() {
        FontIcon icon = new FontIcon("fth-clock");
        icon.getStyleClass().add("assessment-waiting-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("assessment-waiting-icon-box");
        fixSize(iconBox, 48);

        Label title = new Label("Ta copie est chez l'enseignant");
        title.getStyleClass().add("assessment-waiting-title");

        Label text = new Label("La station suivante reste fermée jusqu'à la validation par l'enseignant.");
        text.getStyleClass().add("assessment-waiting-text");
        text.setWrapText(true);
        text.setMaxWidth(Double.MAX_VALUE);

        FontIcon bell = new FontIcon("fth-bell");
        bell.getStyleClass().add("assessment-waiting-bell");
        Label notice = new Label("La cloche de notifications te préviendra dès que la correction sera disponible.", bell);
        notice.getStyleClass().add("assessment-waiting-notice");
        notice.setWrapText(true);
        notice.setMaxWidth(Double.MAX_VALUE);

        Label sent = new Label("Copie envoyée le " + result.submittedAt().format(SENT_FORMAT));
        sent.getStyleClass().add("assessment-waiting-date");

        VBox copy = new VBox(5, title, text, notice, sent);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox card = new HBox(16, iconBox, copy);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().addAll("card", "assessment-waiting-card");
        return new VBox(card);
    }

    private VBox buildWaitingActions() {
        Button back = buildStationButton();
        Label line = link("Retour à Ma Ligne", Route.DASHBOARD);

        HBox actions = new HBox(16, back, line);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(actions);
        card.getStyleClass().addAll("card", "assessment-actions-card");
        return card;
    }

    private HBox buildValidatedLinks() {
        Label line = link("Retour à Ma Ligne", Route.DASHBOARD);
        Label passport = link("Voir mon passeport", Route.MY_PROGRESSION);
        HBox row = new HBox(18, line, passport);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Button buildObjectsButton() {
        Button button = new Button("Voir mes objets trouvés");
        button.getStyleClass().add("station-secondary-button");
        button.setGraphic(new FontIcon("fth-search"));
        button.setOnAction(e -> navigation.navigateTo(Route.MY_BADGES));
        return button;
    }

    private Button buildStationButton() {
        Button button = new Button("Retour à la station");
        button.getStyleClass().add("station-primary-button");
        button.setOnAction(e -> {
            if (station != null) {
                stationService.openStation(station);
            }
            navigation.navigateTo(Route.STATION_DETAIL);
        });
        return button;
    }

    private Label link(String text, Route route) {
        Label link = new Label(text);
        link.getStyleClass().add("assessment-link");
        link.setCursor(Cursor.HAND);
        link.setOnMouseClicked(e -> navigation.navigateTo(route));
        return link;
    }

    private VBox buildEmpty() {
        Label title = new Label("Aucun résultat disponible");
        title.getStyleClass().add("assessment-question-text");
        Label text = new Label("Passe le test de la station pour afficher un résultat.");
        text.getStyleClass().add("assessment-helper");
        text.setWrapText(true);
        Button back = new Button("Retour à la station");
        back.getStyleClass().add("station-primary-button");
        back.setOnAction(e -> navigation.navigateTo(Route.STATION_DETAIL));
        VBox card = new VBox(10, title, text, back);
        card.getStyleClass().addAll("card", "assessment-question-card");
        VBox body = new VBox(card);
        body.setPadding(new Insets(32));
        return body;
    }

    private LearnerStation findStation(String number) {
        return stationService.getStations().stream()
                .filter(candidate -> candidate.number().equals(number))
                .findFirst()
                .orElse(null);
    }

    private String statusKicker() {
        return switch (result.status()) {
            case VALIDATED -> "TEST VALIDÉ";
            case FAILED -> "TEST ÉCHOUÉ";
            case WAITING -> "CORRECTION EN ATTENTE";
        };
    }

    private String statusStamp() {
        return switch (result.status()) {
            case VALIDATED -> "VALIDÉ";
            case FAILED -> "ÉCHOUÉ";
            case WAITING -> "EN ATTENTE";
        };
    }

    private String statusIcon() {
        return switch (result.status()) {
            case VALIDATED -> "fth-check-circle";
            case FAILED -> "fth-x-circle";
            case WAITING -> "fth-clock";
        };
    }

    private String tone() {
        return switch (result.status()) {
            case VALIDATED -> "assessment-result-validated";
            case FAILED -> "assessment-result-failed";
            case WAITING -> "assessment-result-waiting";
        };
    }

    private String formatDuration(long totalSeconds) {
        long minutes = totalSeconds / 60;
        long seconds = Math.max(0, totalSeconds % 60);
        if (minutes <= 0) {
            return seconds + " s";
        }
        return minutes + " min " + String.format("%02d", seconds) + " s";
    }

    private void addStylesheet(String path) {
        URL stylesheet = getClass().getResource(path);
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : " + path);
        }
        getStylesheets().add(stylesheet.toExternalForm());
    }

    private void fixSize(Region region, double size) {
        region.setMinSize(size, size);
        region.setPrefSize(size, size);
        region.setMaxSize(size, size);
    }
}

