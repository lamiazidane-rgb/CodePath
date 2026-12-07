package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.DashboardState;
import com.pylo.service.FoundObject;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LearnerFoundObjectsPage extends VBox {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH);

    private final DashboardState dashboardState = DashboardState.getInstance();
    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();
    private final List<LearnerStation> stations = stationService.getStations();

    private final VBox listHost = new VBox(12);
    private final Label pendingValue = new Label();
    private final Label recoveredValue = new Label();
    private final Map<StatusFilter, Button> statusPills = new EnumMap<>(StatusFilter.class);
    private final Map<String, Button> stationPills = new LinkedHashMap<>();

    private StatusFilter statusFilter = StatusFilter.ALL;
    private String stationFilter = "ALL";

    public LearnerFoundObjectsPage() {
        super(16);
        getStyleClass().add("page");
        setMinWidth(0);
        loadStylesheet("/css/pages/learner-station.css");
        loadStylesheet("/css/pages/learner-found-objects.css");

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
        Label kicker = new Label("SUIVI ET RATTRAPAGE");
        kicker.getStyleClass().add("objects-kicker");

        Label title = new Label("Objets trouvés");
        title.getStyleClass().add("objects-title");

        Text subtitle = new Text("Les erreurs commises en exercices ou en tests restent ici tant qu'elles ne sont pas récupérées. Reprends l'exercice ou révise le cours lié pour avancer.");
        subtitle.getStyleClass().add("objects-subtitle");
        subtitle.setWrappingWidth(610);

        VBox copy = new VBox(5, kicker, title, subtitle);
        HBox counters = new HBox(10,
                buildCounter("À récupérer", pendingValue, "fth-alert-circle", "objects-counter-warning"),
                buildCounter("Récupérés", recoveredValue, "fth-check-circle", "objects-counter-success"));
        counters.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(18, copy, spacer(), counters);
        row.setAlignment(Pos.CENTER_LEFT);

        VBox header = new VBox(row);
        header.getStyleClass().add("objects-header");
        return header;
    }

    private HBox buildCounter(String caption, Label value, String iconCode, String tone) {
        FontIcon icon = new FontIcon(iconCode);
        icon.getStyleClass().add("objects-counter-icon");

        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().addAll("objects-counter-icon-box", tone + "-box");

        value.getStyleClass().addAll("objects-counter-value", tone);

        Label label = new Label(caption);
        label.getStyleClass().add("objects-counter-caption");

        VBox copy = new VBox(1, value, label);
        HBox counter = new HBox(10, iconBox, copy);
        counter.setAlignment(Pos.CENTER_LEFT);
        counter.getStyleClass().addAll("objects-counter", tone);
        return counter;
    }

    private VBox buildFiltersCard() {
        Label statusLabel = new Label("Statut");
        statusLabel.getStyleClass().add("objects-filter-label");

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
        stationLabel.getStyleClass().add("objects-filter-label");

        FlowPane stationRow = new FlowPane(8, 8);
        Button allStations = filterPill("Toutes les stations");
        allStations.setOnAction(e -> {
            stationFilter = "ALL";
            refresh();
        });
        stationPills.put("ALL", allStations);
        stationRow.getChildren().add(allStations);

        for (LearnerStation station : stations) {
            String number = station.number();
            Button pill = filterPill("Station " + number + " · " + station.name());
            pill.setOnAction(e -> {
                stationFilter = number;
                refresh();
            });
            stationPills.put(number, pill);
            stationRow.getChildren().add(pill);
        }

        VBox statusBlock = new VBox(6, statusLabel, statusRow);
        VBox stationBlock = new VBox(6, stationLabel, stationRow);

        VBox card = new VBox(12, statusBlock, stationBlock);
        card.getStyleClass().addAll("card", "objects-filter-card");
        return card;
    }

    private Button filterPill(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("objects-filter-pill");
        return button;
    }

    private HBox buildListHeader() {
        Label title = new Label("Suivi des erreurs");
        title.getStyleClass().add("section-title");

        Label hint = new Label("Les tests affichent l'énoncé de la question ratée, jamais la bonne réponse.");
        hint.getStyleClass().add("objects-list-hint");

        return new HBox(12, title, hint);
    }

    private void refresh() {
        long pending = dashboardState.pendingFoundObjectCount();
        long recovered = dashboardState.getFoundObjects().stream()
                .filter(object -> object.status() == FoundObject.Status.RECOVERED)
                .count();
        pendingValue.setText(String.valueOf(pending));
        recoveredValue.setText(String.valueOf(recovered));

        List<FoundObject> visible = dashboardState.getFoundObjects().stream()
                .filter(this::matchesStatus)
                .filter(this::matchesStation)
                .sorted(Comparator.comparing(FoundObject::occurredAt).reversed())
                .toList();

        if (visible.isEmpty()) {
            listHost.getChildren().setAll(buildEmptyState());
        } else {
            listHost.getChildren().setAll(visible.stream().map(this::buildObjectCard).toList());
        }
        refreshFilterStyles();
    }

    private boolean matchesStatus(FoundObject object) {
        return switch (statusFilter) {
            case ALL -> true;
            case TO_RECOVER -> object.status() == FoundObject.Status.TO_RECOVER;
            case RECOVERED -> object.status() == FoundObject.Status.RECOVERED;
        };
    }

    private boolean matchesStation(FoundObject object) {
        return "ALL".equals(stationFilter) || stationFilter.equals(object.stationNumber());
    }

    private void refreshFilterStyles() {
        statusPills.forEach((filter, button) ->
                setActive(button, filter == statusFilter));
        stationPills.forEach((number, button) ->
                setActive(button, number.equals(stationFilter)));
    }

    private void setActive(Node node, boolean active) {
        node.getStyleClass().remove("objects-filter-pill-active");
        if (active) {
            node.getStyleClass().add("objects-filter-pill-active");
        }
    }

    private VBox buildObjectCard(FoundObject object) {
        Label station = new Label(object.stationLabel());
        station.getStyleClass().add("objects-station-chip");

        Label type = new Label(object.type().getLabel());
        type.getStyleClass().addAll("objects-type-chip",
                object.type() == FoundObject.Type.TEST ? "objects-type-test" : "objects-type-exercise");

        Label status = new Label(object.status().getLabel());
        status.getStyleClass().addAll("objects-status-chip",
                object.status() == FoundObject.Status.RECOVERED
                        ? "objects-status-recovered"
                        : "objects-status-pending");

        Label date = new Label("Erreur du " + DATE_FORMAT.format(object.occurredAt()));
        date.getStyleClass().add("objects-date");

        HBox meta = new HBox(8, station, type, status, spacer(), date);
        meta.setAlignment(Pos.CENTER_LEFT);

        Label prompt = new Label(object.prompt());
        prompt.getStyleClass().add("objects-prompt");
        prompt.setWrapText(true);
        prompt.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(11, meta, prompt);
        card.getStyleClass().addAll("card", "objects-card",
                object.status() == FoundObject.Status.RECOVERED
                        ? "objects-card-recovered"
                        : "objects-card-pending");

        if (object.status() == FoundObject.Status.TO_RECOVER) {
            Label hint = new Label(object.type() == FoundObject.Type.TEST
                    ? "La correction reste masquée : révise le cours lié avant de retenter le test."
                    : "Retourne à l'exercice pour corriger cette erreur.");
            hint.getStyleClass().add("objects-card-hint");
            hint.setWrapText(true);

            Button action = new Button(object.type() == FoundObject.Type.TEST
                    ? "Revoir le cours lié"
                    : "Retourner à l'exercice");
            action.getStyleClass().add(object.type() == FoundObject.Type.TEST
                    ? "station-secondary-button"
                    : "station-primary-button");
            action.setOnAction(e -> openLinkedContent(object));

            HBox footer = new HBox(10, hint, spacer(), action);
            footer.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(footer);
        }

        return card;
    }

    private VBox buildEmptyState() {
        FontIcon icon = new FontIcon("fth-search");
        icon.getStyleClass().add("objects-empty-icon");

        Label title = new Label("Aucun objet dans cette vue");
        title.getStyleClass().add("objects-empty-title");

        Label text = new Label("Modifie les filtres ou continue les exercices pour faire apparaître de nouvelles erreurs.");
        text.getStyleClass().add("objects-empty-text");
        text.setWrapText(true);

        VBox box = new VBox(8, icon, title, text);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().addAll("card", "objects-empty");
        return box;
    }

    private void openLinkedContent(FoundObject object) {
        LearnerStation station = findStation(object.stationNumber());
        if (station == null) {
            return;
        }

        LearnerStation.Course course = object.type() == FoundObject.Type.TEST
                ? firstCourse(station)
                : findCourse(station, object.courseTitle());
        if (course == null) {
            return;
        }

        stationService.openStation(station);
        stationService.openCourse(course);
        navigation.navigateTo(Route.COURSE_DETAIL);
    }

    private LearnerStation findStation(String number) {
        return stations.stream()
                .filter(station -> station.number().equals(number))
                .findFirst()
                .orElse(null);
    }

    private LearnerStation.Course findCourse(LearnerStation station, String title) {
        if (title == null) {
            return null;
        }
        return station.courses().stream()
                .filter(course -> course.title().equals(title))
                .findFirst()
                .orElse(null);
    }

    private LearnerStation.Course firstCourse(LearnerStation station) {
        return station.courses().isEmpty() ? null : station.courses().get(0);
    }

    private Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    private enum StatusFilter {
        ALL("Tous"),
        TO_RECOVER("À récupérer"),
        RECOVERED("Récupérés");

        private final String label;

        StatusFilter(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }
}

