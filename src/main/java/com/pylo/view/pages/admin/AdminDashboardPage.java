package com.pylo.view.pages.admin;

import com.pylo.navigation.Route;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Popup;

import java.net.URL;

/**
 * Tableau de bord de l'administrateur : supervision globale de la plateforme.
 * Il ne gère pas le contenu pédagogique (rôle de l'enseignant) mais les comptes
 * et les accès. Toutes les données affichées sont fictives (démo).
 *
 * <p>Les cartes KPI et les actions rapides renvoient vers les pages de gestion
 * correspondantes.</p>
 */
public class AdminDashboardPage extends VBox {

    private static final String[] INACTIVE = {"Inactif"};

    private static final String[][] NOTIFICATIONS = {
            {"Karim Benali", "Demande de compte enseignant à valider", "il y a 12 min"},
            {"Salma Khelifi", "Nouveau test publié — Station 4", "il y a 1 h"},
            {"Nadia Cherif", "Compte suspendu par un administrateur", "il y a 3 h"},
            {"Amine Bouzid", "Nouvelle inscription à valider", "hier"},
            {"Nour Mansouri", "Station 5 terminée à 100 %", "hier"},
            {"Yasmine Haddad", "Rôle administrateur attribué à Inès Zaidi", "il y a 2 jours"},
    };

    private final Label notifBadge = new Label(String.valueOf(NOTIFICATIONS.length));
    private final Label notifCount = new Label(NOTIFICATIONS.length + " non lues");

    public AdminDashboardPage() {
        super(18);
        getStyleClass().add("admin-page");

        URL css = getClass().getResource("/css/pages/admin.css");
        if (css != null) {
            getStylesheets().add(css.toExternalForm());
        }

        getChildren().addAll(
                buildHeader(),
                buildKpiRow(),
                buildBottomRow()
        );
    }

    /* ------------------------------------------------------------------ */
    /* En-tête                                                            */
    /* ------------------------------------------------------------------ */

