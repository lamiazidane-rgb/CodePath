package com.pylo.navigation;

import com.pylo.service.SessionService;
import com.pylo.view.pages.PlaceholderPage;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;

/** Remplace UNIQUEMENT le contenu de la zone centrale. */
public final class NavigationService {

    private static final NavigationService INSTANCE = new NavigationService();

    private final ObjectProperty<Route> currentRoute = new SimpleObjectProperty<>();
    private final Deque<Route> history = new ArrayDeque<>();
    private Role currentRole;
    private Pane contentHost;

    private NavigationService() {}

    public static NavigationService getInstance() { return INSTANCE; }

    /** Appele par chaque nouveau MainLayout : la zone change, la page doit etre reconstruite. */
    public void setContentHost(Pane contentHost) {
        this.contentHost = contentHost;
        this.currentRole = null;
        this.currentRoute.set(null);
        this.history.clear();
    }

    public ReadOnlyObjectProperty<Route> currentRouteProperty() { return currentRoute; }

    public Route getCurrentRoute() { return currentRoute.get(); }

    public void navigateTo(Route route) {
        navigateTo(route, null);
    }

    /** Navigue vers une route avec une fabrique de page contextualisee. */
    public void navigateTo(Route route, Supplier<? extends Node> pageFactory) {
        if (contentHost == null) {
            throw new IllegalStateException("La zone centrale n'est pas initialisee.");
        }
        Role role = roleOf(SessionService.getInstance().getCurrentUser());
        // On recharge si la route OU le role a change
        if (pageFactory == null && route == currentRoute.get() && role == currentRole) {
            return;
        }
        Route previous = currentRoute.get();
        if (previous != null && previous != route) {
            history.push(previous);
        }
        show(route, role, pageFactory);
    }

    /** Retourne a la page precedente, ou au tableau de bord par defaut. */
    public void goBack() {
        Route target = Route.DASHBOARD;
        while (!history.isEmpty()) {
            Route candidate = history.pop();
            if (candidate != null && candidate != currentRoute.get()) {
                target = candidate;
                break;
            }
        }
        if (contentHost == null) {
            return;
        }
        Role role = roleOf(SessionService.getInstance().getCurrentUser());
        show(target, role, null);
    }

    /** Reconstruit la page courante (utile quand ses donnees selectionnees changent). */
    public void refresh() {
        if (contentHost == null || currentRoute.get() == null) {
            return;
        }
        Role role = roleOf(SessionService.getInstance().getCurrentUser());
        show(currentRoute.get(), role, null);
    }

    private void show(Route route, Role role, Supplier<? extends Node> pageFactory) {
        Node page = createPage(route, role, pageFactory);
        if (page instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            region.setMaxHeight(Double.MAX_VALUE);
        }
        contentHost.getChildren().setAll(page);
        currentRole = role;
        currentRoute.set(route);
    }

    private Node createPage(Route route, Role role, Supplier<? extends Node> pageFactory) {
        Supplier<? extends Node> factory = PageRegistry.find(route, role);
        if (factory == null) {
            return new PlaceholderPage(route.getTitle());
        }
        return pageFactory != null ? pageFactory.get() : factory.get();
    }

    private Role roleOf(com.pylo.domain.user.Utilisateur user) {
        for (Role role : Role.values()) {
            if (role.matches(user)) {
                return role;
            }
        }
        throw new IllegalStateException("Utilisateur sans role reconnu.");
    }
}
