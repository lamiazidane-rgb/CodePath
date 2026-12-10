package com.pylo.view.pages.admin;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

/**
 * Petite fabrique d'icônes pour l'espace administrateur.
 * Les tracés sont dessinés en SVG : aucune police d'icônes n'est requise.
 * La couleur est pilotée par la feuille css/pages/admin.css (classes admin-icon-*).
 */
final class AdminIcons {

    static final String USERS = "M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8 M23 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75";

    static final String GRADUATION = "M22 10 12 5 2 10l10 5 10-5z M6 12.6V17c0 1.1 2.7 2 6 2s6-.9 6-2v-4.4";

    static final String BOOK_OPEN = "M2 4h6a4 4 0 0 1 4 4v13a3 3 0 0 0-3-3H2z M22 4h-6a4 4 0 0 0-4 4v13a3 3 0 0 1 3-3h7z";

    static final String ALERT = "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20 M12 8v5 M12 16.4v.2";

    static final String BELL = "M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9 M13.7 21a2 2 0 0 1-3.4 0";

    static final String PLUS = "M12 5v14 M5 12h14";

    static final String USER_PLUS = "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8 M19 8v6 M22 11h-6";

    static final String SHIELD = "M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z M8.6 11.6l2.4 2.4 4.4-4.4";

    static final String SLIDERS = "M4 21v-7 M4 10V3 M12 21v-9 M12 8V3 M20 21v-5 M20 12V3 M1 14h6 M9 8h6 M17 16h6";

    static final String CHECK_CIRCLE = "M22 11.1V12a10 10 0 1 1-5.9-9.1 M9 11l3 3 9-9";

    static final String SEARCH = "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16 M21 21l-4.3-4.3";

    private AdminIcons() {}

    /**
     * Construit une icône de la taille demandée.
     *
     * @param svgContent        tracé SVG (viewBox 24x24)
     * @param size              taille finale en pixels
     * @param extraStyleClasses classes CSS optionnelles (ex : admin-icon-violet)
     */
    static Node of(String svgContent, double size, String... extraStyleClasses) {
        SVGPath path = new SVGPath();
        path.setContent(svgContent);
        path.setFill(Color.TRANSPARENT);
        path.getStyleClass().add("admin-icon");
        path.getStyleClass().addAll(extraStyleClasses);

        double scale = size / 24.0;
        path.setScaleX(scale);
        path.setScaleY(scale);

        StackPane box = new StackPane(new Group(path));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        return box;
    }
}
