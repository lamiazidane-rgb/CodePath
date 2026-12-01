package com.pylo.service;

import com.pylo.domain.user.Utilisateur;
import java.util.Objects;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;

/** Session courante : utilisateur connecté (observable) et compteur de notifications. */
public final class SessionService {

    private static final SessionService INSTANCE = new SessionService();
    private final ObjectProperty<Utilisateur> currentUser = new SimpleObjectProperty<>();
    private final IntegerProperty unreadNotifications = new SimpleIntegerProperty(0);

    private SessionService() {}

    public static SessionService getInstance() { return INSTANCE; }

    public ObjectProperty<Utilisateur> currentUserProperty() { return currentUser; }

    public Utilisateur getCurrentUser() { return currentUser.get(); }

    public IntegerProperty unreadNotificationsProperty() { return unreadNotifications; }

    /** Connecte un utilisateur précis (conservé pour les redirections par rôle). */
    public void signIn(Utilisateur user) {
        currentUser.set(Objects.requireNonNull(user, "L'utilisateur connecté est obligatoire."));
    }

    /** Déconnecte l'utilisateur courant et retourne à l'écran visiteur. */
    public void signOut() {
        currentUser.set(null);
    }

}