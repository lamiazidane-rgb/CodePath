package com.pylo.service;

import com.pylo.domain.user.Utilisateur;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/** Session courante : utilisateur connecte et notifications apprenant. */
public final class SessionService {

    private static final SessionService INSTANCE = new SessionService();
    private final ObjectProperty<Utilisateur> currentUser = new SimpleObjectProperty<>();
    private final IntegerProperty unreadNotifications = new SimpleIntegerProperty(0);
    private final ObservableList<LearnerNotification> notifications = FXCollections.observableArrayList();

    private SessionService() {
        seedNotifications();
    }

    public static SessionService getInstance() { return INSTANCE; }

    public ObjectProperty<Utilisateur> currentUserProperty() { return currentUser; }

    public Utilisateur getCurrentUser() { return currentUser.get(); }

    public IntegerProperty unreadNotificationsProperty() { return unreadNotifications; }

    public ObservableList<LearnerNotification> getNotifications() { return notifications; }

    /** Connecte un utilisateur precis (conserve pour les redirections par role). */
    public void signIn(Utilisateur user) {
        currentUser.set(Objects.requireNonNull(user, "L'utilisateur connecte est obligatoire."));
    }

    /** Deconnecte l'utilisateur courant et retourne a l'ecran visiteur. */
    public void signOut() {
        currentUser.set(null);
    }

    public void markNotificationsRead() {
        List<LearnerNotification> updated = new ArrayList<>();
        for (LearnerNotification n : notifications) {
            updated.add(n.read() ? n : n.withRead(true));
        }
        notifications.setAll(updated);
        unreadNotifications.set(0);
    }

    private void seedNotifications() {
        LocalDateTime now = LocalDateTime.now();
        notifications.setAll(
                new LearnerNotification("Nouveau seuil debloque",
                        "Station 03 : Boucles - le portillon est ouvert (seuil 14/20).",
                        "fth-unlock", now.minusMinutes(25), false),
                new LearnerNotification("Objets a recuperer",
                        "2 objets trouves a recuperer sur ton parcours.",
                        "fth-search", now.minusHours(2), false),
                new LearnerNotification("Rappel de periode",
                        "Fin de la periode de formation dans 15 jours pour la Station 03.",
                        "fth-calendar", now.minusHours(5), false)
        );
        unreadNotifications.set((int) notifications.stream().filter(n -> !n.read()).count());
    }
}
