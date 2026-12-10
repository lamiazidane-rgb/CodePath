package com.pylo.view.pages.admin;

import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Popup;

import java.net.URL;

/**
 * Source unique des notifications fictives de l'espace admin.
 * Le panneau est partagé par l'icône cloche du tableau de bord et celle de la
 * barre du haut, donc les deux affichent la même liste.
 */
public final class AdminNotifications {

    private static final String[][] ITEMS = {
            {"Karim Benali", "Demande de compte enseignant à valider", "il y a 12 min"},
            {"Salma Khelifi", "Nouveau test publié — Station 4", "il y a 1 h"},
            {"Nadia Cherif", "Compte suspendu par un administrateur", "il y a 3 h"},
            {"Amine Bouzid", "Nouvelle inscription à valider", "hier"},
            {"Nour Mansouri", "Station 5 terminée à 100 %", "hier"},
            {"Yasmine Haddad", "Rôle administrateur attribué à Inès Zaidi", "il y a 2 jours"},
    };

    private AdminNotifications() {
    }

    /** Nombre de notifications affichées par la pastille. */
    public static int count() {
        return ITEMS.length;
    }

    /**
     * Ouvre le panneau de notifications sous l'icône cloche.
     *
     * @param anchor    icône cloche qui sert de repère
     * @param onReadAll action lancée par « Tout marquer comme lu » (peut être null)
     */
    public static void popup(Node anchor, Runnable onReadAll) {
        Label title = new Label("Notifications");
        title.getStyleClass().add("admin-card-title");

        Label counter = new Label(ITEMS.length + " non lues");
        counter.getStyleClass().add("admin-badge");
        Tooltip.install(counter, new Tooltip("Notifications non lues"));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox head = new HBox(10, title, spacer, counter);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("admin-notif-head");

        VBox list = list();

        Button readAll = new Button("Tout marquer comme lu");
        readAll.getStyleClass().addAll("admin-btn-secondary", "admin-btn-sm");
        readAll.setMaxWidth(Double.MAX_VALUE);
        readAll.setTooltip(new Tooltip("Masquer la pastille des notifications"));
        readAll.setOnAction(e -> {
            if (onReadAll != null) {
                onReadAll.run();
            }
            counter.setText("Tout est lu");
        });

        VBox panel = new VBox(10, head, list, readAll);
        panel.getStyleClass().add("admin-notif-panel");
        panel.setPrefWidth(370);
        panel.setMaxWidth(370);

        URL css = AdminNotifications.class.getResource("/css/pages/admin.css");
        if (css != null) {
            panel.getStylesheets().add(css.toExternalForm());
        }

        Popup popup = new Popup();
        popup.setAutoHide(true);
        popup.getContent().add(panel);

        Bounds bounds = anchor.localToScreen(anchor.getBoundsInLocal());
        if (bounds != null) {
            double x = bounds.getMaxX() - 370;
            if (x < 8) {
                x = 8;
            }
            popup.show(anchor, x, bounds.getMaxY() + 8);
        }
    }

    /** Liste verticale des notifications, réutilisable dans une page. */
    public static VBox list() {
        VBox list = new VBox();
        for (String[] item : ITEMS) {
            list.getChildren().add(row(item));
        }
        return list;
    }

    private static Node row(String[] item) {
        Label who = new Label(item[0]);
        who.getStyleClass().add("admin-notif-title");

        Label what = new Label(item[1]);
        what.getStyleClass().add("admin-notif-text");
        what.setWrapText(true);
        what.setMaxWidth(270);

        Label when = new Label(item[2]);
        when.getStyleClass().add("admin-notif-time");

        VBox texts = new VBox(2, who, what, when);

        HBox row = new HBox(10, new Circle(4, Color.web("#8B3DFF")), texts);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("admin-notif-row");
        return row;
    }
}