package com.pylo.view.pages.visitor;

import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.net.URL;

/**
 * Page d'authentification PYLO (split-screen violet / crème), fidèle au prototype HTML.
 *
 * <p>Le traitement reste délégué au {@link Handler} : il renvoie {@code null} en cas de
 * succès (l'appelant navigue alors vers l'espace du rôle) ou un message d'erreur affiché
 * dans la bannière. Le volet « mot de passe oublié » est géré localement.</p>
 *
 * <p>Image à fournir : {@code /com/pylo/view/images/auth/snake-logo.png}
 * (logo serpent, fond transparent).</p>
 */
public final class AuthPage extends ScrollPane {

    @FunctionalInterface
    public interface Handler {
        /** name = null en connexion ; role = "APPRENANT" en inscription. */
        String submit(String name, String email, String password, String role);
    }

    private static final String IMG = "/images/";
    private static final String CSS = "/css/pages/auth.css";
    private static final String EMAIL_REGEX = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";
    private static final double WIDE_FROM = 1024;

    private final boolean register;
    private final Handler handler;
    private final Runnable switchMode;
    private final Runnable goHome;

    private final TextField name = new TextField();
    private final TextField email = new TextField();
    private final PasswordField password = new PasswordField();
    private final TextField passwordText = new TextField();
    private final TextField forgotEmail = new TextField();

    private final Label banner = new Label();
    private final SimpleDoubleProperty snakeWidth = new SimpleDoubleProperty(224);

    private final GridPane split = new GridPane();
    private StackPane left;
    private StackPane right;
    private VBox mainView;
    private VBox forgotView;

    public static AuthPage login(Handler handler, Runnable toRegister, Runnable toHome) {
        return new AuthPage(false, handler, toRegister, toHome);
    }

    public static AuthPage register(Handler handler, Runnable toLogin, Runnable toHome) {
        return new AuthPage(true, handler, toLogin, toHome);
    }

