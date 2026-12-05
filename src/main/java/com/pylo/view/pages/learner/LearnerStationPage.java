package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.LearnerAssessmentService;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class LearnerStationPage extends VBox {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH);

    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final LearnerAssessmentService assessmentService = LearnerAssessmentService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();
    private final LearnerStation station;

    public LearnerStationPage() {
        super(16);
        getStyleClass().add("page");
        URL stylesheet = getClass().getResource("/css/pages/learner-station.css");
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : /css/pages/learner-station.css");
        }
        getStylesheets().add(stylesheet.toExternalForm());

        station = stationService.getSelectedStation();

        getChildren().addAll(buildBreadcrumb(), buildHeader(), buildProgressCard(), buildCoursesSection());
        if (!station.exercises().isEmpty()) {
            getChildren().add(buildExercisesSection());
        }
        getChildren().add(buildGate());
    }

    private HBox buildBreadcrumb() {
        FontIcon backIcon = new FontIcon("fth-arrow-left");
        backIcon.getStyleClass().add("station-back-icon");
        Label back = new Label("Mes niveaux");
        back.getStyleClass().add("station-back-text");
        HBox backBox = new HBox(6, backIcon, back);
        backBox.getStyleClass().add("station-back-link");
        backBox.setAlignment(Pos.CENTER_LEFT);
        backBox.setCursor(Cursor.HAND);
        backBox.setOnMouseClicked(e -> navigation.navigateTo(Route.MY_LEVELS));

        Label sep = new Label("›");
        sep.getStyleClass().add("station-breadcrumb-sep");
        Label current = new Label(station.label());
        current.getStyleClass().add("station-breadcrumb-current");

        HBox row = new HBox(8, backBox, sep, current);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox buildHeader() {
        Label kicker = new Label("STATION " + station.number());
        kicker.getStyleClass().add("station-kicker");

        Label title = new Label(station.name());
        title.getStyleClass().add("station-title");

        Label difficulty = new Label("Difficulté · " + station.difficulty());
        difficulty.getStyleClass().add("station-meta-pill");
        Label status = new Label(statusLabel());
        status.getStyleClass().addAll("station-status", statusTone());
        HBox meta = new HBox(8, difficulty, status);
        meta.setAlignment(Pos.CENTER_LEFT);

        Text description = new Text(station.description());
        description.getStyleClass().add("station-description");
        description.setWrappingWidth(380);

        Label skillsLabel = new Label("Compétences à acquérir");
        skillsLabel.getStyleClass().add("station-field-label");
        FlowPane skills = new FlowPane(8, 8);
        for (String skill : station.skills()) {
            Label chip = new Label(skill);
            chip.getStyleClass().add("station-skill-chip");
            skills.getChildren().add(chip);
        }
        VBox skillsBlock = new VBox(6, skillsLabel, skills);

        VBox copy = new VBox(8, kicker, title, meta, description, skillsBlock);
        copy.setMinWidth(0);
        copy.setMaxWidth(560);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox card = new HBox(20, copy, buildPeriodCard());
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().addAll("card", "station-header");
        return card;
    }

    private VBox buildPeriodCard() {
        FontIcon calendar = new FontIcon("fth-calendar");
        calendar.getStyleClass().add("station-period-icon");
        Label kicker = new Label("PÉRIODE DE FORMATION");
        kicker.getStyleClass().add("station-period-kicker");
        HBox head = new HBox(8, calendar, kicker);
        head.setAlignment(Pos.CENTER_LEFT);

        VBox rows = new VBox(7,
                periodRow("Début", station.startDate().format(DATE_FORMAT)),
                periodRow("Fin", station.endDate().format(DATE_FORMAT)));

        Label remaining = new Label(remainingText());
        remaining.getStyleClass().addAll("station-days", remainingTone());

        VBox card = new VBox(10, head, rows, remaining);
        if (station.periodEnded()) {
            Text note = new Text("La période est terminée. Tous les cours de cette station restent consultables.");
            note.getStyleClass().add("station-period-note");
            note.setWrappingWidth(200);
            card.getChildren().add(note);
        }
        card.getStyleClass().add("station-period-card");
        card.setMinWidth(220);
        card.setPrefWidth(250);
        card.setMaxWidth(280);
        return card;
    }

    private HBox periodRow(String label, String value) {
        Label key = new Label(label);
        key.getStyleClass().add("station-period-label");
        Label text = new Label(value);
        text.getStyleClass().add("station-period-value");
        HBox row = new HBox(8, key, spacer(), text);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox buildProgressCard() {
        Label title = new Label("Progression du niveau");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Un mini parcours pour voir exactement ce qu'il reste à faire.");
        subtitle.getStyleClass().add("station-section-subtitle");
        VBox copy = new VBox(2, title, subtitle);

        HBox track = new HBox(8);
        track.setAlignment(Pos.CENTER_LEFT);
        track.getChildren().add(progressStep("fth-book-open", "Cours", station.coursesDone() + " / " + station.coursesTotal() + " lus", station.coursesDone() >= station.coursesTotal()));
        track.getChildren().add(progressConnector());
        track.getChildren().add(progressStep("fth-code", "Exercices", station.exercisesDoneCount() + " / " + station.exercisesTotalCount() + " validés", station.exercisesDoneCount() >= station.exercisesTotalCount()));
        track.getChildren().add(progressConnector());
        track.getChildren().add(progressStep("fth-unlock", "Test (Portillon)", stationService.testStatusLabel(station), station.gate() == LearnerStation.GateStatus.PASSED || station.status() == LearnerStation.Status.VALIDATED));

        Label remaining = new Label(stationService.remainingSummary(station));
        remaining.getStyleClass().add("station-remaining-summary");
        remaining.setWrapText(true);

        VBox card = new VBox(12, copy, track, remaining);
        card.getStyleClass().addAll("card", "station-section", "station-progress-card");
        return card;
    }

    private VBox progressStep(String iconLiteral, String label, String value, boolean done) {
        FontIcon icon = new FontIcon(iconLiteral);
        icon.getStyleClass().add("station-progress-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().addAll("station-progress-icon-box", done ? "progress-step-done" : "progress-step-todo");
        iconBox.setMinSize(34, 34);
        iconBox.setPrefSize(34, 34);
        iconBox.setMaxSize(34, 34);

        Label name = new Label(label);
        name.getStyleClass().add("station-progress-label");
        Label val = new Label(value);
        val.getStyleClass().add("station-progress-value");
        val.setWrapText(true);

        VBox box = new VBox(4, iconBox, name, val);
        box.setAlignment(Pos.TOP_LEFT);
        box.getStyleClass().add("station-progress-step");
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private Region progressConnector() {
        Region line = new Region();
        line.getStyleClass().add("station-progress-connector");
        line.setMinHeight(4);
        line.setPrefHeight(4);
        line.setMaxHeight(4);
        line.setMinWidth(24);
        line.setMaxWidth(80);
        HBox.setHgrow(line, Priority.SOMETIMES);
        return line;
    }

    private VBox buildCoursesSection() {
        Label title = new Label("Cours de la station");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label(station.coursesDone() + " cours sur " + station.coursesTotal()
                + " terminés · " + station.courses().size() + " cours au total");
        subtitle.getStyleClass().add("station-section-subtitle");
        VBox copy = new VBox(2, title, subtitle);

        VBox list = new VBox();
        list.getStyleClass().add("station-course-list");
        for (int i = 0; i < station.courses().size(); i++) {
            list.getChildren().add(buildCourseRow(station.courses().get(i), i + 1));
        }

        VBox card = new VBox(12, copy, list);
        card.getStyleClass().addAll("card", "station-section");
        return card;
    }

    private HBox buildCourseRow(LearnerStation.Course course, int index) {
        Label number = new Label(String.format("%02d", index));
        number.getStyleClass().add("station-course-index");

        Label title = new Label(course.title());
        title.getStyleClass().add("station-course-title");
        Label meta = new Label(course.exercisesDone() + "/" + course.exercisesTotal() + " exercices réussis");
        meta.getStyleClass().add("station-course-meta");
        VBox copy = new VBox(2, title, meta);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Label status = new Label(course.status().getLabel());
        status.getStyleClass().addAll("station-course-status", courseStatusTone(course.status()));

        FontIcon arrow = new FontIcon("fth-chevron-right");
        arrow.getStyleClass().add("station-course-arrow");

        HBox row = new HBox(12, number, copy, status, arrow);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("station-course-row");

        if (station.status() == LearnerStation.Status.LOCKED) {
            row.getStyleClass().add("station-course-row-locked");
        } else {
            row.setCursor(Cursor.HAND);
            row.setOnMouseClicked(e -> {
                stationService.openStation(station);
                stationService.openCourse(course);
                navigation.navigateTo(Route.COURSE_DETAIL);
            });
        }
        return row;
    }

    private VBox buildExercisesSection() {
        Label title = new Label("Exercices transversaux");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Des défis qui mobilisent toute la station.");
        subtitle.getStyleClass().add("station-section-subtitle");
        VBox copy = new VBox(2, title, subtitle);

        VBox list = new VBox();
        list.getStyleClass().add("station-exercise-list");
        for (LearnerStation.Exercise exercise : station.exercises()) {
            list.getChildren().add(buildExerciseRow(exercise));
        }

        VBox card = new VBox(12, copy, list);
        card.getStyleClass().addAll("card", "station-section");
        return card;
    }

    private HBox buildExerciseRow(LearnerStation.Exercise exercise) {
        FontIcon icon = new FontIcon("fth-code");
        icon.getStyleClass().add("station-exercise-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("station-exercise-icon-box");
        fixSize(iconBox, 36);

        Label title = new Label(exercise.title());
        title.getStyleClass().add("station-exercise-title");
        Label meta = new Label(exercise.difficulty() + " · " + exercise.points() + " points");
        meta.getStyleClass().add("station-exercise-meta");
        VBox copy = new VBox(2, title, meta);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Button action = new Button(station.status() == LearnerStation.Status.VALIDATED
                ? "Revoir l'exercice" : "Faire l'exercice");
        action.getStyleClass().add("station-secondary-button");
        action.setOnAction(e -> navigation.navigateTo(Route.MY_EXERCISES));
        action.setDisable(station.status() == LearnerStation.Status.LOCKED);

        HBox row = new HBox(12, iconBox, copy, action);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("station-exercise-row");
        return row;
    }

    private VBox buildGate() {
        LearnerStation.GateStatus gate = station.gate();
        boolean finalFailure = assessmentService.hasExhaustedAttempts(station);

        FontIcon icon = new FontIcon(finalFailure ? "fth-alert-circle" : gateIcon(gate));
        icon.getStyleClass().add("station-gate-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("station-gate-icon-box");
        fixSize(iconBox, 48);

        Label kicker = new Label("LE PORTILLON");
        kicker.getStyleClass().add("station-gate-kicker");
        Label title = new Label(finalFailure ? "Test épuisé" : gateTitle(gate));
        title.getStyleClass().add("station-gate-title");
        Text description = new Text(finalFailure
                ? "Tes tentatives sont utilisées. La station suivante reste verrouillée : ouvre ton résultat pour consulter la règle de ton enseignant."
                : gateDescription(gate));
        description.getStyleClass().add("station-gate-text");
        description.setWrappingWidth(420);
        VBox copy = new VBox(3, kicker, title, description);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Button action = new Button(finalFailure ? "Voir mon résultat" : gateActionLabel(gate));
        action.getStyleClass().add("station-primary-button");
        action.setOnAction(e -> {
            Route target = switch (assessmentService.openFor(station)) {
                case TEST -> Route.ASSESSMENT_TEST;
                case RESULT -> Route.ASSESSMENT_RESULT;
                case UNAVAILABLE -> Route.MY_EVALUATIONS;
            };
            navigation.navigateTo(target);
        });
        action.setDisable(gate == LearnerStation.GateStatus.CLOSED
                || (station.periodEnded() && gate != LearnerStation.GateStatus.PASSED));

        HBox body = new HBox(14, iconBox, copy, action);
        body.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, body);
        card.getStyleClass().addAll("card", "station-gate",
                finalFailure ? "station-gate-failed" : "station-gate-" + gate.name().toLowerCase());

        if (station.periodEnded() && gate != LearnerStation.GateStatus.PASSED) {
            Label note = new Label("La période est terminée : le test de cette station n'est plus accessible.");
            note.getStyleClass().add("station-gate-note");
            note.setWrapText(true);
            card.getChildren().add(note);
        }
        return card;
    }

    private String statusLabel() {
        return switch (station.status()) {
            case VALIDATED -> "Station validée";
            case CURRENT -> "Station en cours";
            case LOCKED -> "Station verrouillée";
        };
    }

    private String statusTone() {
        return switch (station.status()) {
            case VALIDATED -> "station-status-validated";
            case CURRENT -> "station-status-current";
            case LOCKED -> "station-status-locked";
        };
    }

    private String remainingText() {
        if (station.periodUpcoming()) {
            return "Commence dans " + station.daysUntilStart() + " jours";
        }
        if (station.periodEnded()) {
            return "Période terminée";
        }
        return station.daysRemaining() + " jours restants";
    }

    private String remainingTone() {
        if (station.periodUpcoming()) {
            return "station-days-upcoming";
        }
        if (station.periodEnded()) {
            return "station-days-ended";
        }
        return "station-days-current";
    }

    private String courseStatusTone(LearnerStation.CourseStatus status) {
        return switch (status) {
            case DONE -> "course-status-done";
            case IN_PROGRESS -> "course-status-progress";
            case TODO -> "course-status-todo";
        };
    }

    private String gateIcon(LearnerStation.GateStatus gate) {
        return switch (gate) {
            case CLOSED -> "fth-lock";
            case OPEN -> "fth-unlock";
            case WAITING -> "fth-clock";
            case PASSED -> "fth-check-circle";
        };
    }

    private String gateTitle(LearnerStation.GateStatus gate) {
        return switch (gate) {
            case CLOSED -> "Portillon fermé";
            case OPEN -> "Portillon ouvert";
            case WAITING -> "En attente de correction";
            case PASSED -> "Portillon franchi";
        };
    }

    private String gateDescription(LearnerStation.GateStatus gate) {
        return switch (gate) {
            case CLOSED -> "Termine les cours de la station pour déverrouiller le passage du test.";
            case OPEN -> "Tous les feux sont verts : tu peux passer le test de la station.";
            case WAITING -> "Ton test a été envoyé. Le portillon s'ouvrira dès que la correction sera terminée.";
            case PASSED -> "Station validée. Le portillon est franchi, tu peux revoir le test si tu le souhaites.";
        };
    }

    private String gateActionLabel(LearnerStation.GateStatus gate) {
        return switch (gate) {
            case CLOSED -> "Test verrouillé";
            case OPEN -> "Passer le test";
            case WAITING -> "Voir mes évaluations";
            case PASSED -> "Revoir le test";
        };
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

