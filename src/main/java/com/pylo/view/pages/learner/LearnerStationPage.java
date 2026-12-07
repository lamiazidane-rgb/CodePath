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

    private VBox coursesCard;
    private VBox exercisesCard;
    private VBox gateCard;

    public LearnerStationPage() {
        super(16);
        getStyleClass().add("page");
        URL stylesheet = getClass().getResource("/css/pages/learner-station.css");
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : /css/pages/learner-station.css");
        }
        getStylesheets().add(stylesheet.toExternalForm());

        station = stationService.getSelectedStation();

        coursesCard = buildCoursesSection();
        exercisesCard = station.exercises().isEmpty() ? null : buildExercisesSection();
        gateCard = buildGate();

        getChildren().addAll(LearnerPageChrome.backRow(), buildHeader());
        getChildren().add(coursesCard);
        if (exercisesCard != null) {
            getChildren().add(exercisesCard);
        }
        getChildren().add(gateCard);
    }

    private HBox buildHeader() {
        Label kicker = new Label("STATION " + station.number());
        kicker.getStyleClass().add("station-kicker");

        Label title = new Label(station.name());
        title.getStyleClass().add("station-title");

        Label difficulty = new Label("Difficulte : " + station.difficulty());
        difficulty.getStyleClass().add("station-meta-pill");
        Label status = new Label(statusLabel());
        status.getStyleClass().addAll("station-status", statusTone());
        HBox meta = new HBox(8, difficulty, status);
        meta.setAlignment(Pos.CENTER_LEFT);

        Text description = new Text(station.description());
        description.getStyleClass().add("station-description");
        description.setWrappingWidth(320);

        Label skillsLabel = new Label("Competences a acquerir");
        skillsLabel.getStyleClass().add("station-field-label");
        FlowPane skills = new FlowPane(8, 8);
        for (String skill : station.skills()) {
            Label chip = new Label(skill);
            chip.getStyleClass().add("station-skill-chip");
            skills.getChildren().add(chip);
        }
        VBox skillsBlock = new VBox(6, skillsLabel, skills);

        VBox info = new VBox(8, kicker, title, meta, description, skillsBlock);
        info.setMinWidth(260);
        info.setPrefWidth(360);
        info.setMaxWidth(420);

        VBox miniProgress = buildMiniProgressCard();
        VBox period = buildPeriodCard();

        HBox row = new HBox(16, info, miniProgress, period);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().addAll("card", "station-header", "station-header-row");
        HBox.setHgrow(info, Priority.ALWAYS);
        HBox.setHgrow(miniProgress, Priority.SOMETIMES);
        return row;
    }

    private VBox buildPeriodCard() {
        FontIcon calendar = new FontIcon("fth-calendar");
        calendar.getStyleClass().add("station-period-icon");
        Label kicker = new Label("PERIODE DE FORMATION");
        kicker.getStyleClass().add("station-period-kicker");
        HBox head = new HBox(8, calendar, kicker);
        head.setAlignment(Pos.CENTER_LEFT);

        VBox rows = new VBox(7,
                periodRow("Debut", station.startDate().format(DATE_FORMAT)),
                periodRow("Fin", station.endDate().format(DATE_FORMAT)));

        Label remaining = new Label(remainingText());
        remaining.getStyleClass().addAll("station-days", remainingTone());

        VBox card = new VBox(10, head, rows, remaining);
        if (station.periodEnded()) {
            Text note = new Text("La periode est terminee. Tous les cours de cette station restent consultables.");
            note.getStyleClass().add("station-period-note");
            note.setWrappingWidth(200);
            card.getChildren().add(note);
        }
        card.getStyleClass().add("station-period-card");
        card.setMinWidth(210);
        card.setPrefWidth(240);
        card.setMaxWidth(260);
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

    private VBox buildMiniProgressCard() {
        Label title = new Label("Progression du niveau");
        title.getStyleClass().add("station-mini-title");
        Label subtitle = new Label("Clique sur une etape pour y aller.");
        subtitle.getStyleClass().add("station-mini-subtitle");
        VBox heading = new VBox(2, title, subtitle);

        boolean coursesDone = station.coursesDone() >= station.coursesTotal();
        boolean exercisesDone = station.exercisesDoneCount() >= station.exercisesTotalCount();
        boolean testDone = station.gate() == LearnerStation.GateStatus.PASSED || station.status() == LearnerStation.Status.VALIDATED;
        boolean testWaiting = station.gate() == LearnerStation.GateStatus.WAITING;
        boolean testLocked = station.gate() == LearnerStation.GateStatus.CLOSED;

        String coursesState = coursesDone ? "Termine" : (station.coursesDone() > 0 ? "En cours" : "A faire");
        String exercisesState = exercisesDone ? "Termine" : (station.exercisesDoneCount() > 0 ? "En cours" : "A faire");
        String testState = testDone ? "Valide" : (testWaiting ? "En attente" : (testLocked ? "Verrouille" : "A passer"));

        VBox coursesNode = miniNode("fth-book-open", "Cours",
                station.coursesDone() + "/" + station.coursesTotal() + " cours",
                coursesState, coursesDone, !coursesDone && station.coursesDone() > 0,
                () -> scrollTo(coursesCard));

        VBox exercisesNode = miniNode("fth-code", "Exercices",
                station.exercisesDoneCount() + "/" + station.exercisesTotalCount() + " exercices",
                exercisesState, exercisesDone, !exercisesDone && station.exercisesDoneCount() > 0,
                () -> {
                    if (exercisesCard != null) {
                        scrollTo(exercisesCard);
                    } else {
                        scrollTo(coursesCard);
                    }
                });

        VBox testNode = miniNode(testLocked ? "fth-lock" : "fth-flag", "Test / Portillon",
                "Seuil " + stationService.validationThreshold(station) + "/" + stationService.validationMaxScore(station),
                testState, testDone, !testDone && !testLocked,
                () -> {
                    if (station.gate() == LearnerStation.GateStatus.OPEN && !station.periodEnded()) {
                        Route target = switch (assessmentService.openFor(station)) {
                            case TEST -> Route.ASSESSMENT_TEST;
                            case RESULT -> Route.ASSESSMENT_RESULT;
                            case UNAVAILABLE -> Route.MY_PROGRESSION;
                        };
                        navigation.navigateTo(target);
                    } else {
                        scrollTo(gateCard);
                    }
                });

        Region c1 = miniConnector(coursesDone);
        Region c2 = miniConnector(exercisesDone);

        HBox track = new HBox(6, coursesNode, c1, exercisesNode, c2, testNode);
        track.setAlignment(Pos.TOP_CENTER);
        track.getStyleClass().add("station-mini-track");
        HBox.setHgrow(c1, Priority.ALWAYS);
        HBox.setHgrow(c2, Priority.ALWAYS);

        Label remaining = new Label(stationService.remainingSummary(station));
        remaining.getStyleClass().add("station-mini-remaining");
        remaining.setWrapText(true);
        remaining.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(10, heading, track, remaining);
        card.getStyleClass().add("station-progress-mini");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox miniNode(String iconLiteral, String label, String count, String state,
                          boolean done, boolean current, Runnable action) {
        FontIcon icon = new FontIcon(iconLiteral);
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("station-mini-node-icon");
        iconBox.getStyleClass().add(done ? "mini-node-done" : (current ? "mini-node-current" : "mini-node-locked"));

        Label name = new Label(label);
        name.getStyleClass().add("station-mini-node-label");
        Label counter = new Label(count);
        counter.getStyleClass().add("station-mini-node-count");
        Label badge = new Label(state);
        badge.getStyleClass().addAll("station-mini-node-state",
                done ? "mini-state-done" : (current ? "mini-state-current" : "mini-state-locked"));

        VBox box = new VBox(4, iconBox, name, counter, badge);
        box.setAlignment(Pos.TOP_CENTER);
        box.getStyleClass().add("station-mini-node");
        box.setMinWidth(88);
        box.setPrefWidth(110);
        box.setMaxWidth(140);
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setOnMouseClicked(e -> action.run());
        return box;
    }

    private Region miniConnector(boolean done) {
        Region line = new Region();
        line.getStyleClass().addAll("station-mini-connector", done ? "mini-connector-done" : "mini-connector-todo");
        line.setMinWidth(16);
        line.setMaxWidth(80);
        line.setTranslateY(20);
        return line;
    }

    private void scrollTo(VBox target) {
        if (target == null || getParent() == null) {
            return;
        }
        // ensure visible in scrollpane by requesting focus/layout scroll
        target.requestFocus();
        javafx.application.Platform.runLater(() -> {
            javafx.scene.Node node = target;
            javafx.scene.Parent parent = node.getParent();
            while (parent != null && !(parent instanceof javafx.scene.control.ScrollPane)) {
                node = parent;
                parent = parent.getParent();
            }
            if (parent instanceof javafx.scene.control.ScrollPane sp && sp.getContent() instanceof javafx.scene.layout.Region content) {
                double contentH = content.getBoundsInLocal().getHeight();
                double viewportH = sp.getViewportBounds().getHeight();
                if (contentH <= viewportH) return;
                double y = target.getBoundsInParent().getMinY();
                // approximate: find bounds in content
                javafx.geometry.Bounds b = content.sceneToLocal(target.localToScene(target.getBoundsInLocal()));
                double targetY = b.getMinY();
                double v = Math.max(0, Math.min(1, targetY / (contentH - viewportH)));
                sp.setVvalue(v);
            }
        });
    }

    private VBox buildCoursesSection() {
        Label title = new Label("Cours de la station");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label(station.coursesDone() + " cours sur " + station.coursesTotal()
                + " termines - " + station.courses().size() + " cours au total");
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
        Label meta = new Label(course.exercisesDone() + "/" + course.exercisesTotal() + " exercices reussis");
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
        Label subtitle = new Label("Des defis qui mobilisent toute la station.");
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
        Label meta = new Label(exercise.difficulty() + " - " + exercise.points() + " points");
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
        Label title = new Label(finalFailure ? "Test epuise" : gateTitle(gate));
        title.getStyleClass().add("station-gate-title");
        Text description = new Text(finalFailure
                ? "Tes tentatives sont utilisees. La station suivante reste verrouillee : ouvre ton resultat pour consulter la regle de ton enseignant."
                : gateDescription(gate));
        description.getStyleClass().add("station-gate-text");
        description.setWrappingWidth(420);
        VBox copy = new VBox(3, kicker, title, description);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Button action = new Button(finalFailure ? "Voir mon resultat" : gateActionLabel(gate));
        action.getStyleClass().add("station-primary-button");
        action.setOnAction(e -> {
            Route target = switch (assessmentService.openFor(station)) {
                case TEST -> Route.ASSESSMENT_TEST;
                case RESULT -> Route.ASSESSMENT_RESULT;
                case UNAVAILABLE -> Route.MY_PROGRESSION;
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
            Label note = new Label("La periode est terminee : le test de cette station n'est plus accessible.");
            note.getStyleClass().add("station-gate-note");
            note.setWrapText(true);
            card.getChildren().add(note);
        }
        return card;
    }

    private String statusLabel() {
        return switch (station.status()) {
            case VALIDATED -> "Station validee";
            case CURRENT -> "Station en cours";
            case LOCKED -> "Station verrouillee";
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
            return "Periode terminee";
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
            case CLOSED -> "Portillon ferme";
            case OPEN -> "Portillon ouvert";
            case WAITING -> "En attente de correction";
            case PASSED -> "Portillon franchi";
        };
    }

    private String gateDescription(LearnerStation.GateStatus gate) {
        return switch (gate) {
            case CLOSED -> "Termine les cours de la station pour deverrouiller le passage du test.";
            case OPEN -> "Tous les feux sont verts : tu peux passer le test de la station.";
            case WAITING -> "Ton test a ete envoye. Le portillon s'ouvrira des que la correction sera terminee.";
            case PASSED -> "Station validee. Le portillon est franchi, tu peux revoir le test si tu le souhaites.";
        };
    }

    private String gateActionLabel(LearnerStation.GateStatus gate) {
        return switch (gate) {
            case CLOSED -> "Test verrouille";
            case OPEN -> "Passer le test";
            case WAITING -> "Voir mes resultats";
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
