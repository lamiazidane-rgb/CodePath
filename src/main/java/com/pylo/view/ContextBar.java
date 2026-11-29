package com.pylo.view;

import com.pylo.domain.user.Utilisateur;
import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Role;
import com.pylo.navigation.Route;
import com.pylo.service.SessionService;
import com.pylo.view.NavigationMenuModel.NavGroup;
import com.pylo.view.NavigationMenuModel.SubItem;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Deuxième barre horizontale PYLO (#FFFFFF) :
 * Affiche automatiquement le fil d'Ariane et les onglets contextuels du groupe actif
 * (ex: Teaching -> Courses / Levels / Exercises).
 */
public class ContextBar extends HBox {

    public record ContextTab(
            String id,
            String label,
            String iconLiteral,
            String badgeText,
            Runnable onSelect
    ) {
        public ContextTab(String id, String label, String iconLiteral, Runnable onSelect) {
            this(id, label, iconLiteral, null, onSelect);
        }
    }

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.FRENCH);
    private static final double HIDE_DATE_BELOW = 920;

    private final NavigationService navigation = NavigationService.getInstance();
    private final SessionService session = SessionService.getInstance();

    private final Map<Route, Supplier<List<ContextTab>>> customTabProviders = new EnumMap<>(Route.class);
    private final Map<String, Button> tabButtons = new LinkedHashMap<>();

    private final Label groupTag = new Label();
    private final Label pageTitleLabel = new Label();
    private final Label pageBadgeLabel = new Label();
    private final Region leftDivider = new Region();
    private final HBox tabsBox = new HBox(4);
    private final HBox rightActionSlot = new HBox(8);
    private final Region rightDivider = new Region();
    private final HBox dateChip = new HBox(6);
    private final Label dateLabel = new Label();

    private Timeline clock;

    public ContextBar() {
        super(12);
        getStyleClass().add("context-bar");
        setAlignment(Pos.CENTER_LEFT);
        setMinHeight(46);
        setPrefHeight(46);
        setMaxHeight(46);

        leftDivider.getStyleClass().add("context-divider");
        leftDivider.setVisible(false);
        leftDivider.setManaged(false);

        tabsBox.getStyleClass().add("context-tabs");
        tabsBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        rightActionSlot.setAlignment(Pos.CENTER_RIGHT);

        rightDivider.getStyleClass().add("context-divider");
        rightDivider.setVisible(false);
        rightDivider.setManaged(false);

        getChildren().addAll(
                buildBreadcrumb(),
                leftDivider,
                tabsBox,
                spacer,
                rightActionSlot,
                rightDivider,
                buildDateChip()
        );

        customTabProviders.put(Route.DASHBOARD, () -> List.of(
                new ContextTab("overview", "Overview", "fth-grid", null),
                new ContextTab("activity", "Activity", "fth-activity", null),
                new ContextTab("upcoming", "Upcoming", "fth-clock", null)
        ));

        startClock();
        updateForRoute(navigation.getCurrentRoute(), session.getCurrentUser());

        navigation.currentRouteProperty().addListener((obs, oldR, route) ->
                updateForRoute(route, session.getCurrentUser()));
        session.currentUserProperty().addListener((obs, oldU, user) ->
                updateForRoute(navigation.getCurrentRoute(), user));

        widthProperty().addListener((obs, oldW, newW) -> {
            boolean show = newW.doubleValue() >= HIDE_DATE_BELOW;
            dateChip.setVisible(show);
            dateChip.setManaged(show);
            updateRightDivider();
        });
    }

    /* ---------- API publique ---------- */

    public void registerRouteTabs(Route route, Supplier<List<ContextTab>> provider) {
        customTabProviders.put(route, provider);
        if (navigation.getCurrentRoute() == route) {
            setTabs(provider.get(), null);
        }
    }

    public void setTabs(List<ContextTab> tabs, String activeId) {
        tabsBox.getChildren().clear();
        tabButtons.clear();

        boolean hasTabs = tabs != null && !tabs.isEmpty();
        leftDivider.setVisible(hasTabs);
        leftDivider.setManaged(hasTabs);
        tabsBox.setVisible(hasTabs);
        tabsBox.setManaged(hasTabs);

        if (!hasTabs) {
            return;
        }

        for (int i = 0; i < tabs.size(); i++) {
            ContextTab tab = tabs.get(i);
            Button btn = buildTabButton(tab);
            tabButtons.put(tab.id(), btn);
            tabsBox.getChildren().add(btn);
        }

        String initialActive = (activeId != null && tabButtons.containsKey(activeId))
                ? activeId
                : tabs.get(0).id();
        setActiveTab(initialActive);
    }

    public void setActiveTab(String tabId) {
        tabButtons.forEach((id, btn) -> {
            if (id.equals(tabId)) {
                if (!btn.getStyleClass().contains("active")) {
                    btn.getStyleClass().add("active");
                }
            } else {
                btn.getStyleClass().remove("active");
            }
        });
    }

    public void setPageTitle(String title) {
        pageTitleLabel.setText(title != null ? title : "");
    }

    public void setPageBadge(String text) {
        boolean show = text != null && !text.isBlank();
        pageBadgeLabel.setText(show ? text : "");
        pageBadgeLabel.setVisible(show);
        pageBadgeLabel.setManaged(show);
    }

    public void setRightAction(Node... nodes) {
        rightActionSlot.getChildren().setAll(nodes);
        updateRightDivider();
    }

    public void clearRightAction() {
        rightActionSlot.getChildren().clear();
        updateRightDivider();
    }

    /* ---------- Construction ---------- */

    private HBox buildBreadcrumb() {
        groupTag.getStyleClass().add("context-space-tag");
        groupTag.setOnMouseClicked(e -> navigation.navigateTo(Route.DASHBOARD));

        Label slash = new Label("/");
        slash.getStyleClass().add("context-breadcrumb-sep");

        pageTitleLabel.getStyleClass().add("context-page-title");

        pageBadgeLabel.getStyleClass().add("context-page-badge");
        pageBadgeLabel.setVisible(false);
        pageBadgeLabel.setManaged(false);

        HBox box = new HBox(8, groupTag, slash, pageTitleLabel, pageBadgeLabel);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private Button buildTabButton(ContextTab tab) {
        HBox content = new HBox(6);
        content.setAlignment(Pos.CENTER_LEFT);

        if (tab.iconLiteral() != null && !tab.iconLiteral().isBlank()) {
            FontIcon icon = new FontIcon(tab.iconLiteral());
            icon.getStyleClass().add("context-tab-icon");
            content.getChildren().add(icon);
        }

        Label label = new Label(tab.label());
        label.getStyleClass().add("context-tab-label");
        content.getChildren().add(label);

        if (tab.badgeText() != null && !tab.badgeText().isBlank()) {
            Label badge = new Label(tab.badgeText());
            badge.getStyleClass().add("context-tab-badge");
            content.getChildren().add(badge);
        }

        Button button = new Button();
        button.getStyleClass().add("context-tab-btn");
        button.setGraphic(content);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setOnAction(e -> {
            setActiveTab(tab.id());
            if (tab.onSelect() != null) {
                tab.onSelect().run();
            }
        });
        return button;
    }

    private HBox buildDateChip() {
        FontIcon cal = new FontIcon("fth-calendar");
        cal.getStyleClass().add("date-icon");
        dateLabel.getStyleClass().add("date-text");

        dateChip.getStyleClass().add("date-chip");
        dateChip.setAlignment(Pos.CENTER);
        dateChip.getChildren().addAll(cal, dateLabel);
        return dateChip;
    }

    /* ---------- Synchronisation avec la route ---------- */

    private void updateForRoute(Route route, Utilisateur user) {
        clearRightAction();
        setPageBadge(null);

        if (user == null || route == null) {
            groupTag.setText("PYLO");
            pageTitleLabel.setText(route != null ? formatRouteName(route) : "");
            setTabs(List.of(), null);
            return;
        }

        Role role = roleOf(user);
        NavGroup group = NavigationMenuModel.findGroupForRoute(role, route);

        if (route == Route.NOTIFICATIONS) {
            groupTag.setText(role.getLabel());
            pageTitleLabel.setText("Notifications");
            setTabs(List.of(), null);
            return;
        }

        // Si des onglets personnalisés sont déclarés pour cette route
        Supplier<List<ContextTab>> custom = customTabProviders.get(route);
        if (custom != null) {
            groupTag.setText(role.getLabel());
            pageTitleLabel.setText(group != null ? group.label() : formatRouteName(route));
            setTabs(custom.get(), null);
            return;
        }

        // Si la route appartient à un groupe déroulant (ex: Teaching, My Learning...)
        if (group != null && group.isDropdown()) {
            groupTag.setText(group.label());
            String activeSubId = null;
            String activeSubLabel = formatRouteName(route);
            List<ContextTab> groupTabs = new ArrayList<>();

            for (SubItem sub : group.children()) {
                if (sub.route() == route) {
                    activeSubId = sub.id();
                    activeSubLabel = sub.label();
                }
                Route target = sub.route();
                groupTabs.add(new ContextTab(
                        sub.id(),
                        sub.label(),
                        sub.icon(),
                        () -> {
                            if (target != null) {
                                navigation.navigateTo(target);
                            }
                        }
                ));
            }
            pageTitleLabel.setText(activeSubLabel);
            setTabs(groupTabs, activeSubId);
            return;
        }

        // Page directe (ex: Learners)
        groupTag.setText(role.getLabel());
        pageTitleLabel.setText(group != null ? group.label() : formatRouteName(route));
        setTabs(List.of(), null);
    }

    private void updateRightDivider() {
        boolean show = !rightActionSlot.getChildren().isEmpty() && dateChip.isVisible();
        rightDivider.setVisible(show);
        rightDivider.setManaged(show);
    }

    private String formatRouteName(Route route) {
        String raw = route.name().replace('_', ' ').toLowerCase(Locale.FRENCH);
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private Role roleOf(Utilisateur user) {
        for (Role role : Role.values()) {
            if (role.matches(user)) {
                return role;
            }
        }
        throw new IllegalStateException("Utilisateur sans rôle reconnu.");
    }

    /* ---------- Horloge ---------- */

    private void startClock() {
        clock = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateClock()));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
        updateClock();

        sceneProperty().addListener((obs, was, scene) -> {
            if (scene == null) {
                clock.stop();
            } else {
                clock.play();
            }
        });
    }

    private void updateClock() {
        String text = LocalDateTime.now().format(DATE_FORMAT);
        dateLabel.setText(Character.toUpperCase(text.charAt(0)) + text.substring(1));
    }
}
