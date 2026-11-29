package com.pylo.view;

import com.pylo.domain.user.Utilisateur;
import com.pylo.navigation.Role;
import com.pylo.service.SessionService;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.time.Year;

/** Footer fixe, sobre et discret en bas de PYLO. */
public class Footer extends HBox {

    private final SessionService session = SessionService.getInstance();
    private final Label subtitleLabel = new Label();

    public Footer() {
        super(10);
        getStyleClass().add("app-footer");
        setAlignment(Pos.CENTER_LEFT);
        setMinHeight(34);
        setPrefHeight(34);
        setMaxHeight(34);

        Label brand = new Label("PYLO");
        brand.getStyleClass().add("footer-brand");

        Label sep = new Label("—");
        sep.getStyleClass().add("footer-muted");

        subtitleLabel.getStyleClass().add("footer-muted");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label version = new Label("v1.0");
        version.getStyleClass().add("footer-version");

        Label copyright = new Label("© " + Year.now().getValue() + " PYLO");
        copyright.getStyleClass().add("footer-muted");

        getChildren().addAll(brand, sep, subtitleLabel, spacer, version, copyright);

        refresh(session.getCurrentUser());
        session.currentUserProperty().addListener((obs, oldU, user) -> refresh(user));
    }

    private void refresh(Utilisateur user) {
        if (user == null) {
            subtitleLabel.setText("Plateforme pédagogique");
            return;
        }
        for (Role role : Role.values()) {
            if (role.matches(user)) {
                subtitleLabel.setText(role.getSubtitle());
                return;
            }
        }
        subtitleLabel.setText("Plateforme pédagogique");
    }
}