    private Node buildHeader() {
        Label title = new Label("Tableau de bord");
        title.getStyleClass().add("admin-page-title");

        Label subtitle = new Label("Bonjour Alex — Supervision globale de la plateforme PYLO");
        subtitle.getStyleClass().add("admin-page-subtitle");

        VBox texts = new VBox(5, title, subtitle);

        Button bell = new Button();
        bell.setGraphic(AdminIcons.of(AdminIcons.BELL, 18));
        bell.getStyleClass().add("admin-icon-button");
        bell.setTooltip(new Tooltip("Voir les " + NOTIFICATIONS.length + " notifications"));
        bell.setOnAction(e -> showNotifications(bell));

        notifBadge.getStyleClass().add("admin-badge");

        StackPane bellStack = new StackPane(bell, notifBadge);
        StackPane.setAlignment(notifBadge, Pos.TOP_RIGHT);
        StackPane.setMargin(notifBadge, new Insets(-5, -5, 0, 0));
        bellStack.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        Button create = new Button("Créer un compte utilisateur");
        create.setGraphic(AdminIcons.of(AdminIcons.PLUS, 15, "admin-icon-on-primary"));
        create.getStyleClass().add("admin-btn-primary");
        create.setTooltip(new Tooltip("Ouvrir la gestion des comptes"));
        create.setOnAction(e -> AdminNavigation.go(Route.USERS_MANAGEMENT));

        HBox actions = new HBox(12, bellStack, create);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(16, texts, spacer, actions);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /* ------------------------------------------------------------------ */
    /* Notifications fictives                                             */
    /* ------------------------------------------------------------------ */

    private void showNotifications(Node anchor) {
        Label title = new Label("Notifications");
        title.getStyleClass().add("admin-card-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox head = new HBox(10, title, spacer, notifCount);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("admin-notif-head");

        VBox list = new VBox();
        for (String[] notif : NOTIFICATIONS) {
            list.getChildren().add(notificationRow(notif));
        }

        Popup popup = new Popup();
        popup.setAutoHide(true);

        Button readAll = new Button("Tout marquer comme lu");
        readAll.getStyleClass().addAll("admin-btn-secondary", "admin-btn-sm");
        readAll.setMaxWidth(Double.MAX_VALUE);
        readAll.setTooltip(new Tooltip("Marquer les notifications comme lues"));
        readAll.setOnAction(e -> {
            notifBadge.setVisible(false);
            notifBadge.setManaged(false);
            notifCount.setText("Tout est lu");
            popup.hide();
        });

        VBox panel = new VBox(10, head, list, readAll);
        panel.getStyleClass().add("admin-notif-panel");
        panel.setPrefWidth(370);
        panel.setMaxWidth(370);
        panel.getStylesheets().addAll(getStylesheets());
        popup.getContent().add(panel);

        Bounds bounds = anchor.localToScreen(anchor.getBoundsInLocal());
        if (bounds != null) {
            popup.show(anchor, bounds.getMaxX() - 370, bounds.getMaxY() + 8);
        }
    }

    private Node notificationRow(String[] notif) {
        Label who = new Label(notif[0]);
        who.getStyleClass().add("admin-notif-title");

        Label what = new Label(notif[1]);
        what.getStyleClass().add("admin-notif-text");
        what.setWrapText(true);
        what.setMaxWidth(270);

        Label when = new Label(notif[2]);
        when.getStyleClass().add("admin-notif-time");

        VBox texts = new VBox(2, who, what, when);

        HBox row = new HBox(10, new Circle(4, Color.web("#8B3DFF")), texts);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("admin-notif-row");
        return row;
    }

    /* ------------------------------------------------------------------ */
    /* Cartes KPI                                                         */
    /* ------------------------------------------------------------------ */

    private Node buildKpiRow() {
        HBox row = new HBox(16,
                kpiCard("Utilisateurs totaux", "12", "Gérer tous les comptes",
                        AdminIcons.USERS, "admin-tile-lavender", "admin-icon-violet",
                        Route.USERS_MANAGEMENT, null),
                kpiCard("Enseignants", "3", "Voir les enseignants",
                        AdminIcons.GRADUATION, "admin-tile-cream", "admin-icon-ink",
                        Route.TEACHERS_MANAGEMENT, null),
                kpiCard("Apprenants", "7", "Voir les apprenants",
                        AdminIcons.BOOK_OPEN, "admin-tile-mint", "admin-icon-green",
                        Route.LEARNERS_MANAGEMENT, null),
                kpiCard("Comptes à traiter", "2", "Filtrer les comptes inactifs",
                        AdminIcons.ALERT, "admin-tile-pink", "admin-icon-red",
                        Route.USERS_MANAGEMENT, "Inactif"));

        for (Node card : row.getChildren()) {
            HBox.setHgrow(card, Priority.ALWAYS);
        }
        return row;
    }

    private Node kpiCard(String label, String value, String footer,
                         String icon, String tileClass, String iconClass,
                         Route route, String statusFilter) {
        Label name = new Label(label);
        name.getStyleClass().add("admin-kpi-label");

        StackPane tile = new StackPane(AdminIcons.of(icon, 18, iconClass));
        tile.getStyleClass().addAll("admin-kpi-tile", tileClass);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox top = new HBox(10, name, spacer, tile);
        top.setAlignment(Pos.CENTER_LEFT);

        Label number = new Label(value);
        number.getStyleClass().add("admin-kpi-value");

        Label link = new Label(footer + "  →");
        link.getStyleClass().add("admin-link");

        VBox card = new VBox(9, top, number, link);
        card.getStyleClass().addAll("admin-card", "admin-kpi-card", "admin-clickable");
        card.setMaxWidth(Double.MAX_VALUE);
        card.setOnMouseClicked(e -> open(route, statusFilter));
        Tooltip.install(card, new Tooltip(footer));
        return card;
    }

    /* ------------------------------------------------------------------ */
    /* Actions rapides                                                    */
    /* ------------------------------------------------------------------ */

    private Node buildBottomRow() {
        return buildQuickActionsCard();
    }

    private VBox buildQuickActionsCard() {
        Label title = new Label("Actions rapides");
        title.getStyleClass().add("admin-card-title");

        Label subtitle = new Label("Gestion des comptes et des accès");
        subtitle.getStyleClass().add("admin-card-subtitle");

        VBox actions = new VBox(9,
                quickAction("Créer un compte enseignant", AdminIcons.USER_PLUS,
                        "Ouvrir la gestion des enseignants", Route.TEACHERS_MANAGEMENT, null),
                quickAction("Créer un compte apprenant", AdminIcons.USERS,
                        "Ouvrir la gestion des apprenants", Route.LEARNERS_MANAGEMENT, null),
                quickAction("Attribuer un rôle", AdminIcons.SHIELD,
                        "Ouvrir la gestion des utilisateurs", Route.USERS_MANAGEMENT, null),
                quickAction("Suspendre un compte", AdminIcons.ALERT,
                        "Voir les comptes actifs", Route.USERS_MANAGEMENT, "Actif"));

        VBox card = new VBox(12, title, subtitle, actions);
        card.getStyleClass().addAll("admin-card", "admin-fill-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private Button quickAction(String text, String icon, String tooltip,
                               Route route, String statusFilter) {
        Button button = new Button(text);
        button.setGraphic(AdminIcons.of(icon, 15, "admin-icon-violet"));
        button.getStyleClass().add("admin-btn-secondary");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setTooltip(new Tooltip(tooltip));
        button.setOnAction(e -> open(route, statusFilter));
        return button;
    }

    /**
     * Ouvre une page de gestion, éventuellement avec un filtre de statut
     * pré-sélectionné (ex. « comptes inactifs »).
     */
    private void open(Route route, String statusFilter) {
        if (statusFilter != null) {
            AdminAccountsPage.requestStatusFilter(statusFilter);
        }
        AdminNavigation.go(route);
    }
}
