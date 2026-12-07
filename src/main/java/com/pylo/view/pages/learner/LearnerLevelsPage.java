package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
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

public class LearnerLevelsPage extends VBox {

    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();
    private final List<LearnerStation> stations = stationService.getStations();
    private final LearnerStation currentStation = stationService.getCurrentStation();
    private final int currentStationIndex = stations.indexOf(currentStation);

    private final VBox infoBox = new VBox(6);

    public LearnerLevelsPage() {
        super(16);
        getStyleClass().add("page");
        URL stylesheet = getClass().getResource("/css/pages/learner-levels.css");
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : /css/pages/learner-levels.css");
        }
        getStylesheets().add(stylesheet.toExternalForm());

        getChildren().addAll(LearnerPageChrome.backRow(), buildHeader(), buildMapCard(), buildInfoCard());
        showHint("Clique sur un niveau valide ou en cours pour ouvrir la station. Les niveaux verrouilles affichent ce qu'il reste a faire.");
    }

    private VBox buildHeader() {
        Label title = new Label("Mes niveaux");
        title.getStyleClass().add("page-title");
        Text subtitle = new Text("Suis ton parcours station par station jusqu'au tresor final.");
        subtitle.getStyleClass().add("levels-subtitle");
        subtitle.setWrappingWidth(620);
        return new VBox(4, title, subtitle);
    }

    private VBox buildMapCard() {
        Label title = new Label("Carte des niveaux");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Un parcours en serpentin, comme une vraie chasse au tresor.");
        subtitle.getStyleClass().add("levels-map-subtitle");
        VBox copy = new VBox(2, title, subtitle);

        Label counter = new Label(validatedCount() + " / " + stations.size() + " valides");
        counter.getStyleClass().add("route-counter");

        HBox header = new HBox(12, copy, spacer(), counter);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox rows = new VBox(6);
        rows.getChildren().add(buildTopRow());
        rows.getChildren().add(buildConnectorRow());
        rows.getChildren().add(buildBottomRow());

        VBox card = new VBox(14, header, rows);
        card.getStyleClass().addAll("card", "levels-map-card");
        return card;
    }

    private HBox buildTopRow() {
        // 01 -> 02 -> 03 (gauche a droite)
        HBox row = new HBox(0);
        row.setAlignment(Pos.TOP_CENTER);
        row.getChildren().add(buildNode(stations.get(0), 0));
        row.getChildren().add(routeLine(lineClass(1), "fth-arrow-right"));
        row.getChildren().add(buildNode(stations.get(1), 1));
        row.getChildren().add(routeLine(lineClass(2), "fth-arrow-right"));
        row.getChildren().add(buildNode(stations.get(2), 2));
        return row;
    }

    private HBox buildConnectorRow() {
        // virage vertical a droite : descend de 03 vers 04
        Region left = new Region();
        Region middle = new Region();
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(middle, Priority.ALWAYS);

        VBox railBox = new VBox(2);
        railBox.setAlignment(Pos.TOP_CENTER);
        Region rail = new Region();
        rail.getStyleClass().addAll("levels-connector-down",
                currentStationIndex >= 3 ? "levels-connector-active" : "levels-connector-down-todo");
        FontIcon down = new FontIcon("fth-arrow-down");
        down.getStyleClass().add("levels-arrow-down");
        railBox.getChildren().addAll(rail, down);

        HBox row = new HBox(left, middle, railBox);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(0, 86, 0, 0));
        return row;
    }

    private HBox buildBottomRow() {
        // affiche gauche->droite : Terminus(06) - 05 - 04, sens de parcours : 04 -> 05 -> 06
        // donc 04 est sous 03
        HBox row = new HBox(0);
        row.setAlignment(Pos.TOP_CENTER);
        row.getChildren().add(buildTreasureNode());
        row.getChildren().add(routeLine(lineClass(5, true), "fth-arrow-left"));
        row.getChildren().add(buildNode(stations.get(4), 4)); // Station 05
        row.getChildren().add(routeLine(lineClass(4, true), "fth-arrow-left"));
        row.getChildren().add(buildNode(stations.get(3), 3)); // Station 04
        return row;
    }

    private VBox buildNode(LearnerStation station, int index) {
        StackPane dot = new StackPane();
        dot.getStyleClass().addAll("route-dot", "route-dot-" + station.status().name().toLowerCase());
        FontIcon icon = new FontIcon(dotIcon(station.status(), station.icon()));
        icon.getStyleClass().add("route-dot-icon");
        dot.getChildren().add(icon);
        fixSize(dot, 52);

        Label number = new Label("STATION " + station.number());
        number.getStyleClass().add("route-station-number");
        Label name = new Label(station.name());
        name.getStyleClass().add("route-station-name");
        name.setWrapText(true);
        name.setAlignment(Pos.CENTER);
        name.setMaxWidth(150);

        VBox labels = new VBox(4, number, name);
        labels.setAlignment(Pos.TOP_CENTER);
        labels.setMinHeight(72);

        if (station.status() == LearnerStation.Status.VALIDATED) {
            Label stamp = new Label("VALIDE");
            stamp.getStyleClass().add("route-stamp");
            labels.getChildren().add(stamp);
        } else if (station.status() == LearnerStation.Status.CURRENT) {
            Label here = new Label("Tu es ici");
            here.getStyleClass().add("route-here");
            Label progress = new Label(station.coursesDone() + "/" + station.coursesTotal() + " cours - "
                    + station.exercisesDoneCount() + "/" + station.exercisesTotalCount() + " exos");
            progress.getStyleClass().add("route-progress");
            progress.setWrapText(true);
            progress.setAlignment(Pos.CENTER);
            progress.setMaxWidth(150);
            labels.getChildren().addAll(here, progress);
        } else {
            Label locked = new Label("Verrouille");
            locked.getStyleClass().add("route-locked-label");
            labels.getChildren().add(locked);
        }

        VBox node = new VBox(8, dot, labels);
        node.setAlignment(Pos.TOP_CENTER);
        node.setMinWidth(170);
        node.setPrefWidth(190);
        node.setMaxWidth(220);
        node.getStyleClass().add("route-station-clickable");
        node.setCursor(Cursor.HAND);
        node.setOnMouseClicked(e -> handleStationClick(station));
        HBox.setHgrow(node, Priority.ALWAYS);

        if (station.status() == LearnerStation.Status.CURRENT) {
            node.getStyleClass().add("route-station-current");
        }
        if (station.status() == LearnerStation.Status.LOCKED) {
            Tooltip.install(node, new Tooltip("Valide d'abord le niveau precedent pour debloquer cette station."));
        }
        return node;
    }

    private VBox buildTreasureNode() {
        Circle halo = new Circle(34);
        halo.getStyleClass().add("treasure-halo");
        Circle ring = new Circle(28);
        ring.getStyleClass().add("treasure-ring");
        FontIcon icon = new FontIcon("fth-gift");
        icon.getStyleClass().add("treasure-icon");
        StackPane dot = new StackPane(halo, ring, icon);
        fixSize(dot, 72);

        Label number = new Label("STATION 06");
        number.getStyleClass().add("route-station-number");
        Label name = new Label("Terminus - Tresor final");
        name.getStyleClass().add("route-station-name");
        name.setWrapText(true);
        name.setAlignment(Pos.CENTER);
        name.setMaxWidth(150);
        Label hint = new Label("Valide tous les niveaux");
        hint.getStyleClass().add("route-locked-label");

        VBox labels = new VBox(4, number, name, hint);
        labels.setAlignment(Pos.TOP_CENTER);
        labels.setMinHeight(72);

        VBox node = new VBox(8, dot, labels);
        node.setAlignment(Pos.TOP_CENTER);
        node.setMinWidth(170);
        node.setPrefWidth(190);
        node.setMaxWidth(220);
        return node;
    }

    private HBox routeLine(String styleClass, String arrowIcon) {
        Region line = new Region();
        line.getStyleClass().addAll("levels-line", styleClass);
        line.setMinHeight(8);
        line.setPrefHeight(8);
        line.setMaxHeight(8);
        line.setMinWidth(24);
        HBox.setHgrow(line, Priority.ALWAYS);

        FontIcon arrow = new FontIcon(arrowIcon);
        arrow.getStyleClass().add("levels-arrow");

        HBox box = new HBox(4, line, arrow);
        box.setAlignment(Pos.CENTER);
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setTranslateY(24);
        // keep arrow visually on the line end
        if ("fth-arrow-left".equals(arrowIcon)) {
            box.getChildren().setAll(arrow, line);
        }
        return box;
    }

    private void handleStationClick(LearnerStation station) {
        if (station.status() == LearnerStation.Status.LOCKED) {
            showLockedInfo(station);
            return;
        }
        stationService.openStation(station);
        navigation.navigateTo(Route.STATION_DETAIL);
    }

    private VBox buildInfoCard() {
        Label title = new Label("Info niveau");
        title.getStyleClass().add("card-heading");
        infoBox.getStyleClass().add("levels-info-box");
        VBox card = new VBox(10, title, infoBox);
        card.getStyleClass().addAll("card", "levels-info-card");
        return card;
    }

    private void showHint(String message) {
        infoBox.getChildren().clear();
        Label text = new Label(message);
        text.getStyleClass().add("levels-info-text");
        text.setWrapText(true);
        infoBox.getChildren().add(text);
    }

    private void showLockedInfo(LearnerStation station) {
        infoBox.getChildren().clear();
        Label badge = new Label("Niveau verrouille");
        badge.getStyleClass().add("levels-locked-badge");
        Label name = new Label(station.label());
        name.getStyleClass().add("levels-info-title");
        LearnerStation previous = previousOf(station);
        String prevSummary = previous == null ? "" : " " + stationService.remainingSummary(previous);
        Label text = new Label("Valide d'abord le niveau precedent pour debloquer cette station." + prevSummary);
        text.getStyleClass().add("levels-info-text");
        text.setWrapText(true);

        Button openPrev = new Button("Voir le niveau en cours");
        openPrev.getStyleClass().add("station-secondary-button");
        openPrev.setOnAction(e -> {
            if (previous != null) {
                stationService.openStation(previous);
                navigation.navigateTo(Route.STATION_DETAIL);
            }
        });
        infoBox.getChildren().addAll(badge, name, text, openPrev);
    }

    private LearnerStation previousOf(LearnerStation station) {
        for (int i = 0; i < stations.size(); i++) {
            if (stations.get(i).number().equals(station.number()) && i > 0) {
                return stations.get(i - 1);
            }
        }
        return currentStation;
    }

    private long validatedCount() {
        return stations.stream().filter(s -> s.status() == LearnerStation.Status.VALIDATED).count();
    }

    private String lineClass(int targetIndex) {
        return lineClass(targetIndex, false);
    }

    private String lineClass(int targetIndex, boolean bottomRow) {
        // bottomRow targetIndex refers to station index being reached in flow direction
        if (targetIndex >= 0 && targetIndex < stations.size()
                && stations.get(targetIndex).status() == LearnerStation.Status.VALIDATED) {
            return "route-line-done";
        }
        if (targetIndex == currentStationIndex) {
            return "route-line-current";
        }
        // special case: line leading to terminus (index 5 means after station 05)
        if (targetIndex >= stations.size()) {
            boolean allDone = stations.stream().allMatch(s -> s.status() == LearnerStation.Status.VALIDATED);
            return allDone ? "route-line-done" : "route-line-todo";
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
