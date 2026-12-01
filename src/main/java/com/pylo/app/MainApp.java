package com.pylo.app;

import com.pylo.service.AuthService;
import com.pylo.service.SessionService;
import com.pylo.view.MainLayout;
import com.pylo.view.pages.visitor.AuthPage;
import com.pylo.view.pages.visitor.HomePage;
import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;

/** Point d'entrée : accueil visiteur, authentification, puis espace du rôle connecté. */
public class MainApp extends Application {

    private static final String[] STYLES = {
            "/css/theme.css", "/css/layout.css", "/css/components.css",
            "/css/pages/teacher.css"
    };

    private final AuthService auth = AuthService.getInstance();
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        showHome();

        stage.setTitle("PYLO — Apprendre à programmer, étape par étape");
        stage.setMinWidth(760);
        stage.setMinHeight(620);
        stage.setMaximized(true);
        stage.show();
    }

    /* ------------------------------ écrans visiteur ------------------------------ */

    private void showHome() {
        setScene(new HomePage(this::showLogin, this::showRegister));
    }

    /** Ouvre le formulaire de connexion sans créer de session implicite. */
    private void showLogin() {
        AuthPage page = AuthPage.login(
                (name, email, password, role) -> complete(auth.login(email, password)),
                this::showRegister,
                this::showHome
        );
        setScene(page);
    }

    private void showRegister() {
        AuthPage page = AuthPage.register(
                (name, email, password, role) -> complete(auth.register(name, email, password, role)),
                this::showLogin,
                this::showHome
        );
        setScene(page);
    }

    /** Relaye le message d'erreur éventuel, puis ouvre l'espace du rôle si tout est valide. */
    private String complete(String error) {
        if (error == null) {
            enterApp();
        }
        return error;
    }

    /* ------------------------------ espace connecté ------------------------------ */

    /** Ouvre le MainLayout (qui navigue automatiquement vers Route.DASHBOARD). */
    private void showApp() {
        if (SessionService.getInstance().getCurrentUser() == null) {
            showLogin();
            return;
        }
        setScene(new MainLayout(this::showHome));
    }

    /** Connexion / inscription réussies : on ouvre directement le tableau de bord du rôle. */
    private void enterApp() {
        if (SessionService.getInstance().getCurrentUser() != null) {
            showApp();
        }
    }

    /* ------------------------------ utilitaires ------------------------------ */

    private void setScene(Parent root) {
        Scene scene = new Scene(root, 1280, 800);
        for (String style : STYLES) {
            URL url = MainApp.class.getResource(style);
            if (url != null) {
                scene.getStylesheets().add(url.toExternalForm());
            }
        }
        stage.setScene(scene);

        FadeTransition fade = new FadeTransition(Duration.millis(280), root);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.play();
    }

    public static void main(String[] args) {
        launch(args);
    }
}