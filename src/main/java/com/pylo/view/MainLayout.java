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

    public MainLayout() {
        this(null);
    }

    /** @param onLogout action de déconnexion affichée dans le menu utilisateur */
    public MainLayout(Runnable onLogout) {
        getStyleClass().add("app-root");

        this.topbar = new Topbar(onLogout);
        this.contextBar = new ContextBar();
        this.footer = new Footer();

        VBox header = new VBox(topbar, contextBar);
        header.getStyleClass().add("app-header");

        contentHost.getStyleClass().add("content-host");
        contentHost.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        ScrollPane scroll = new ScrollPane(contentHost);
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
        navigation.setContentHost(contentHost);
        navigation.navigateTo(Route.DASHBOARD);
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