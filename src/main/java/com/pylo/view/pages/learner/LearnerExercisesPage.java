package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.LearnerExercise;
import com.pylo.service.LearnerExerciseService;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LearnerExercisesPage extends VBox {

    private final LearnerExerciseService exerciseService = LearnerExerciseService.getInstance();
    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();
    private final List<LearnerExercise> exercises;
    private final List<LearnerStation> stations;

    private final Map<StatusFilter, Button> statusPills = new EnumMap<>(StatusFilter.class);
    private final Map<String, Button> stationPills = new LinkedHashMap<>();
    private final VBox listHost = new VBox(16);
    private final TextField searchField = new TextField();
    private final Label summary = new Label();

    private StatusFilter statusFilter = StatusFilter.ALL;
    private String stationFilter = "ALL";
    private String keyword = "";

    public LearnerExercisesPage() {
        super(16);
        getStyleClass().add("page");
        setMinWidth(0);
        loadStylesheet("/css/pages/learner-station.css");
        loadStylesheet("/css/pages/learner-exercises.css");

        exercises = exerciseService.getExercises();
        stations = stationService.getStations();

        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            keyword = newValue == null ? "" : newValue.trim().toLowerCase(Locale.FRENCH);
            refresh();
        });

        getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(buildHeader(), buildFiltersCard(), buildListHeader(), listHost);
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
        Label kicker = new Label("PRATIQUE ET ENTRAÎNEMENT");
        kicker.getStyleClass().add("exercises-kicker");

        Label title = new Label("Mes exercices");
        title.getStyleClass().add("exercises-title");

        Text subtitle = new Text("Retrouve tous les exercices de ton parcours, filtre par niveau ou par statut, puis ouvre directement celui que tu veux travailler.");
        subtitle.getStyleClass().add("exercises-subtitle");
        subtitle.setWrappingWidth(640);

        VBox copy = new VBox(5, kicker, title, subtitle);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        summary.getStyleClass().add("exercises-summary-pill");

        HBox row = new HBox(18, copy, summary);
        row.setAlignment(Pos.CENTER_LEFT);

        VBox header = new VBox(row);
        header.getStyleClass().add("exercises-header");
        return header;
    }

    private VBox buildFiltersCard() {
        Label statusLabel = new Label("Statut");
        statusLabel.getStyleClass().add("exercises-filter-label");

        FlowPane statusRow = new FlowPane(8, 8);
        for (StatusFilter filter : StatusFilter.values()) {
            Button pill = filterPill(filter.getLabel());
            pill.setOnAction(e -> {
                statusFilter = filter;
                refresh();
            });
            statusPills.put(filter, pill);
            statusRow.getChildren().add(pill);
        }

        Label stationLabel = new Label("Niveau / station");
        stationLabel.getStyleClass().add("exercises-filter-label");

        FlowPane stationRow = new FlowPane(8, 8);
        Button allStations = filterPill("Toutes les stations");
        allStations.setOnAction(e -> {
            stationFilter = "ALL";
            refresh();
        });
        stationPills.put("ALL", allStations);
        stationRow.getChildren().add(allStations);

        for (LearnerStation station : stations) {
            Button pill = filterPill("Station " + station.number() + " · " + station.name());
            pill.setOnAction(e -> {
                stationFilter = station.number();
                refresh();
            });
            stationPills.put(station.number(), pill);
            stationRow.getChildren().add(pill);
        }

        Label searchLabel = new Label("Recherche");
        searchLabel.getStyleClass().add("exercises-filter-label");
        VBox searchBlock = new VBox(6, searchLabel, buildSearchBox());

        VBox statusBlock = new VBox(6, statusLabel, statusRow);
        VBox stationBlock = new VBox(6, stationLabel, stationRow);

        VBox card = new VBox(12, statusBlock, stationBlock, searchBlock);
        card.getStyleClass().addAll("card", "exercises-filter-card");
        return card;
    }

    private HBox buildSearchBox() {
        FontIcon icon = new FontIcon("fth-search");
        icon.getStyleClass().add("exercises-search-icon");

        searchField.setPromptText("Rechercher un exercice, un cours, un mot-clé…");
        searchField.getStyleClass().add("exercises-search-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        HBox box = new HBox(9, icon, searchField);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("exercises-search");
        searchField.focusedProperty().addListener((obs, wasFocused, focused) ->
                toggleClass(box, "focused", focused));
        return box;
    }

    private Button filterPill(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("exercises-filter-pill");
        return button;
    }

    private HBox buildListHeader() {
        Label title = new Label("Tous mes exercices");
        title.getStyleClass().add("section-title");

        Label hint = new Label("Clique sur une carte pour ouvrir le cours directement sur l'exercice choisi.");
        hint.getStyleClass().add("exercises-list-hint");

        HBox row = new HBox(12, title, hint);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void refresh() {
        List<LearnerExercise> visible = exercises.stream()
                .filter(this::matchesStatus)
                .filter(this::matchesStation)
                .filter(this::matchesKeyword)
                .toList();

        long accessible = exercises.stream().filter(exercise -> !exercise.locked()).count();
        long toRecover = exercises.stream()
                .filter(exercise -> exercise.status() == LearnerExercise.Status.TO_REVIEW)
                .count();
        summary.setText(accessible + " accessibles · " + toRecover + " à récupérer");

        listHost.getChildren().clear();
        if (visible.isEmpty()) {
            listHost.getChildren().add(buildEmptyState());
        } else {
            Map<String, List<LearnerExercise>> groups = new LinkedHashMap<>();
            for (LearnerExercise exercise : visible) {
                groups.computeIfAbsent(exercise.stationNumber(), number -> new java.util.ArrayList<>())
                        .add(exercise);
            }
            groups.forEach((number, group) -> listHost.getChildren().add(buildStationSection(number, group)));
        }
        refreshFilterStyles();
    }

    private boolean matchesStatus(LearnerExercise exercise) {
        return statusFilter.status == null || exercise.status() == statusFilter.status;
    }

    private boolean matchesStation(LearnerExercise exercise) {
        return "ALL".equals(stationFilter) || stationFilter.equals(exercise.stationNumber());
    }

    private boolean matchesKeyword(LearnerExercise exercise) {
        if (keyword.isEmpty()) {
            return true;
        }
        String haystack = (exercise.title() + " " + exercise.prompt() + " "
                + exercise.courseTitle() + " " + exercise.stationName() + " "
                + exercise.type().getLabel() + " " + exercise.stationNumber())
                .toLowerCase(Locale.FRENCH);
        return haystack.contains(keyword);
    }

    private void refreshFilterStyles() {
        statusPills.forEach((filter, button) -> setActive(button, filter == statusFilter));
        stationPills.forEach((number, button) -> setActive(button, number.equals(stationFilter)));
    }

    private void setActive(Region node, boolean active) {
        node.getStyleClass().remove("exercises-filter-pill-active");
        if (active) {
            node.getStyleClass().add("exercises-filter-pill-active");
        }
    }

    private VBox buildStationSection(String stationNumber, List<LearnerExercise> group) {
        LearnerExercise first = group.get(0);
        boolean locked = first.locked();

        FontIcon icon = new FontIcon(first.stationIcon());
        icon.getStyleClass().add("exercises-station-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("exercises-station-icon-box");
        fixSize(iconBox, 34);

        Label name = new Label("Station " + stationNumber + " · " + first.stationName());
        name.getStyleClass().add("exercises-station-name");
        Label count = new Label(group.size() + " exercice" + (group.size() > 1 ? "s" : ""));
        count.getStyleClass().add("exercises-station-count");
        VBox copy = new VBox(2, name, count);

        HBox header = new HBox(10, iconBox, copy);
        header.setAlignment(Pos.CENTER_LEFT);

        if (locked) {
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            FontIcon lockIcon = new FontIcon("fth-lock");
            lockIcon.getStyleClass().add("exercises-lock-icon");
            Label lockLabel = new Label("Niveau verrouillé");
            lockLabel.getStyleClass().add("exercises-lock-text");
            HBox lock = new HBox(6, lockIcon, lockLabel);
            lock.setAlignment(Pos.CENTER_LEFT);
            header.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(spacer, lock);
        }

        FlowPane grid = new FlowPane(14, 14);
        for (LearnerExercise exercise : group) {
            grid.getChildren().add(buildExerciseCard(exercise));
        }

        VBox section = new VBox(12, header, grid);
        section.getStyleClass().addAll("card", "exercises-station-card");
        if (locked) {
            section.getStyleClass().add("exercises-station-card-locked");
        }
        return section;
    }

    private VBox buildExerciseCard(LearnerExercise exercise) {
        Label type = new Label(exercise.type().getLabel());
        type.getStyleClass().addAll("exercises-type-chip", typeTone(exercise.type()));
        type.setGraphic(new FontIcon(exercise.type().getIcon()));
        type.setContentDisplay(ContentDisplay.LEFT);
        type.setGraphicTextGap(5);

        Label status = new Label(exercise.status().getLabel());
        status.getStyleClass().addAll("exercises-status-chip", statusTone(exercise.status()));

        HBox top = new HBox(8, type, status);
        top.setAlignment(Pos.CENTER_LEFT);
        if (exercise.locked()) {
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            FontIcon lockIcon = new FontIcon("fth-lock");
            lockIcon.getStyleClass().add("exercises-lock-icon");
            top.getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(spacer, lockIcon);
        }

        Label title = new Label(exercise.title());
        title.getStyleClass().add("exercises-card-title");
        title.setWrapText(true);
        title.setMaxWidth(Double.MAX_VALUE);

        HBox course = metaLine("fth-book-open", "Cours : " + exercise.courseTitle());
        HBox station = metaLine("fth-map-pin", exercise.stationLabel());
        VBox meta = new VBox(5, course, station);

        Button action = new Button(actionLabel(exercise));
        action.getStyleClass().add(actionStyle(exercise));
        if (exercise.locked()) {
            action.setGraphic(new FontIcon("fth-lock"));
            action.setDisable(true);
        } else {
            action.setOnAction(e -> openExercise(exercise));
        }

        HBox footer = new HBox(10, meta, action);
        footer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(meta, Priority.ALWAYS);

        VBox card = new VBox(10, top, title, footer);
        card.getStyleClass().addAll("card", "exercises-card");
        String cardTone = statusCardTone(exercise.status());
        if (!cardTone.isEmpty()) {
            card.getStyleClass().add(cardTone);
        }
        if (exercise.locked()) {
            card.getStyleClass().add("exercises-card-locked");
            card.setCursor(Cursor.DEFAULT);
        }
        card.setPrefWidth(340);
        return card;
    }

    private HBox metaLine(String iconCode, String text) {
        FontIcon icon = new FontIcon(iconCode);
        icon.getStyleClass().add("exercises-meta-icon");
        Label label = new Label(text);
        label.getStyleClass().add("exercises-meta-text");
        label.setWrapText(true);
        HBox row = new HBox(6, icon, label);
        row.setAlignment(Pos.TOP_LEFT);
        return row;
    }

    private String actionLabel(LearnerExercise exercise) {
        if (exercise.locked()) {
            return "Niveau verrouillé";
        }
        return switch (exercise.status()) {
            case TODO -> "Commencer";
            case SUCCESS -> "Refaire";
            case TO_REVIEW -> "Réessayer";
            case PENDING -> "Continuer";
        };
    }

    private String actionStyle(LearnerExercise exercise) {
        if (exercise.locked() || exercise.status() == LearnerExercise.Status.SUCCESS
                || exercise.status() == LearnerExercise.Status.PENDING) {
            return "station-secondary-button";
        }
        return "station-primary-button";
    }

    private String typeTone(LearnerExercise.Type type) {
        return switch (type) {
            case QCM -> "exercises-type-qcm";
            case PYTHON -> "exercises-type-python";
            case OPEN -> "exercises-type-open";
        };
    }

    private String statusTone(LearnerExercise.Status status) {
        return switch (status) {
            case TODO -> "exercises-status-todo";
            case SUCCESS -> "exercises-status-success";
            case TO_REVIEW -> "exercises-status-review";
            case PENDING -> "exercises-status-pending";
        };
    }

    private String statusCardTone(LearnerExercise.Status status) {
        return switch (status) {
            case SUCCESS -> "exercises-card-success";
            case TO_REVIEW -> "exercises-card-review";
            case PENDING -> "exercises-card-pending";
            case TODO -> "";
        };
    }

    private void openExercise(LearnerExercise exercise) {
        LearnerStation station = stations.stream()
                .filter(item -> item.number().equals(exercise.stationNumber()))
                .findFirst()
                .orElse(null);
        if (station == null) {
            return;
        }
        LearnerStation.Course course = station.courses().stream()
                .filter(item -> item.title().equals(exercise.courseTitle()))
                .findFirst()
                .orElse(null);
        if (course == null) {
            return;
        }
        stationService.openExercise(station, course, exercise.exerciseIndex());
        navigation.navigateTo(Route.COURSE_DETAIL);
    }

    private VBox buildEmptyState() {
        FontIcon icon = new FontIcon("fth-search");
        icon.getStyleClass().add("exercises-empty-icon");

        Label title = new Label("Aucun exercice dans cette vue");
        title.getStyleClass().add("exercises-empty-title");

        Label text = new Label("Modifie les filtres ou la recherche pour retrouver un exercice.");
        text.getStyleClass().add("exercises-empty-text");
        text.setWrapText(true);

        VBox box = new VBox(8, icon, title, text);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().addAll("card", "exercises-empty");
        return box;
    }

    private void toggleClass(Region node, String styleClass, boolean active) {
        node.getStyleClass().remove(styleClass);
        if (active) {
            node.getStyleClass().add(styleClass);
        }
    }

    private void fixSize(Region region, double size) {
        region.setMinSize(size, size);
        region.setPrefSize(size, size);
        region.setMaxSize(size, size);
    }

    private enum StatusFilter {
        ALL("Tous", null),
        TODO("À faire", LearnerExercise.Status.TODO),
        SUCCESS("Réussis", LearnerExercise.Status.SUCCESS),
        TO_REVIEW("Échoués / À récupérer", LearnerExercise.Status.TO_REVIEW),
        PENDING("En attente de correction", LearnerExercise.Status.PENDING);

        private final String label;
        private final LearnerExercise.Status status;

        StatusFilter(String label, LearnerExercise.Status status) {
            this.label = label;
            this.status = status;
        }

        public String getLabel() {
            return label;
        }
    }
}

