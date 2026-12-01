package com.pylo.view.pages.teacher.common;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.Effect;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.URL;

/**
 * Base des pages de gestion de l'espace enseignant, avec des formulaires affichés en superposition
 * modale sans remplacer la vue courante.
 * Les sous-classes appellent {@link #showList()} à la fin de leur constructeur.
 */
public abstract class TeacherPage extends VBox {

    private final StackPane contentHost = new StackPane();
    private Node pageContent;
    private StackPane modalOverlay;
    private ScrollPane modalScroll;
    private boolean contentWasDisabled;
    private Effect contentEffect;

    protected TeacherPage() {
        super(18);
        getStyleClass().addAll("page", "t-page");
        setFillWidth(true);
        setMaxWidth(Double.MAX_VALUE);
        setMaxHeight(Double.MAX_VALUE);
        contentHost.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        getChildren().setAll(contentHost);
        VBox.setVgrow(contentHost, Priority.ALWAYS);
        URL css = TeacherPage.class.getResource("/css/pages/teacher.css");
        if (css != null && !getStylesheets().contains(css.toExternalForm())) {
            getStylesheets().add(css.toExternalForm());
        }
    }

    /** Construit la liste ; {@code message} est la zone de retour (succès / erreur) à placer dans la page. */
    protected abstract Node buildList(Label message);

    protected final void showList() {
        showList(null, false);
    }

    /** Reconstruit la liste (données à jour) puis affiche un message de retour. */
    protected final void showList(String text, boolean error) {
        Label message = TeacherUi.messageLabel();
        showPage(buildList(message));
        if (text != null) {
            TeacherUi.show(message, text, error);
        }
    }

    /** Remplace la vue courante, par exemple pour afficher un détail ou un aperçu. */
    protected final void showView(Node view) {
        showPage(view);
    }

    protected final void showModal(Node content) {
        if (content == null) {
            throw new IllegalArgumentException("Le contenu de la fenêtre modale est obligatoire.");
        }
        if (modalScroll != null) {
            modalScroll.setContent(content);
            return;
        }
        if (pageContent == null) {
            throw new IllegalStateException("La page doit être affichée avant d'ouvrir une fenêtre modale.");
        }

        contentEffect = pageContent.getEffect();
        contentWasDisabled = pageContent.isDisable();
        pageContent.setEffect(new GaussianBlur(9));
        pageContent.setDisable(true);

        modalScroll = new ScrollPane(content);
        modalScroll.getStyleClass().add("t-modal-scroll");
        modalScroll.setFitToWidth(true);
        modalScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        modalScroll.setPrefViewportWidth(960);
        modalScroll.setPrefViewportHeight(720);

        StackPane modalCard = new StackPane(modalScroll);
        modalCard.getStyleClass().add("t-modal-card");
        modalCard.setMaxSize(1120, 820);

        modalOverlay = new StackPane(modalCard);
        modalOverlay.getStyleClass().add("t-modal-overlay");
        modalOverlay.setAlignment(Pos.CENTER);
        modalOverlay.setPadding(new Insets(24));
        modalOverlay.setPickOnBounds(true);
        modalOverlay.setFocusTraversable(true);
        modalOverlay.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                closeModal();
                event.consume();
            }
        });
        contentHost.getChildren().add(modalOverlay);
        modalOverlay.requestFocus();
    }

    protected final void closeModal() {
        if (modalOverlay == null) {
            return;
        }
        pageContent.setEffect(contentEffect);
        pageContent.setDisable(contentWasDisabled);
        contentHost.getChildren().remove(modalOverlay);
        modalOverlay = null;
        modalScroll = null;
        contentEffect = null;
    }

    protected final boolean isModalOpen() {
        return modalOverlay != null;
    }

    private void showPage(Node content) {
        closeModal();
        pageContent = content;
        contentHost.getChildren().setAll(content);
    }
}
