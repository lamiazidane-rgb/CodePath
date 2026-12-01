package com.pylo.view.pages.teacher.common;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.Effect;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Fenêtre modale transparente : seul le formulaire est visible, centré.
 * La page reste derrière (floue, légèrement assombrie). Aucun cadre ni fond gris.
 */
public final class FormDialog {

    /** Assombrissement de la page derrière (0 = aucun, 0.5 = fort). */
    private static final double DIM = 0.35;
    /** Flou de la page derrière (0 = aucun). */
    private static final double BLUR_RADIUS = 8;

    private static final Duration IN = Duration.millis(220);
    private static final Duration OUT = Duration.millis(160);
    private static final String TRANSPARENT = "-fx-background: transparent; -fx-background-color: transparent;";

    private final Window owner;
    private final Parent ownerRoot;
    private final Effect previousEffect;
    private final GaussianBlur blur = new GaussianBlur(0);
    private final Stage stage = new Stage(StageStyle.TRANSPARENT);
    private final StackPane root = new StackPane();
    private final StackPane holder = new StackPane();
    private final ScrollPane scroller = new ScrollPane(holder);
    private final ChangeListener<Number> boundsSync = (o, a, b) -> syncBounds();
    private Timeline anim;
    private boolean closing;

    public static FormDialog show(Node ownerNode, Region form, double maxWidth) {
        FormDialog dialog = new FormDialog(ownerNode, form, maxWidth);
        dialog.open();
        return dialog;
    }

    private FormDialog(Node ownerNode, Region form, double maxWidth) {
        Scene ownerScene = ownerNode.getScene();
        owner = ownerScene.getWindow();
        ownerRoot = ownerScene.getRoot();
        previousEffect = ownerRoot.getEffect();

        applySize(form, maxWidth);
        holder.setAlignment(Pos.CENTER);
        holder.setPadding(new Insets(36, 16, 36, 16));
        holder.setStyle(TRANSPARENT);
        holder.getChildren().setAll(form);

        scroller.setFitToWidth(true);
        scroller.setFitToHeight(true);
        scroller.setPannable(false);
        scroller.setFocusTraversable(false);
        scroller.setPadding(Insets.EMPTY);
        scroller.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroller.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroller.setStyle(TRANSPARENT + " -fx-border-color: transparent; -fx-border-width: 0;");

        root.getStyleClass().add("cr-vars");
        root.setStyle("-fx-background-color: rgba(20, 22, 30, " + DIM + ");");
        root.getChildren().add(scroller);

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().addAll(ownerScene.getStylesheets());

        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setScene(scene);
    }

    private static void applySize(Region form, double maxWidth) {
        form.setMaxWidth(maxWidth);
        form.setMaxHeight(Region.USE_PREF_SIZE);
    }

    /** Remplace le contenu sans fermer la fenêtre. */
    public void swap(Region form, double maxWidth) {
        applySize(form, maxWidth);
        holder.getChildren().setAll(form);
    }

    /** Supprime le gris du viewport interne du ScrollPane (créé après le premier rendu). */
    private void clearViewportBackground() {
        for (Node n : scroller.lookupAll(".viewport")) {
            n.setStyle("-fx-background-color: transparent;");
        }
        for (Node n : scroller.lookupAll(".corner")) {
            n.setStyle("-fx-background-color: transparent;");
        }
    }

    private void open() {
        syncBounds();
        owner.xProperty().addListener(boundsSync);
        owner.yProperty().addListener(boundsSync);
        owner.widthProperty().addListener(boundsSync);
        owner.heightProperty().addListener(boundsSync);

        root.setOpacity(0);
        holder.setTranslateY(18);
        holder.setScaleX(0.97);
        holder.setScaleY(0.97);
        ownerRoot.setEffect(BLUR_RADIUS > 0 ? blur : previousEffect);

        stage.show();
        root.applyCss();
        root.layout();
        clearViewportBackground();
        play(true, null);
    }

    public void close() {
        if (closing) {
            return;
        }
        closing = true;
        play(false, () -> {
            owner.xProperty().removeListener(boundsSync);
            owner.yProperty().removeListener(boundsSync);
            owner.widthProperty().removeListener(boundsSync);
            owner.heightProperty().removeListener(boundsSync);
            ownerRoot.setEffect(previousEffect);
            stage.close();
        });
    }

    private void syncBounds() {
        Scene s = owner.getScene();
        if (s == null) {
            return;
        }
        stage.setX(owner.getX() + s.getX());
        stage.setY(owner.getY() + s.getY());