package com.pylo.view.pages.admin;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;

/**
 * Page « Notifications » de l'espace admin. Elle affiche la même liste que le
 * panneau de la cloche, grâce à AdminNotifications.
 */
public class AdminNotificationsPage extends VBox {

    private final Label badge = new Label(AdminNotifications.count() + " non lues");
    private final Label status = new Label();

    public AdminNotificationsPage() {
        super(18);
        getStyleClass().add("admin-page");

        URL css = getClass().getResource("/css/pages/admin.css");
        if (css != null) {
            getStylesheets().add(css.toExternalForm());
        }

        getChildren().addAll(buildHeader(), buildCard());
    }

    private Node buildHeader() {
        Label title = new Label("Notifications");
        title.getStyleClass().add("admin-page-title");

        Label subtitle = new Label("Activité récente des comptes de la plateforme PYLO");
        subtitle.getStyleClass().add("admin-page-subtitle");

        return new VBox(5, title, subtitle);
    }

    private Node buildCard() {
        Label title = new Label("Toutes les notifications");
        title.getStyleClass().add("admin-card-title");

        badge.getStyleClass().add("admin-badge");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox head = new HBox(12, title, spacer, badge);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("admin-card-head");

        VBox list = AdminNotifications.list();

        Button readAll = new Button("Tout marquer comme lu");
        readAll.getStyleClass().add("admin-btn-primary");
        readAll.setOnAction(e -> {
            list.getChildren().clear();
            badge.setVisible(false);
            badge.setManaged(false);
            status.setText("Toutes les notifications sont lues.");
        });

        status.getStyleClass().add("admin-save-status");

        HBox actions = new HBox(12, readAll, status);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox body = new VBox(16, list, actions);
        body.getStyleClass().add("admin-settings-body");

        VBox card = new VBox(head, body);
        card.getStyleClass().addAll("admin-card", "admin-settings-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }
}