package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.javafx.FontIcon;

public final class LearnerPageChrome {

    private LearnerPageChrome() {}

    public static HBox backRow() {
        Button back = new Button("Retour");
        back.getStyleClass().add("back-button");
        back.setGraphic(new FontIcon("fth-arrow-left"));
        back.setOnAction(e -> NavigationService.getInstance().goBack());
        HBox row = new HBox(back);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("page-back-row");
        return row;
    }
}
