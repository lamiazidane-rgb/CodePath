package com.pylo.view.pages.admin;

import com.pylo.service.SessionService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Tableau de bord initial de l'administrateur, en attendant les modules de gestion dédiés. */
public final class AdminDashboardPage extends VBox {

    public AdminDashboardPage() {
        setAlignment(Pos.TOP_LEFT);
        setSpacing(12);
        setPadding(new Insets(32));
        getStyleClass().add("admin-dashboard");

        Label title = new Label("Espace administrateur");
        title.getStyleClass().add("page-title");
        Label welcome = new Label("Bienvenue " + SessionService.getInstance().getCurrentUser().getPrenom() + ".");
        welcome.getStyleClass().add("card-text");
        Label description = new Label("La gestion des utilisateurs et des paramètres sera accessible depuis la navigation.");
        description.getStyleClass().add("card-text");
        getChildren().addAll(title, welcome, description);
    }
}
