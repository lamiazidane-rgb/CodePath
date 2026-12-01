package com.pylo.view;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Layout principal PYLO :
 * - Topbar principale (#20232C)
 * - Barre contextuelle (#FFFFFF)
 * - Zone centrale libre
 * - Footer fixe et discret (#FFFFFF)
 */
public class MainLayout extends BorderPane {

    private final StackPane contentHost = new StackPane();
    private final Topbar topbar;
    private final ContextBar contextBar;
    private final Footer footer;
    private final VBox header;
    private final ScrollPane scroll;

    public MainLayout() {
        this(null);
    }

    /** @param onLogout action de déconnexion affichée dans le menu utilisateur */
    public MainLayout(Runnable onLogout) {
        getStyleClass().add("app-root");

        this.topbar = new Topbar(onLogout);
        this.contextBar = new ContextBar();
        this.footer = new Footer();

        this.header = new VBox(topbar, contextBar);
        header.getStyleClass().add("app-header");

        contentHost.getStyleClass().add("content-host");
<<<<<<< HEAD
        this.scroll = new ScrollPane(contentHost);
=======
        contentHost.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        ScrollPane scroll = new ScrollPane(contentHost);
>>>>>>> origin/main
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("content-scroll");

        setTop(header);
        setCenter(scroll);
        setBottom(footer);

        // Raccourci global ⌘K / Ctrl+K vers la recherche
        sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) {
                KeyCombination shortcut = new KeyCodeCombination(KeyCode.K, KeyCombination.SHORTCUT_DOWN);
                scene.getAccelerators().put(shortcut, topbar::focusSearch);
            }
        });

        NavigationService navigation = NavigationService.getInstance();
        navigation.currentRouteProperty().addListener((obs, oldRoute, route) -> {
            applyFocusMode(route);
            scroll.setVvalue(0);
            scroll.setHvalue(0);
        });
        navigation.setContentHost(contentHost);
        applyFocusMode(navigation.getCurrentRoute());
        navigation.navigateTo(Route.DASHBOARD);
    }

    private void applyFocusMode(Route route) {
        boolean focused = route == Route.ASSESSMENT_TEST || route == Route.ASSESSMENT_RESULT;
        header.setVisible(!focused);
        header.setManaged(!focused);
        footer.setVisible(!focused);
        footer.setManaged(!focused);
        if (focused) {
            if (!contentHost.getStyleClass().contains("content-host-focus")) {
                contentHost.getStyleClass().add("content-host-focus");
            }
        } else {
            contentHost.getStyleClass().remove("content-host-focus");
        }
    }

    public Topbar getTopbar() {
        return topbar;
    }

    public ContextBar getContextBar() {
        return contextBar;
    }

    public Footer getFooter() {
        return footer;
    }
}