    private AuthPage(boolean register, Handler handler, Runnable switchMode, Runnable goHome) {
        this.register = register;
        this.handler = handler;
        this.switchMode = switchMode;
        this.goHome = goHome;

        URL css = AuthPage.class.getResource(CSS);
        if (css != null) {
            getStylesheets().add(css.toExternalForm());
        }
        getStyleClass().add("au-scroll");
        setFitToWidth(true);
        setFitToHeight(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        left = leftPanel();
        right = rightPanel();
        split.getStyleClass().add("au-split");
        setContent(split);

        layoutSplit(true);
        widthProperty().addListener((o, a, b) -> layoutSplit(b.doubleValue() >= WIDE_FROM));
    }

    /* ================================================================ mise en page */

    private void layoutSplit(boolean wide) {
        split.getChildren().clear();
        split.getColumnConstraints().clear();
        split.getRowConstraints().clear();
        if (wide) {
            split.getColumnConstraints().addAll(col(50), col(50));
            RowConstraints row = new RowConstraints();
            row.setVgrow(Priority.ALWAYS);
            split.getRowConstraints().add(row);
            split.add(left, 0, 0);
            split.add(right, 1, 0);
        } else {
            split.getColumnConstraints().add(col(100));
            RowConstraints top = new RowConstraints();
            top.setMinHeight(290);
            RowConstraints bottom = new RowConstraints();
            bottom.setVgrow(Priority.ALWAYS);
            split.getRowConstraints().addAll(top, bottom);
            split.add(left, 0, 0);
            split.add(right, 0, 1);
        }
        snakeWidth.set(wide ? 224 : 160);
        left.getStyleClass().remove("au-left-narrow");
        right.getStyleClass().remove("au-right-narrow");
        if (!wide) {
            left.getStyleClass().add("au-left-narrow");
            right.getStyleClass().add("au-right-narrow");
        }
    }

    private static ColumnConstraints col(double percent) {
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(percent);
        c.setHgrow(Priority.ALWAYS);
        return c;
    }

    /* ================================================================ panneau gauche */

    private StackPane leftPanel() {
        Button back = button("\u2190  Accueil", goHome, "au-back");
        lift(back, -1);
        StackPane.setAlignment(back, Pos.TOP_LEFT);
        StackPane.setMargin(back, new Insets(24, 0, 0, 24));

        Node snake = img("snake-logo.png", snakeWidth, 240.0 / 220);

        Label py = lbl("PY", "au-wordmark");
        Label lo = lbl("LO", "au-wordmark", "au-wordmark-accent");
        Region dot = new Region();
        dot.getStyleClass().add("au-wordmark-dot");
        dot.setMinSize(12, 12);
        dot.setPrefSize(12, 12);
        dot.setMaxSize(12, 12);
        HBox.setMargin(dot, new Insets(0, 0, 0, 6));
        HBox wordmark = new HBox(0, py, lo, dot);
        wordmark.setAlignment(Pos.BASELINE_CENTER);

        Label tag = lbl("PYTHON ACADEMY", "au-tag");

        VBox brand = new VBox(12, snake, wordmark, tag);
        brand.setAlignment(Pos.CENTER);
        VBox.setMargin(tag, new Insets(0, 0, 0, 0));

        StackPane panel = new StackPane(brand, back);
        panel.getStyleClass().add("au-left");
        StackPane.setAlignment(brand, Pos.CENTER);
        return panel;
    }

    /* ================================================================ panneau droit */

    private StackPane rightPanel() {
        banner.getStyleClass().add("au-banner");
        banner.setWrapText(true);
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.setVisible(false);
        banner.setManaged(false);

        mainView = register ? registerView() : loginView();
        forgotView = forgotView();
        showView(mainView);

        VBox form = new VBox(0, banner, mainView, forgotView);
        form.setMaxWidth(360);
        form.setMaxHeight(Region.USE_PREF_SIZE);
        VBox.setMargin(banner, new Insets(0, 0, 20, 0));

        StackPane panel = new StackPane(form);
        panel.getStyleClass().add("au-right");
        StackPane.setAlignment(form, Pos.CENTER);
        return panel;
    }

    private VBox loginView() {
        Button first = button("Premier accès ?", switchMode, "au-link");
        Button forgot = button("Mot de passe oublié ?", () -> {
            hideBanner();
            showView(forgotView);
        }, "au-link");
        HBox links = new HBox(6, first, lbl("|", "au-sep"), forgot);
        links.setAlignment(Pos.CENTER_LEFT);

        VBox pass = field("Mot de passe", passwordControl("\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022"));
        pass.getChildren().add(links);

        email.setPromptText("etudiant@pylo.dev");
        email.getStyleClass().add("au-input");
        email.setOnAction(e -> submit());
        password.setOnAction(e -> submit());
        passwordText.setOnAction(e -> submit());

        Button submit = submitButton("Se connecter", this::submit);
        VBox view = new VBox(16, field("Email", email), pass, submit);
        VBox.setMargin(submit, new Insets(4, 0, 0, 0));
        return view;
    }

    private VBox registerView() {
        name.setPromptText("Amine Benali");
        name.getStyleClass().add("au-input");
        email.setPromptText("amine@pylo.dev");
        email.getStyleClass().add("au-input");
        name.setOnAction(e -> submit());
        email.setOnAction(e -> submit());
        password.setOnAction(e -> submit());
        passwordText.setOnAction(e -> submit());

        VBox pass = field("Mot de passe", passwordControl("\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022"));
        pass.getChildren().add(button("D\u00e9j\u00e0 inscrit ? Se connecter", switchMode, "au-link"));

        Button submit = submitButton("Cr\u00e9er mon compte", this::submit);
        VBox view = new VBox(16, field("Nom complet", name), field("Email", email), pass, submit);
        VBox.setMargin(submit, new Insets(4, 0, 0, 0));
        return view;
    }

    private VBox forgotView() {
        forgotEmail.setPromptText("etudiant@pylo.dev");
        forgotEmail.getStyleClass().add("au-input");
        Runnable send = this::sendReset;
        forgotEmail.setOnAction(e -> send.run());

        VBox emailField = field("Email de r\u00e9cup\u00e9ration", forgotEmail);
        emailField.getChildren().add(button("\u2190 Retour \u00e0 la connexion", () -> {
            hideBanner();
            showView(mainView);
        }, "au-link"));

        Button submit = submitButton("R\u00e9initialiser le mot de passe", send);
        VBox view = new VBox(16, emailField, submit);
        VBox.setMargin(submit, new Insets(4, 0, 0, 0));
        return view;
    }

    private void showView(VBox view) {
        for (VBox v : new VBox[]{mainView, forgotView}) {
            if (v != null) {
                boolean on = v == view;
                v.setVisible(on);
                v.setManaged(on);
            }
        }
    }

    /* ================================================================ composants */

    private VBox field(String label, Node control) {
        VBox box = new VBox(6, lbl(label, "au-label"), control);
        box.setFillWidth(true);
        return box;
    }

    /** Champ mot de passe avec bouton « Voir / Masquer » à droite. */
    private Node passwordControl(String prompt) {
        password.setPromptText(prompt);
        passwordText.setPromptText(prompt);
        password.getStyleClass().addAll("au-input", "au-input-pw");
        passwordText.getStyleClass().addAll("au-input", "au-input-pw");
        passwordText.textProperty().bindBidirectional(password.textProperty());
        passwordText.setVisible(false);
        passwordText.setManaged(false);

        Button see = new Button("Voir");
        see.getStyleClass().add("au-see");
        see.setCursor(Cursor.HAND);
        see.setFocusTraversable(false);
        see.setOnAction(e -> {
            boolean show = !passwordText.isVisible();
            passwordText.setVisible(show);
            passwordText.setManaged(show);
            password.setVisible(!show);
            password.setManaged(!show);
            see.setText(show ? "Masquer" : "Voir");
        });

        StackPane box = new StackPane(password, passwordText, see);
        StackPane.setAlignment(see, Pos.CENTER_RIGHT);
        StackPane.setMargin(see, new Insets(0, 12, 0, 0));
        return box;
    }

    private Button submitButton(String text, Runnable action) {
        Button b = button(text, action, "au-submit");
        b.setMaxWidth(Double.MAX_VALUE);
        lift(b, -1);
        return b;
    }

    /* ================================================================ validation */

    private void submit() {
        hideBanner();
        String n = name.getText().trim();
        String mail = email.getText().trim();
        String pass = password.getText();

        if (register && n.isEmpty()) {
            showBanner("Veuillez indiquer votre nom complet.", true);
            return;
        }
        if (!mail.matches(EMAIL_REGEX)) {
            showBanner("Veuillez saisir une adresse e-mail valide.", true);
            return;
        }
        if (register && pass.length() < 6) {
            showBanner("Le mot de passe doit contenir au moins 6 caract\u00e8res.", true);
            return;
        }
        if (!register && pass.isEmpty()) {
            showBanner("Veuillez saisir votre mot de passe.", true);
            return;
        }

        String error = handler.submit(register ? n : null, mail, pass, register ? "APPRENANT" : null);
        if (error != null && !error.isEmpty()) {
            showBanner(error, true);
        }
    }

    private void sendReset() {
        String mail = forgotEmail.getText().trim();
        if (!mail.matches(EMAIL_REGEX)) {
            showBanner("Veuillez entrer l\u2019adresse e-mail de votre compte.", true);
            return;
        }
        showBanner("Un lien de r\u00e9initialisation a \u00e9t\u00e9 envoy\u00e9 \u00e0 " + mail + ".", false);
    }

    private void showBanner(String text, boolean error) {
        banner.setText(text);
        banner.getStyleClass().removeAll("au-banner-error", "au-banner-ok");
        banner.getStyleClass().add(error ? "au-banner-error" : "au-banner-ok");
        banner.setVisible(true);
        banner.setManaged(true);
    }

    private void hideBanner() {
        banner.setVisible(false);
        banner.setManaged(false);
    }

    /** Utilis\u00e9 par les tests pour v\u00e9rifier le mode sans ouvrir la sc\u00e8ne. */
    boolean isRegisterMode() {
        return register;
    }

    /* ================================================================ utilitaires */

    private Node img(String file, ObservableValue<? extends Number> width, double aspect) {
        DoubleBinding w = Bindings.createDoubleBinding(() -> Math.max(0, width.getValue().doubleValue()), width);
        StackPane box = new StackPane();
        box.getStyleClass().add("au-snake");
        URL url = AuthPage.class.getResource(IMG + file);
        if (url != null) {
            ImageView iv = new ImageView(new Image(url.toExternalForm()));
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            iv.fitWidthProperty().bind(w);
            box.getChildren().add(iv);
        } else {
            box.getStyleClass().add("au-img-missing");
            box.prefWidthProperty().bind(w);
            box.prefHeightProperty().bind(w.multiply(aspect));
            box.setMaxWidth(Region.USE_PREF_SIZE);
            box.setMaxHeight(Region.USE_PREF_SIZE);
            Label l = lbl(file, "au-img-missing-text");
            l.setTextAlignment(TextAlignment.CENTER);
            box.getChildren().add(l);
        }
        return box;
    }

    private static Label lbl(String text, String... css) {
        Label l = new Label(text);
        l.getStyleClass().addAll(css);
        return l;
    }

    private static Button button(String text, Runnable action, String... css) {
        Button b = new Button(text);
        b.getStyleClass().addAll(css);
        b.setCursor(Cursor.HAND);
        b.setFocusTraversable(false);
        b.setOnAction(e -> action.run());
        return b;
    }

    private static void lift(Node n, double dy) {
        TranslateTransition in = new TranslateTransition(Duration.millis(200), n);
        in.setToY(dy);
        in.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition out = new TranslateTransition(Duration.millis(200), n);
        out.setToY(0);
        out.setInterpolator(Interpolator.EASE_OUT);
        n.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> {
            out.stop();
            in.playFromStart();
        });
        n.addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            in.stop();
            out.playFromStart();
        });
    }
}