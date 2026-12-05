package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.DashboardState;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
import com.pylo.service.PeriodStats;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.util.List;

public class LearnerDashboardPage extends VBox {

    private final DashboardState state = DashboardState.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();
    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final List<LearnerStation> stations = stationService.getStations();
    private final LearnerStation currentStation = stationService.getCurrentStation();
    private final int currentStationIndex = stations.indexOf(currentStation);

    private final Label validatedValue = new Label();
    private final Label exercisesValue = new Label();
    private final Label successValue = new Label();

    private final ChangeListener<PeriodStats> statsListener =
            (obs, oldStats, newStats) -> updateSummary(newStats);

    public LearnerDashboardPage() {
        super(14);
        getStyleClass().add("page");
        URL stylesheet = getClass().getResource("/css/pages/learner-dashboard.css");
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : /css/pages/learner-dashboard.css");
        }
        getStylesheets().add(stylesheet.toExternalForm());

        getChildren().addAll(buildNextStopCard(), buildRouteCard(), buildSummaryRow());

        updateSummary(state.statsProperty().get());
        state.statsProperty().addListener(statsListener);

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                state.statsProperty().removeListener(statsListener);
            }
        });
    }

    private HBox buildNextStopCard() {
        Label kicker = new Label("PROCHAIN ARRÊT");
        kicker.getStyleClass().add("stop-kicker");

        Label station = new Label("STATION " + currentStation.number());
        station.getStyleClass().add("stop-station");
        Label type = new Label("COURS");
        type.getStyleClass().add("stop-type");
        HBox meta = new HBox(8, station, type);
        meta.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(currentStation.name());
        title.getStyleClass().add("stop-title");

        Text description = new Text(currentStation.description());
        description.getStyleClass().add("stop-description");
        description.setWrappingWidth(460);

        Button action = new Button("Continuer la station");
        action.getStyleClass().add("stop-action");
        action.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
        action.setGraphicTextGap(8);
        action.setGraphic(new FontIcon("fth-arrow-right"));
        action.setOnAction(e -> {
            stationService.openStation(currentStation);
            navigation.navigateTo(Route.STATION_DETAIL);
        });

        VBox copy = new VBox(5, kicker, meta, title, description, action);
        copy.setAlignment(Pos.TOP_LEFT);
        copy.setMaxWidth(560);
        HBox.setHgrow(copy, Priority.ALWAYS);
        VBox.setMargin(action, new Insets(2, 0, 0, 0));

        Circle halo = new Circle(62);
        halo.getStyleClass().add("stop-visual-halo");
        Circle ring = new Circle(46);
        ring.getStyleClass().add("stop-visual-ring");
        FontIcon icon = new FontIcon(currentStation.icon());
        icon.getStyleClass().add("stop-visual-icon");
        Label number = new Label(currentStation.number());
        number.getStyleClass().add("stop-visual-number");
        VBox center = new VBox(-2, icon, number);
        center.setAlignment(Pos.CENTER);
        StackPane visual = new StackPane(halo, ring, center);
        fixSize(visual, 132);

        HBox card = new HBox(20, copy, visual);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().addAll("card", "stop-card");
        return card;
    }

    private VBox buildRouteCard() {
        Label title = new Label("Votre itinéraire");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Cinq stations pour passer des bases au projet final.");
        subtitle.getStyleClass().add("route-subtitle");
        VBox copy = new VBox(2, title, subtitle);

        Label counter = new Label(validatedCount() + " / " + stations.size() + " validées");
        counter.getStyleClass().add("route-counter");

        HBox header = new HBox(12, copy, spacer(), counter);
        header.setAlignment(Pos.CENTER_LEFT);

        HBox route = new HBox();
        route.setAlignment(Pos.TOP_CENTER);
        for (int i = 0; i < stations.size(); i++) {
            route.getChildren().add(buildStation(stations.get(i), i));
        }

        VBox card = new VBox(12, header, route);
        card.getStyleClass().addAll("card", "route-card");
        return card;
    }

    private VBox buildStation(LearnerStation station, int index) {
        Region leftLine = routeLine(lineClass(index));
        Region rightLine = routeLine(lineClass(index + 1));
        if (index == 0) {
            leftLine.setOpacity(0);
        }
        if (index == stations.size() - 1) {
            rightLine.setOpacity(0);
        }

        StackPane dot = new StackPane();
        dot.getStyleClass().addAll("route-dot", "route-dot-" + station.status().name().toLowerCase());
        FontIcon icon = new FontIcon(dotIcon(station.status(), station.icon()));
        icon.getStyleClass().add("route-dot-icon");
        dot.getChildren().add(icon);
        fixSize(dot, 42);

        HBox track = new HBox(leftLine, dot, rightLine);
        track.setAlignment(Pos.CENTER);

        Label number = new Label("STATION " + station.number());
        number.getStyleClass().add("route-station-number");
        Label name = new Label(station.name());
        name.getStyleClass().add("route-station-name");
        name.setWrapText(true);
        name.setAlignment(Pos.CENTER);
        name.setMaxWidth(Double.MAX_VALUE);

        VBox labels = new VBox(4, number, name);
        labels.setAlignment(Pos.TOP_CENTER);
        labels.setFillWidth(true);
        labels.setMinHeight(62);

        if (station.status() == LearnerStation.Status.VALIDATED) {
            Label stamp = new Label("VALIDÉ");
            stamp.getStyleClass().add("route-stamp");
            labels.getChildren().add(stamp);
        } else if (station.status() == LearnerStation.Status.CURRENT) {
            Label here = new Label("Tu es ici");
            here.getStyleClass().add("route-here");
            Label progress = new Label(station.coursesDone() + " cours sur " + station.coursesTotal());
            progress.getStyleClass().add("route-progress");
            labels.getChildren().addAll(here, progress);
        } else {
            Label locked = new Label("Verrouillé");
            locked.getStyleClass().add("route-locked-label");
            labels.getChildren().add(locked);
            Tooltip.install(labels, new Tooltip("Franchis d'abord le portillon précédent."));
        }

        VBox node = new VBox(5, track, labels);
        node.setAlignment(Pos.TOP_CENTER);
        node.setMinWidth(118);
        node.setMaxWidth(Double.MAX_VALUE);
        node.getStyleClass().add("route-station-clickable");
        node.setCursor(Cursor.HAND);
        node.setOnMouseClicked(e -> {
            stationService.openStation(station);
            navigation.navigateTo(Route.STATION_DETAIL);
        });
        HBox.setHgrow(node, Priority.ALWAYS);

        if (station.status() == LearnerStation.Status.CURRENT) {
            node.getStyleClass().add("route-station-current");
        }
        return node;
    }

    private Region routeLine(String styleClass) {
        Region line = new Region();
        line.getStyleClass().addAll("route-line", styleClass);
        line.setMinHeight(3);
        line.setPrefHeight(3);
        line.setMaxHeight(3);
        HBox.setHgrow(line, Priority.ALWAYS);
        return line;
    }

    private String lineClass(int targetIndex) {
        if (targetIndex < stations.size()
                && stations.get(targetIndex).status() == LearnerStation.Status.VALIDATED) {
            return "route-line-done";
        }
        if (targetIndex == currentStationIndex) {
            return "route-line-current";
        }
        return "route-line-todo";
    }

    private String dotIcon(LearnerStation.Status status, String stationIcon) {
        return switch (status) {
            case VALIDATED -> "fth-check";
            case CURRENT -> stationIcon;
            case LOCKED -> "fth-lock";
        };
    }

    private long validatedCount() {
        return stations.stream()
                .filter(station -> station.status() == LearnerStation.Status.VALIDATED)
                .count();
    }

    private HBox buildSummaryRow() {
        Label title = new Label("En un coup d'œil");
        title.getStyleClass().add("card-heading");

        HBox metrics = new HBox(
                buildMetric("fth-flag", validatedValue, "Stations validées", "metric-green"),
                metricDivider(),
                buildMetric("fth-check-circle", exercisesValue, "Exercices réussis", "metric-purple"),
                metricDivider(),
                buildMetric("fth-target", successValue, "Taux de réussite", "metric-gold")
        );
        metrics.setAlignment(Pos.CENTER_LEFT);

        VBox summary = new VBox(12, title, metrics);
        summary.getStyleClass().addAll("card", "summary-card");
        HBox.setHgrow(summary, Priority.ALWAYS);

        FontIcon gift = new FontIcon("fth-gift");
        gift.getStyleClass().add("objects-icon");
        StackPane giftBox = new StackPane(gift);
        giftBox.getStyleClass().add("objects-icon-box");
        fixSize(giftBox, 42);

        Label objectsTitle = new Label("Objets trouvés");
        objectsTitle.getStyleClass().add("card-heading");
        long pendingObjects = state.pendingFoundObjectCount();
        Text objectsText = new Text(pendingObjects == 0
                ? "Aucune erreur à récupérer pour le moment."
                : pendingObjects + (pendingObjects > 1
                        ? " objets à récupérer sur votre parcours."
                        : " objet à récupérer sur votre parcours."));
        objectsText.getStyleClass().add("objects-text");
        objectsText.setWrappingWidth(190);
        Label objectsLink = link("Retrouver mes objets →", () -> navigation.navigateTo(Route.MY_BADGES));

        VBox objectsCopy = new VBox(3, objectsTitle, objectsText, objectsLink);
        objectsCopy.setMinWidth(0);
        HBox.setHgrow(objectsCopy, Priority.ALWAYS);

        HBox objectsBody = new HBox(12, giftBox, objectsCopy);
        objectsBody.setAlignment(Pos.CENTER_LEFT);

        VBox objects = new VBox(10, objectsBody);
        objects.getStyleClass().addAll("card", "objects-card");
        objects.setMinWidth(230);
        objects.setPrefWidth(280);
        objects.setMaxWidth(330);

        HBox row = new HBox(16, summary, objects);
        return row;
    }

    private HBox buildMetric(String iconLiteral, Label value, String caption, String toneClass) {
        FontIcon icon = new FontIcon(iconLiteral);
        icon.getStyleClass().add("metric-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().addAll("metric-icon-box", toneClass);
        fixSize(iconBox, 34);

        value.getStyleClass().add("metric-value");
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("metric-caption");
        VBox copy = new VBox(1, value, captionLabel);
        copy.setAlignment(Pos.CENTER_LEFT);

        HBox metric = new HBox(10, iconBox, copy);
        metric.setAlignment(Pos.CENTER_LEFT);
        metric.getStyleClass().add("metric");
        HBox.setHgrow(metric, Priority.ALWAYS);
        return metric;
    }

    private Region metricDivider() {
        Region divider = new Region();
        divider.getStyleClass().add("metric-divider");
        divider.setMinWidth(1);
        divider.setPrefWidth(1);
        divider.setMaxWidth(1);
        divider.setMinHeight(40);
        divider.setPrefHeight(40);
        divider.setMaxHeight(40);
        return divider;
    }

    private void updateSummary(PeriodStats stats) {
        validatedValue.setText(validatedCount() + " / " + stations.size());

        if (stats == null) {
            exercisesValue.setText("0");
            successValue.setText("0 %");
            return;
        }

        exercisesValue.setText(String.valueOf(stats.exercisesDone()));
        int rate = stats.exercisesTotal() == 0
                ? 0
                : (int) Math.round(stats.exercisesDone() * 100.0 / stats.exercisesTotal());
        successValue.setText(rate + " %");
    }

    private Label link(String text, Runnable action) {
        Label label = new Label(text);
        label.getStyleClass().add("link");
        label.setOnMouseClicked(e -> action.run());
        return label;
    }

    private void fixSize(Region region, double size) {
        region.setMinSize(size, size);
        region.setPrefSize(size, size);
        region.setMaxSize(size, size);
    }

    private Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }
}
