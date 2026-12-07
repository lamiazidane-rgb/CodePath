package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.DashboardState;
import com.pylo.service.ExerciseSubmission;
import com.pylo.service.LearnerAssessmentService;
import com.pylo.service.LearnerAssessmentService.AttemptResult;
import com.pylo.service.LearnerResultsState;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
import com.pylo.service.LevelProgress;
import com.pylo.service.LevelStatus;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class LearnerResultsPage extends VBox {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy 'à' HH:mm", Locale.FRENCH);

    private final LearnerAssessmentService assessmentService = LearnerAssessmentService.getInstance();
    private final LearnerResultsState resultsState = LearnerResultsState.getInstance();
    private final DashboardState dashboardState = DashboardState.getInstance();
    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();

    private final VBox contentHost = new VBox(12);
    private final Button testsTab = new Button("Résultats des tests");
    private final Button exercisesTab = new Button("Exercices corrigés");
    private boolean showingTests = true;

    public LearnerResultsPage() {
        super(16);
        getStyleClass().add("page");
        setMinWidth(0);
        loadStylesheet("/css/pages/learner-station.css");
        loadStylesheet("/css/pages/learner-found-objects.css");
        loadStylesheet("/css/pages/learner-results.css");

        getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(buildHeader(), buildSummaryRow(), buildTabs(), contentHost);
        refresh();
    }

    private void loadStylesheet(String path) {
        URL stylesheet = getClass().getResource(path);
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : " + path);
        }
        getStylesheets().add(stylesheet.toExternalForm());
    }

    private VBox buildHeader() {
        Label kicker = new Label("HISTORIQUE ET SUIVI");
        kicker.getStyleClass().add("results-kicker");

        Label title = new Label("Mes résultats");
        title.getStyleClass().add("results-title");

        Text subtitle = new Text("Retrouve l'historique de tes tests et de tes exercices corrigés, avec les détails utiles pour progresser.");
        subtitle.getStyleClass().add("results-subtitle");
        subtitle.setWrappingWidth(640);

        VBox header = new VBox(5, kicker, title, subtitle);
        header.getStyleClass().add("results-header");
        return header;
    }

    private HBox buildSummaryRow() {
        List<AttemptResult> tests = assessmentService.getHistory();
        long gradedTests = tests.stream().filter(r -> r.status() != LearnerAssessmentService.ResultStatus.WAITING).count();
        double average = tests.stream()
                .filter(r -> r.status() != LearnerAssessmentService.ResultStatus.WAITING)
                .mapToDouble(r -> (r.score() * 20.0) / Math.max(1, r.totalPoints()))
                .average().orElse(0);
        long validatedLevels = dashboardState.getLevels().stream().filter(l -> l.status() == LevelStatus.VALIDATED).count();
        long correctedExercises = resultsState.correctedExerciseCount();
        int globalRate = globalSuccessRate(tests);

        HBox row = new HBox(14,
                summaryCard("Moyenne générale", gradedTests == 0 ? "—" : String.format(Locale.FRENCH, "%.1f/20", average),
                        "Sur les tests corrigés", "fth-bar-chart-2", "results-summary-violet"),
                summaryCard("Niveaux validés", String.valueOf(validatedLevels),
                        "Sur " + dashboardState.getLevels().size() + " niveaux", "fth-award", "results-summary-green"),
                summaryCard("Exercices corrigés", String.valueOf(correctedExercises),
                        "Corrections automatiques ou enseignant", "fth-code", "results-summary-blue"),
                summaryCard("Taux de réussite", globalRate + "%",
                        "Tests validés et exercices réussis", "fth-target", "results-summary-gold"));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox summaryCard(String label, String value, String detail, String iconCode, String tone) {
        FontIcon icon = new FontIcon(iconCode);
        icon.getStyleClass().add("results-summary-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().addAll("results-summary-icon-box", tone + "-box");
        iconBox.setMinSize(36, 36);
        iconBox.setPrefSize(36, 36);
        iconBox.setMaxSize(36, 36);

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("results-summary-value");
        Label nameLabel = new Label(label);
        nameLabel.getStyleClass().add("results-summary-label");
        Label detailLabel = new Label(detail);
        detailLabel.getStyleClass().add("results-summary-detail");
        detailLabel.setWrapText(true);

        VBox card = new VBox(6, iconBox, valueLabel, nameLabel, detailLabel);
        card.getStyleClass().addAll("card", "results-summary-card", tone);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private HBox buildTabs() {
        testsTab.getStyleClass().add("results-tab");
        exercisesTab.getStyleClass().add("results-tab");
        testsTab.setOnAction(e -> { showingTests = true; refresh(); });
        exercisesTab.setOnAction(e -> { showingTests = false; refresh(); });
        HBox tabs = new HBox(10, testsTab, exercisesTab);
        tabs.setAlignment(Pos.CENTER_LEFT);
        return tabs;
    }

    private void refresh() {
        setActive(testsTab, showingTests);
        setActive(exercisesTab, !showingTests);
        contentHost.getChildren().setAll(showingTests ? buildTestsSection() : buildExercisesSection());
    }

    private void setActive(Button button, boolean active) {
        button.getStyleClass().remove("results-tab-active");
        if (active) {
            button.getStyleClass().add("results-tab-active");
        }
    }

    private VBox buildTestsSection() {
        VBox box = new VBox(12);
        box.getChildren().add(sectionHeader("Historique des tests (Portillons)",
                "Chaque tentative affiche la note, le seuil et le statut."));

        List<AttemptResult> history = assessmentService.getHistory();
        if (history.isEmpty()) {
            box.getChildren().add(emptyState("Aucun test passé pour le moment.", "fth-file-text"));
        } else {
            history.forEach(result -> box.getChildren().add(buildTestCard(result)));
        }
        return box;
    }

    private VBox buildExercisesSection() {
        VBox box = new VBox(12);
        box.getChildren().add(sectionHeader("Exercices corrigés",
                "Retrouve les exercices soumis, leur type de correction et les retours."));

        List<ExerciseSubmission> submissions = resultsState.getExerciseSubmissions();
        if (submissions.isEmpty()) {
            box.getChildren().add(emptyState("Aucun exercice corrigé pour le moment.", "fth-code"));
        } else {
            submissions.forEach(submission -> box.getChildren().add(buildExerciseCard(submission)));
        }
        return box;
    }

    private HBox sectionHeader(String title, String detail) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("section-title");
        Label detailLabel = new Label(detail);
        detailLabel.getStyleClass().add("results-section-detail");
        return new HBox(12, titleLabel, detailLabel);
    }

    private VBox buildTestCard(AttemptResult result) {
        Label station = new Label("Station " + result.stationNumber() + " · " + result.stationName());
        station.getStyleClass().add("objects-station-chip");

        Label attempt = new Label("Tentative " + result.attemptNumber() + "/" + result.attemptsAllowed());
        attempt.getStyleClass().add("results-meta-chip");

        Label status = new Label(testStatusLabel(result));
        status.getStyleClass().addAll("objects-status-chip", testStatusClass(result));

        Label date = new Label(result.submittedAt() == null ? "" : DATE_TIME.format(result.submittedAt()));
        date.getStyleClass().add("objects-date");

        HBox meta = new HBox(8, station, attempt, status, spacer(), date);
        meta.setAlignment(Pos.CENTER_LEFT);

        Label name = new Label(result.testTitle());
        name.getStyleClass().add("objects-prompt");
        name.setWrapText(true);

        Label score = new Label("Note : " + result.score() + " / " + result.totalPoints() + " — Seuil : " + result.threshold() + "/" + result.totalPoints());
        score.getStyleClass().add("results-line");
        Label time = new Label("Temps passé : " + formatDuration(result.timeUsedSeconds()));
        time.getStyleClass().add("results-line-muted");

        Button detail = new Button("Voir le détail");
        detail.getStyleClass().add("station-secondary-button");
        detail.setOnAction(e -> {
            assessmentService.showResult(result);
            navigation.navigateTo(Route.ASSESSMENT_RESULT);
        });

        HBox footer = new HBox(10, new VBox(2, score, time), spacer(), detail);
        footer.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, meta, name, footer);
        card.getStyleClass().addAll("card", "objects-card");
        return card;
    }

    private VBox buildExerciseCard(ExerciseSubmission submission) {
        Label station = new Label("Station " + submission.stationNumber() + " · " + submission.stationName());
        station.getStyleClass().add("objects-station-chip");
        Label type = new Label(submission.correctionType().getLabel());
        type.getStyleClass().addAll("objects-type-chip", "objects-type-exercise");
        Label status = new Label(submission.status().getLabel());
        status.getStyleClass().addAll("objects-status-chip", exerciseStatusClass(submission.status()));
        Label date = new Label(submission.submittedAt() == null ? "" : DATE_TIME.format(submission.submittedAt()));
        date.getStyleClass().add("objects-date");

        HBox meta = new HBox(8, station, type, status, spacer(), date);
        meta.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(submission.exerciseTitle());
        title.getStyleClass().add("objects-prompt");
        title.setWrapText(true);

        Label course = new Label("Cours : " + submission.courseTitle());
        course.getStyleClass().add("results-line");
        Label comment = new Label("Commentaire : " + (submission.teacherComment() == null || submission.teacherComment().isBlank()
                ? "Aucun commentaire." : submission.teacherComment()));
        comment.getStyleClass().add("results-line-muted");
        comment.setWrapText(true);

        Button review = new Button("Revoir l'exercice");
        review.getStyleClass().add("station-secondary-button");
        review.setOnAction(e -> openExercise(submission));

        HBox footer = new HBox(10, new VBox(2, course, comment), spacer(), review);
        footer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(footer.getChildren().get(0), Priority.ALWAYS);

        VBox card = new VBox(10, meta, title, footer);
        card.getStyleClass().addAll("card", "objects-card");
        return card;
    }

    private VBox emptyState(String text, String iconCode) {
        FontIcon icon = new FontIcon(iconCode);
        icon.getStyleClass().add("objects-empty-icon");
        Label label = new Label(text);
        label.getStyleClass().add("objects-empty-text");
        label.setWrapText(true);
        VBox box = new VBox(8, icon, label);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().addAll("card", "objects-empty");
        return box;
    }

    private void openExercise(ExerciseSubmission submission) {
        LearnerStation station = stationService.getStations().stream()
                .filter(s -> s.number().equals(submission.stationNumber()))
                .findFirst().orElse(null);
        if (station == null) return;
        LearnerStation.Course course = station.courses().stream()
                .filter(c -> c.title().equals(submission.courseTitle()))
                .findFirst().orElse(station.courses().isEmpty() ? null : station.courses().get(0));
        if (course == null) return;
        stationService.openStation(station);
        stationService.openCourse(course);
        navigation.navigateTo(Route.COURSE_DETAIL);
    }

    private String testStatusLabel(AttemptResult result) {
        return switch (result.status()) {
            case VALIDATED -> "Validé";
            case FAILED -> "Non validé";
            case WAITING -> "En attente de correction";
        };
    }

    private String testStatusClass(AttemptResult result) {
        return switch (result.status()) {
            case VALIDATED -> "objects-status-recovered";
            case FAILED -> "objects-status-pending";
            case WAITING -> "results-status-waiting";
        };
    }

    private String exerciseStatusClass(ExerciseSubmission.Status status) {
        return switch (status) {
            case SUCCESS -> "objects-status-recovered";
            case TO_REVIEW -> "objects-status-pending";
            case PENDING -> "results-status-waiting";
        };
    }

    private int globalSuccessRate(List<AttemptResult> tests) {
        long testTotal = tests.stream().filter(r -> r.status() != LearnerAssessmentService.ResultStatus.WAITING).count();
        long testSuccess = tests.stream().filter(r -> r.status() == LearnerAssessmentService.ResultStatus.VALIDATED).count();
        long exTotal = resultsState.correctedExerciseCount();
        long exSuccess = resultsState.getExerciseSubmissions().stream().filter(s -> s.status() == ExerciseSubmission.Status.SUCCESS).count();
        long total = testTotal + exTotal;
        if (total == 0) return 0;
        return (int) Math.round((testSuccess + exSuccess) * 100.0 / total);
    }

    private String formatDuration(long totalSeconds) {
        long minutes = totalSeconds / 60;
        long seconds = Math.max(0, totalSeconds % 60);
        if (minutes <= 0) return seconds + " s";
        return minutes + " min " + String.format(Locale.FRENCH, "%02d", seconds) + " s";
    }

    private Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }
}

