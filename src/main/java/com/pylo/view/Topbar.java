package com.pylo.view;

import com.pylo.domain.user.Utilisateur;
import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Role;
import com.pylo.navigation.Route;
import com.pylo.service.LearnerNotification;
import com.pylo.service.LearnerSearchService;
import com.pylo.service.SessionService;
import com.pylo.view.NavigationMenuModel.NavGroup;
import com.pylo.view.NavigationMenuModel.SubItem;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Topbar principale PYLO (#20232C) :
 * Logo, navigation horizontale, recherche, notifications et profil.
 */
public class Topbar extends HBox {

    private static final double COMPACT_USER_WIDTH = 1140;
    private static final double COMPACT_NAV_WIDTH = 950;
    private static final DateTimeFormatter NOTIF_TIME = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.FRENCH);

    private final NavigationService navigation = NavigationService.getInstance();
    private final SessionService session = SessionService.getInstance();
    private final LearnerSearchService searchService = new LearnerSearchService();
    private final Map<NavGroup, Button> groupButtons = new LinkedHashMap<>();
    private final Runnable onLogout;

    private final HBox navBox = new HBox(6);
    private final HBox searchBox = new HBox(8);
    private final TextField searchField = new TextField();
    private final Button clearSearchBtn = new Button();
    private final Label shortcutBadge = new Label("Ctrl+K");
    private final Button bellButton = new Button();
    private final Label bellBadge = new Label();
    private final HBox userBox = new HBox(10);
    private final VBox userTextBox = new VBox(1);
    private final Label avatarLabel = new Label();
    private final Label nameLabel = new Label();
    private final Label roleLabel = new Label();
    private final ContextMenu userMenu = new ContextMenu();
    private final ContextMenu searchMenu = new ContextMenu();
    private final ContextMenu notifMenu = new ContextMenu();

    private ContextMenu openDropdown;
    private Button openDropdownButton;
    private boolean compactNav = false;

    public Topbar() {
        this(null);
    }

    /** @param onLogout action de deconnexion (facultative) */
    public Topbar(Runnable onLogout) {
        super(14);
        this.onLogout = onLogout;

        getStyleClass().add("topbar");
        setAlignment(Pos.CENTER_LEFT);
        setMinHeight(68);
        setPrefHeight(68);
        setMaxHeight(68);

        navBox.getStyleClass().add("top-nav");
        navBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        getChildren().addAll(
                buildBrand(),
                buildDivider(),
                navBox,
                spacer,
                buildSearchBox(),
                buildBell(),
                buildDivider(),
                buildUserBox()
        );

        userMenu.getStyleClass().add("pylo-menu");
        searchMenu.getStyleClass().addAll("pylo-menu", "search-results-menu");
        notifMenu.getStyleClass().addAll("pylo-menu", "notif-menu");
        userBox.setOnMouseClicked(e -> {
            closeActiveDropdown();
            rebuildUserMenu();
            userMenu.show(userBox, Side.BOTTOM, 0, 6);
        });

        refreshNavigation(session.getCurrentUser());
        showUser(session.getCurrentUser());
        highlightRoute(navigation.getCurrentRoute());

        session.currentUserProperty().addListener((obs, oldUser, user) -> {
            closeActiveDropdown();
            refreshNavigation(user);
            showUser(user);
        });
        navigation.currentRouteProperty().addListener((obs, oldRoute, route) -> highlightRoute(route));
        widthProperty().addListener((obs, oldW, newW) -> applyResponsive(newW.doubleValue()));
    }

    /** Donne le focus a la recherche (Ctrl+K). */
    public void focusSearch() {
        searchField.requestFocus();
        searchField.selectAll();
    }

    /** Permet aux pages d'ecouter la recherche globale. */
    public StringProperty searchTextProperty() {
        return searchField.textProperty();
    }

    /* ---------- Construction ---------- */

    private Node buildBrand() {
        HBox brand = new HBox(10);
        brand.getStyleClass().add("brand-box");
        brand.setAlignment(Pos.CENTER_LEFT);

        URL url = getClass().getResource("/images/logo_PYLO.png");
        if (url != null) {
            ImageView logo = new ImageView(new Image(url.toExternalForm()));
            logo.setPreserveRatio(true);
            logo.setSmooth(true);
            logo.setFitHeight(60);
            logo.setFitWidth(190);

            StackPane logoWrap = new StackPane(logo);
            logoWrap.getStyleClass().add("brand-logo-wrap");
            logoWrap.setAlignment(Pos.CENTER);
            brand.getChildren().add(logoWrap);
        } else {
            Label glyph = new Label("P");
            glyph.getStyleClass().add("brand-mark-glyph");
            StackPane mark = new StackPane(glyph);
            mark.getStyleClass().add("brand-mark");

            Label name = new Label("PYLO");
            name.getStyleClass().add("brand-name");
            brand.getChildren().addAll(mark, name);
        }

        brand.setOnMouseClicked(e -> {
            closeActiveDropdown();
            navigation.navigateTo(Route.DASHBOARD);
        });
        return brand;
    }

    private Region buildDivider() {
        Region divider = new Region();
        divider.getStyleClass().add("topbar-divider");
        return divider;
    }

    private HBox buildSearchBox() {
        FontIcon icon = new FontIcon("fth-search");
        icon.getStyleClass().add("search-icon");

        searchField.setPromptText("Rechercher...");
        searchField.getStyleClass().add("search-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        FontIcon clearIcon = new FontIcon("fth-x");
        clearIcon.getStyleClass().add("search-clear-icon");
        clearSearchBtn.getStyleClass().add("search-clear-btn");
        clearSearchBtn.setGraphic(clearIcon);
        clearSearchBtn.setFocusTraversable(false);
        clearSearchBtn.setOnAction(e -> {
            searchField.clear();
            searchField.requestFocus();
        });
        clearSearchBtn.visibleProperty().bind(searchField.textProperty().isNotEmpty());
        clearSearchBtn.managedProperty().bind(clearSearchBtn.visibleProperty());

        shortcutBadge.getStyleClass().add("search-shortcut");
        shortcutBadge.visibleProperty().bind(searchField.textProperty().isEmpty());
        shortcutBadge.managedProperty().bind(shortcutBadge.visibleProperty());

        searchBox.getStyleClass().add("search-box");
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPrefWidth(260);
        searchBox.setMinWidth(160);
        searchBox.setMaxWidth(320);
        searchBox.getChildren().addAll(icon, searchField, clearSearchBtn, shortcutBadge);

        searchField.focusedProperty().addListener((obs, was, focused) ->
                toggleClass(searchBox, "focused", focused));
        searchField.textProperty().addListener((obs, oldV, newV) -> updateSearchResults(newV));

        return searchBox;
    }

    private void updateSearchResults(String query) {
        List<LearnerSearchService.SearchResult> results = searchService.search(query);
        searchMenu.getItems().clear();
        if (results.isEmpty() || query == null || query.isBlank()) {
            searchMenu.hide();
            return;
        }

        String currentCategory = null;
        for (LearnerSearchService.SearchResult result : results) {
            if (!result.category().equals(currentCategory)) {
                currentCategory = result.category();
                Label cat = new Label(currentCategory);
                cat.getStyleClass().add("search-cat-label");
                CustomMenuItem catItem = new CustomMenuItem(cat, false);
                catItem.setHideOnClick(false);
                searchMenu.getItems().add(catItem);
            }

            FontIcon ic = new FontIcon(result.icon());
            ic.getStyleClass().add("dropdown-item-icon");
            Label title = new Label(result.title());
            title.getStyleClass().add("dropdown-item-title");
            Label detail = new Label(result.detail());
            detail.getStyleClass().add("dropdown-item-desc");
            VBox texts = new VBox(1, title, detail);
            texts.setAlignment(Pos.CENTER_LEFT);
            HBox row = new HBox(10, ic, texts);
            row.setAlignment(Pos.CENTER_LEFT);

            MenuItem item = new MenuItem();
            item.setGraphic(row);
            item.getStyleClass().add("dropdown-menu-item");
            item.setOnAction(e -> {
                searchField.clear();
                searchMenu.hide();
                result.action().run();
            });
            searchMenu.getItems().add(item);
        }

        if (!searchMenu.isShowing()) {
            searchMenu.show(searchField, Side.BOTTOM, 0, 6);
        }
    }

    private StackPane buildBell() {
        FontIcon bellIcon = new FontIcon("fth-bell");
        bellIcon.getStyleClass().add("icon-button-glyph");

        bellButton.getStyleClass().add("icon-button");
        bellButton.setGraphic(bellIcon);
        bellButton.setTooltip(new Tooltip("Notifications"));
        bellButton.setOnAction(e -> {
            closeActiveDropdown();
            toggleNotifications();
        });

        bellBadge.getStyleClass().add("bell-badge");
        bellBadge.setMouseTransparent(true);
        bellBadge.textProperty().bind(Bindings.createStringBinding(() -> {
            int count = session.unreadNotificationsProperty().get();
            return count > 9 ? "9+" : String.valueOf(count);
        }, session.unreadNotificationsProperty()));
        bellBadge.visibleProperty().bind(session.unreadNotificationsProperty().greaterThan(0));
        bellBadge.managedProperty().bind(bellBadge.visibleProperty());

        StackPane.setAlignment(bellBadge, Pos.TOP_RIGHT);
        StackPane.setMargin(bellBadge, new Insets(-4, -4, 0, 0));

        StackPane wrapper = new StackPane(bellButton, bellBadge);
        wrapper.setPickOnBounds(false);
        return wrapper;
    }

    private void toggleNotifications() {
        if (notifMenu.isShowing()) {
            notifMenu.hide();
            return;
        }
        rebuildNotifications();
        notifMenu.show(bellButton, Side.BOTTOM, -260, 8);
        session.markNotificationsRead();
    }

    private void rebuildNotifications() {
        notifMenu.getItems().clear();

        Label title = new Label("Notifications");
        title.getStyleClass().add("notif-title");
        Button markRead = new Button("Tout marquer comme lu");
        markRead.getStyleClass().add("notif-mark-read");
        markRead.setOnAction(e -> { session.markNotificationsRead(); rebuildNotifications(); });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, title, spacer, markRead);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("notif-header");
        CustomMenuItem headerItem = new CustomMenuItem(header, false);
        headerItem.setHideOnClick(false);
        notifMenu.getItems().add(headerItem);
        notifMenu.getItems().add(new SeparatorMenuItem());

        List<LearnerNotification> items = session.getNotifications();
        if (items.isEmpty()) {
            Label empty = new Label("Aucune notification.");
            empty.getStyleClass().add("notif-empty");
            CustomMenuItem emptyItem = new CustomMenuItem(empty, false);
            emptyItem.setHideOnClick(false);
            notifMenu.getItems().add(emptyItem);
            return;
        }

        for (LearnerNotification n : items) {
            FontIcon ic = new FontIcon(n.icon());
            ic.getStyleClass().add("notif-item-icon");
            Label t = new Label(n.title());
            t.getStyleClass().add("notif-item-title");
            Label d = new Label(n.detail());
            d.getStyleClass().add("notif-item-detail");
            d.setWrapText(true);
            Label time = new Label(n.time() == null ? "" : n.time().format(NOTIF_TIME));
            time.getStyleClass().add("notif-item-time");
            VBox texts = new VBox(2, t, d, time);
            texts.setAlignment(Pos.CENTER_LEFT);
            HBox row = new HBox(10, ic, texts);
            row.setAlignment(Pos.TOP_LEFT);
            row.getStyleClass().add("notif-item");
            if (!n.read()) {
                row.getStyleClass().add("notif-item-unread");
            }
            CustomMenuItem item = new CustomMenuItem(row, false);
            item.setHideOnClick(false);
            notifMenu.getItems().add(item);
        }
    }

    private HBox buildUserBox() {
        avatarLabel.getStyleClass().add("avatar");
        avatarLabel.setAlignment(Pos.CENTER);

        nameLabel.getStyleClass().add("user-name");
        roleLabel.getStyleClass().add("user-role");

        userTextBox.setAlignment(Pos.CENTER_LEFT);
        userTextBox.getChildren().addAll(nameLabel, roleLabel);

        FontIcon chevron = new FontIcon("fth-chevron-down");
        chevron.getStyleClass().add("chevron");

        userBox.getStyleClass().add("user-box");
        userBox.setAlignment(Pos.CENTER_LEFT);
        userBox.getChildren().addAll(avatarLabel, userTextBox, chevron);
        return userBox;
    }

    /* ---------- Navigation horizontale + menus deroulants ---------- */

    private void refreshNavigation(Utilisateur user) {
        navBox.getChildren().clear();
        groupButtons.clear();
        if (user == null) {
            return;
        }

        Role role = roleOf(user);
        for (NavGroup group : NavigationMenuModel.groupsFor(role)) {
            Button btn = createGroupButton(group);
            groupButtons.put(group, btn);
            navBox.getChildren().add(btn);
        }

        highlightRoute(navigation.getCurrentRoute());
    }

    private Button createGroupButton(NavGroup group) {
        FontIcon icon = new FontIcon(group.icon());
        icon.getStyleClass().add("top-nav-icon");

        Label label = new Label(group.label());
        label.getStyleClass().add("top-nav-label");
        label.setVisible(!compactNav);
        label.setManaged(!compactNav);

        HBox content = new HBox(7, icon, label);
        content.setAlignment(Pos.CENTER_LEFT);

        if (group.badge() != null) {
            Label badge = new Label();
            badge.getStyleClass().add("nav-badge");
            bindBadge(badge, group.badge());
            content.getChildren().add(badge);
        }

        if (group.isDropdown()) {
            FontIcon arrow = new FontIcon("fth-chevron-down");
            arrow.getStyleClass().add("top-nav-caret");
            content.getChildren().add(arrow);
        }

        Button button = new Button();
        button.getStyleClass().add("top-nav-item");
        button.setGraphic(content);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setTooltip(new Tooltip(group.label()));
        button.setUserData(label);

        if (group.isDropdown()) {
            button.setOnAction(e -> toggleDropdown(group, button));
        } else {
            button.setOnAction(e -> {
                closeActiveDropdown();
                if (group.directRoute() != null) {
                    navigation.navigateTo(group.directRoute());
                }
            });
        }

        return button;
    }

    private void toggleDropdown(NavGroup group, Button anchor) {
        if (openDropdown != null && openDropdown.isShowing() && openDropdownButton == anchor) {
            closeActiveDropdown();
            return;
        }

        closeActiveDropdown();

        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().addAll("pylo-menu", "nav-dropdown");

        Route current = navigation.getCurrentRoute();
        for (SubItem sub : group.children()) {
            FontIcon subIcon = new FontIcon(sub.icon());
            subIcon.getStyleClass().add("dropdown-item-icon");

            Label titleLbl = new Label(sub.label());
            titleLbl.getStyleClass().add("dropdown-item-title");

            Label descLbl = new Label(sub.description());
            descLbl.getStyleClass().add("dropdown-item-desc");

            VBox texts = new VBox(1, titleLbl, descLbl);
            texts.setAlignment(Pos.CENTER_LEFT);

            HBox row = new HBox(10, subIcon, texts);
            row.setAlignment(Pos.CENTER_LEFT);

            if (sub.badge() != null) {
                Region push = new Region();
                HBox.setHgrow(push, Priority.ALWAYS);
                Label badge = new Label();
                badge.getStyleClass().add("nav-badge");
                bindBadge(badge, sub.badge());
                row.getChildren().addAll(push, badge);
            }

            MenuItem item = new MenuItem();
            item.setGraphic(row);
            item.getStyleClass().add("dropdown-menu-item");

            boolean isActive = sub.route() != null && sub.route() == current;
            if (isActive) {
                item.getStyleClass().add("active");
            }

            if (sub.route() == null) {
                item.setDisable(true);
            } else {
                item.setOnAction(e -> navigation.navigateTo(sub.route()));
            }

            menu.getItems().add(item);
        }

        menu.setOnHidden(e -> {
            toggleClass(anchor, "open", false);
            if (openDropdown == menu) {
                openDropdown = null;
                openDropdownButton = null;
            }
        });

        openDropdown = menu;
        openDropdownButton = anchor;
        toggleClass(anchor, "open", true);
        menu.show(anchor, Side.BOTTOM, 0, 6);
    }

    private void closeActiveDropdown() {
        if (openDropdown != null && openDropdown.isShowing()) {
            openDropdown.hide();
        }
        if (openDropdownButton != null) {
            toggleClass(openDropdownButton, "open", false);
        }
        openDropdown = null;
        openDropdownButton = null;
    }

    private void highlightRoute(Route activeRoute) {
        groupButtons.forEach((group, button) ->
                toggleClass(button, "active", group.containsRoute(activeRoute)));
        toggleClass(bellButton, "active", activeRoute == Route.NOTIFICATIONS);
    }

    /* ---------- Menu profil ---------- */

    private void rebuildUserMenu() {
        userMenu.getItems().clear();
        Utilisateur currentUser = session.getCurrentUser();
        Role activeRole = currentUser != null ? roleOf(currentUser) : null;

        if (activeRole != null) {
            MenuItem space = new MenuItem("Espace " + activeRole.getLabel());
            FontIcon check = new FontIcon("fth-check");
            check.getStyleClass().add("menu-check-icon");
            space.setGraphic(check);
            space.getStyleClass().add("active");
            space.setDisable(true);
            userMenu.getItems().add(space);
        }

        userMenu.getItems().add(new SeparatorMenuItem());

        FontIcon logoutIcon = new FontIcon("fth-log-out");
        logoutIcon.getStyleClass().add("menu-logout-icon");
        MenuItem logout = new MenuItem("Se deconnecter", logoutIcon);
        logout.getStyleClass().add("menu-item-danger");
        logout.setOnAction(e -> {
            if (onLogout != null) {
                onLogout.run();
            } else {
                Platform.exit();
            }
        });
        userMenu.getItems().add(logout);
    }

    /* ---------- Badges & Utilitaires ---------- */

    private void bindBadge(Label badge, Object value) {
        if (value instanceof ObservableValue<?> obs) {
            updateBadge(badge, obs.getValue());
            obs.addListener((o, oldVal, newVal) -> updateBadge(badge, newVal));
        } else {
            updateBadge(badge, value);
        }
    }

    private void updateBadge(Label badge, Object value) {
        if (value == null) {
            badge.setVisible(false);
            badge.setManaged(false);
            return;
        }
        if (value instanceof Number n) {
            int count = n.intValue();
            badge.setText(count > 99 ? "99+" : String.valueOf(count));
            badge.setVisible(count > 0);
            badge.setManaged(count > 0);
            return;
        }
        String text = value.toString().trim();
        boolean show = !text.isEmpty() && !text.equals("0");
        badge.setText(text);
        badge.setVisible(show);
        badge.setManaged(show);
    }

    private void showUser(Utilisateur user) {
        if (user == null) {
            avatarLabel.setText("?");
            nameLabel.setText("Non connecte");
            roleLabel.setText("");
            return;
        }
        String prenom = user.getPrenom() != null ? user.getPrenom().trim() : "";
        String nom = user.getNom() != null ? user.getNom().trim() : "";
        String i1 = prenom.isEmpty() ? "" : prenom.substring(0, 1);
        String i2 = nom.isEmpty() ? "" : nom.substring(0, 1);
        String initials = (i1 + i2).toUpperCase();

        avatarLabel.setText(initials.isEmpty() ? "U" : initials);
        nameLabel.setText((prenom + " " + nom).trim());
        roleLabel.setText(roleOf(user).getLabel());
    }

    private Role roleOf(Utilisateur user) {
        for (Role role : Role.values()) {
            if (role.matches(user)) {
                return role;
            }
        }
        throw new IllegalStateException("Utilisateur sans role reconnu.");
    }

    private void applyResponsive(double width) {
        boolean showUserTexts = width >= COMPACT_USER_WIDTH;
        userTextBox.setVisible(showUserTexts);
        userTextBox.setManaged(showUserTexts);
        searchBox.setPrefWidth(showUserTexts ? 260 : 165);

        boolean shouldCompactNav = width < COMPACT_NAV_WIDTH;
        if (shouldCompactNav != compactNav) {
            compactNav = shouldCompactNav;
            groupButtons.values().forEach(btn -> {
                if (btn.getUserData() instanceof Label label) {
                    label.setVisible(!compactNav);
                    label.setManaged(!compactNav);
                }
            });
        }
    }

    private void toggleClass(Node node, String styleClass, boolean enabled) {
        if (enabled) {
            if (!node.getStyleClass().contains(styleClass)) {
                node.getStyleClass().add(styleClass);
            }
        } else {
            node.getStyleClass().remove(styleClass);
        }
    }
}
