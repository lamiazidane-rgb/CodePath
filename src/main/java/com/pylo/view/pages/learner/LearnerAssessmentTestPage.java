package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.LearnerAssessmentService;
import com.pylo.service.LearnerAssessmentService.Choice;
import com.pylo.service.LearnerAssessmentService.Question;
import com.pylo.service.LearnerAssessmentService.TestDefinition;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class LearnerAssessmentTestPage extends VBox {

    private final LearnerAssessmentService assessment = LearnerAssessmentService.getInstance();
    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();

    private final LearnerStation station;
    private final TestDefinition definition;
    private final List<Button> dots = new ArrayList<>();
    private final Label counterLabel = new Label();
    private final Label timerLabel = new Label();
    private final HBox timerChip = new HBox(6);
    private final VBox questionHost = new VBox();
    private final Label warning = new Label();
    private final Button previousButton = new Button("Précédente");
    private final Button nextButton = new Button("Suivante");
    private final Button submitButton = new Button("Envoyer");

    private int currentIndex;
    private boolean confirmSubmit;
    private Timeline timer;

    public LearnerAssessmentTestPage() {
        super(0);
        getStyleClass().add("assessment-page");
        addStylesheet("/css/pages/learner-station.css");
        addStylesheet("/css/pages/assessment.css");

        station = assessment.getStation();
        definition = assessment.getDefinition();

        if (station == null || definition == null || !assessment.isActive()) {
            getChildren().add(buildUnavailable());
            return;
        }

        warning.getStyleClass().add("assessment-warning");
        warning.setWrapText(true);
        warning.setMaxWidth(Double.MAX_VALUE);
        warning.setVisible(false);
        warning.setManaged(false);

        previousButton.getStyleClass().add("station-secondary-button");
        nextButton.getStyleClass().add("station-secondary-button");
        submitButton.getStyleClass().add("station-primary-button");

        previousButton.setOnAction(e -> showQuestion(currentIndex - 1));
        nextButton.setOnAction(e -> showQuestion(currentIndex + 1));
        submitButton.setOnAction(e -> submit(false));

        VBox body = buildBody();
        VBox.setVgrow(body, Priority.ALWAYS);
        getChildren().addAll(buildBanner(), body);
        showQuestion(0);

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                stopTimer();
            }
        });

        startTimer();
    }

    private VBox buildBody() {
        VBox body = new VBox(16);
        body.getStyleClass().add("assessment-body");
        body.setMaxWidth(1000);
        body.getChildren().addAll(questionHost, warning, buildNavigation());

        StackPane wrap = new StackPane(body);
        wrap.setAlignment(Pos.TOP_CENTER);
        wrap.setPadding(new Insets(24, 32, 40, 32));
        VBox.setVgrow(wrap, Priority.ALWAYS);
        return new VBox(wrap);
    }

    private HBox buildBanner() {
        FontIcon shield = new FontIcon("fth-award");
        shield.getStyleClass().add("assessment-banner-icon");
        StackPane iconBox = new StackPane(shield);
        iconBox.getStyleClass().add("assessment-banner-icon-box");
        fixSize(iconBox, 38);

        Label kicker = new Label("TEST DE LA STATION");
        kicker.getStyleClass().add("assessment-banner-kicker");
        Label title = new Label(station.label());
        title.getStyleClass().add("assessment-banner-title");
        title.setWrapText(true);
        VBox copy = new VBox(1, kicker, title);

        HBox left = new HBox(10, iconBox, copy);
        left.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        counterLabel.getStyleClass().add("assessment-counter");
        timerChip.getStyleClass().add("assessment-timer");
        timerChip.setAlignment(Pos.CENTER_LEFT);
        FontIcon clock = new FontIcon("fth-clock");
        clock.getStyleClass().add("assessment-timer-icon");
        timerLabel.getStyleClass().add("assessment-timer-text");
        timerChip.getChildren().addAll(clock, timerLabel);
        if (definition.durationSeconds() <= 0) {
            timerChip.setVisible(false);
            timerChip.setManaged(false);
        }

        Label quit = new Label("Quitter");
        quit.getStyleClass().add("assessment-quit");
        quit.setCursor(Cursor.HAND);
        quit.setOnMouseClicked(e -> {
            stationService.openStation(station);
            navigation.navigateTo(Route.STATION_DETAIL);
        });

        HBox banner = new HBox(14, left, spacer, counterLabel, timerChip, quit);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("assessment-banner");
        return banner;
    }

    private VBox buildNavigation() {
        Label title = new Label("Navigation des questions");
        title.getStyleClass().add("assessment-nav-title");

        FlowPane dotRow = new FlowPane(8, 8);
        dotRow.getStyleClass().add("assessment-dot-row");
        for (int i = 0; i < definition.questions().size(); i++) {
            final int index = i;
            Button dot = new Button(String.format("%02d", i + 1));
            dot.getStyleClass().add("assessment-dot");
            dot.setOnAction(e -> showQuestion(index));
            dots.add(dot);
            dotRow.getChildren().add(dot);
        }

        HBox actions = new HBox(8, previousButton, nextButton, spacer(), submitButton);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(12, title, dotRow, actions);
        card.getStyleClass().addAll("card", "assessment-nav-card");
        return card;
    }

    private void showQuestion(int index) {
        if (definition == null || index < 0 || index >= definition.questions().size()) {
            return;
        }
        currentIndex = index;
        confirmSubmit = false;
        submitButton.setText("Envoyer");
        hideWarning();
        questionHost.getChildren().setAll(buildQuestion(definition.questions().get(index), index));
        counterLabel.setText("Question " + (index + 1) + " sur " + definition.questions().size());
        previousButton.setDisable(index == 0);
        nextButton.setDisable(index == definition.questions().size() - 1);
        refreshDots();
    }

    private VBox buildQuestion(Question question, int index) {
        Label kicker = new Label("QUESTION " + String.format("%02d", index + 1)
                + " · " + (question.qcm() ? "CHOIX MULTIPLE" : "EXERCICE DE CODE"));
        kicker.getStyleClass().add("assessment-question-kicker");

        Label points = new Label(question.points() + " points");
        points.getStyleClass().add("assessment-points");

        HBox header = new HBox(8, kicker, spacer(), points);
        header.setAlignment(Pos.CENTER_LEFT);

        Label prompt = new Label(question.prompt());
        prompt.getStyleClass().add("assessment-question-text");
        prompt.setWrapText(true);
        prompt.setMaxWidth(Double.MAX_VALUE);

        VBox answer = question.qcm() ? buildChoices(question, index) : buildCodeAnswer(question, index);

        FontIcon savedIcon = new FontIcon("fth-check");
        savedIcon.getStyleClass().add("assessment-saved-icon");
        Label saved = new Label("Réponse enregistrée automatiquement", savedIcon);
        saved.getStyleClass().add("assessment-saved");

        VBox card = new VBox(14, header, prompt, answer, saved);
        card.getStyleClass().addAll("card", "assessment-question-card");
        return card;
    }

    private VBox buildChoices(Question question, int index) {
        VBox box = new VBox(8);
        box.getStyleClass().add("assessment-choices");
        ToggleGroup group = new ToggleGroup();
        String saved = assessment.getAnswer(index);

        for (Choice choice : question.choices()) {
            RadioButton option = new RadioButton(choice.id().toUpperCase() + ". " + choice.text());
            option.setToggleGroup(group);
            option.setWrapText(true);
            option.setMaxWidth(Double.MAX_VALUE);
            option.getStyleClass().add("assessment-choice");
            option.setUserData(choice.id());
            if (choice.id().equals(saved)) {
                option.setSelected(true);
            }
            option.setOnAction(e -> {
                assessment.answer(index, choice.id());
                onAnswerChanged();
            });
            box.getChildren().add(option);
        }
        return box;
    }

    private VBox buildCodeAnswer(Question question, int index) {
        TextArea area = new TextArea(assessment.getAnswer(index));
        area.getStyleClass().add("assessment-code-area");
        area.setPromptText("Écris ton code ici...");
        area.setPrefRowCount(6);
        area.setWrapText(false);
        area.textProperty().addListener((obs, oldValue, newValue) -> {
            assessment.answer(index, newValue);
            onAnswerChanged();
        });

        VBox box = new VBox(6, area);
        if (question.helper() != null && !question.helper().isBlank()) {
            Label helper = new Label(question.helper());
            helper.getStyleClass().add("assessment-helper");
            helper.setWrapText(true);
            helper.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().add(helper);
        }
        return box;
    }

    private void onAnswerChanged() {
        confirmSubmit = false;
        submitButton.setText("Envoyer");
        hideWarning();
        refreshDots();
    }

    private void refreshDots() {
        for (int i = 0; i < dots.size(); i++) {
            Button dot = dots.get(i);
            dot.getStyleClass().removeAll("assessment-dot-answered", "assessment-dot-active");
            if (assessment.hasAnswer(i)) {
                dot.getStyleClass().add("assessment-dot-answered");
            }
            if (i == currentIndex) {
                dot.getStyleClass().add("assessment-dot-active");
            }
        }
    }

    private void submit(boolean forced) {
        if (!assessment.isActive()) {
            return;
        }

        if (!forced && assessment.unansweredCount() > 0 && !confirmSubmit) {
            confirmSubmit = true;
            submitButton.setText("Confirmer l'envoi");
            showWarning();
            return;
        }

        stopTimer();
        assessment.submit();
        navigation.navigateTo(Route.ASSESSMENT_RESULT);
    }

    private void showWarning() {
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < definition.questions().size(); i++) {
            if (!assessment.hasAnswer(i)) {
                missing.add(String.format("%02d", i + 1));
            }
        }
        warning.setText("Il reste " + missing.size() + " question" + (missing.size() > 1 ? "s" : "")
                + " sans réponse : " + String.join(", ", missing)
                + ". Clique sur Confirmer l'envoi pour valider.");
        warning.setVisible(true);
        warning.setManaged(true);
    }

    private void hideWarning() {
        warning.setVisible(false);
        warning.setManaged(false);
    }

    private void startTimer() {
        if (definition == null || definition.durationSeconds() <= 0) {
            return;
        }
        updateTimer();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            updateTimer();
            if (assessment.remainingSeconds() <= 0) {
                stopTimer();
                submit(true);
            }
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    private void updateTimer() {
        long remaining = assessment.remainingSeconds();
        if (remaining < 0) {
            return;
        }
        long minutes = remaining / 60;
        long seconds = remaining % 60;
        timerLabel.setText(String.format("%02d:%02d", minutes, seconds));
        boolean urgent = remaining <= 60;
        if (urgent && !timerChip.getStyleClass().contains("assessment-timer-urgent")) {
            timerChip.getStyleClass().add("assessment-timer-urgent");
        } else if (!urgent) {
            timerChip.getStyleClass().remove("assessment-timer-urgent");
        }
    }

    private VBox buildUnavailable() {
        Label title = new Label("Aucun test en cours");
        title.getStyleClass().add("assessment-question-text");
        Label text = new Label("Le test n'est pas disponible. Retourne à la station pour le lancer.");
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

    private void addStylesheet(String path) {
        URL stylesheet = getClass().getResource(path);
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : " + path);
        }
        getStylesheets().add(stylesheet.toExternalForm());
    }

    private Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void fixSize(Region region, double size) {
        region.setMinSize(size, size);
        region.setPrefSize(size, size);
        region.setMaxSize(size, size);
    }
}
