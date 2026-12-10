package com.pylo.view.pages.visitor;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.net.URL;

/**
 * Page d'authentification PYLO, fidèle au prototype HTML.
 *
 * <p>Le traitement reste délégué au {@link Handler} : il renvoie {@code null} en cas de
 * succès (l'appelant navigue alors vers l'espace du rôle) ou un message d'erreur affiché
 * dans la bannière. Le volet « mot de passe oublié » est géré localement.</p>
 *
 * <p>La mascotte est chargée depuis {@code /images/auth.png}.</p>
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

    /** Règles imposées au mot de passe à l'inscription. */
    private static final int MIN_PASSWORD = 8;

    private final boolean register;
    private final Handler handler;
    private final Runnable switchMode;
    private final Runnable goHome;

    private final TextField lastName = new TextField();
    private final TextField firstName = new TextField();
    private final TextField email = new TextField();
    private final PasswordField password = new PasswordField();
    private final TextField passwordText = new TextField();
    private final PasswordField confirmPassword = new PasswordField();
    private final TextField confirmPasswordText = new TextField();
    private final TextField forgotEmail = new TextField();

    private final Label banner = new Label();
    private final Label heading = new Label();
    private final Label subtitle = new Label();
    private final SimpleDoubleProperty robotWidth = new SimpleDoubleProperty(300);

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

    /* ===mise en page */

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
        robotWidth.set(wide ? 480 : 300);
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

    /* == panneau gauche */

    private StackPane leftPanel() {
        Button back = button("\u2190  Accueil", goHome, "au-back");
        StackPane.setAlignment(back, Pos.TOP_LEFT);
        StackPane.setMargin(back, new Insets(24, 0, 0, 24));

        Region grid = new Region();
        grid.setMouseTransparent(true);
        grid.setBackground(gridBackground());
        Region violetGlow = new Region();
        violetGlow.getStyleClass().add("au-glow-violet");
        violetGlow.setEffect(new GaussianBlur(18));
        violetGlow.setPrefSize(520, 480);
        violetGlow.setMaxSize(520, 480);
        Region goldGlow = new Region();
        goldGlow.getStyleClass().add("au-glow-gold");
        goldGlow.setEffect(new GaussianBlur(22));
        goldGlow.setPrefSize(420, 400);
        goldGlow.setMaxSize(420, 400);
        StackPane.setAlignment(goldGlow, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(goldGlow, new Insets(0, 24, 20, 0));

        Node robot = img("auth.png", robotWidth, 1.2);
        Region shadow = new Region();
        shadow.getStyleClass().add("au-ground-shadow");
        VBox mascot = new VBox(-8, robot, shadow);
        mascot.setAlignment(Pos.CENTER);

        Label sparkle = sparkle("au-sparkle");
        StackPane.setAlignment(sparkle, Pos.TOP_RIGHT);
        StackPane.setMargin(sparkle, new Insets(100, 100, 0, 0));
        Label smallSparkle = sparkle("au-sparkle-small");
        StackPane.setAlignment(smallSparkle, Pos.BOTTOM_LEFT);
        StackPane.setMargin(smallSparkle, new Insets(0, 0, 120, 100));

        StackPane panel = new StackPane(grid, violetGlow, goldGlow, mascot, sparkle, smallSparkle, back);
        panel.getStyleClass().add("au-left");

        animateGlow(violetGlow, 9, 1.05, 0.96, 10);
        animateGlow(goldGlow, 11, 1.06, 0.94, -8);
        animateSparkle(sparkle, 3.4, 0);
        animateSparkle(smallSparkle, 3.4, 1.4);
        animateMascot(mascot, shadow);
        panel.addEventHandler(MouseEvent.MOUSE_MOVED, event -> {
            double nx = (event.getX() / Math.max(1, panel.getWidth()) - 0.5) * 2;
            robot.setTranslateX(nx * 8);
            robot.setRotate(nx * 1.8);
        });
        panel.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            TranslateTransition resetX = new TranslateTransition(Duration.millis(220), robot);
            resetX.setToX(0);
            resetX.setInterpolator(Interpolator.EASE_OUT);
            resetX.play();
            RotateTransition resetRotation = new RotateTransition(Duration.millis(220), robot);
            resetRotation.setToAngle(0);
            resetRotation.setInterpolator(Interpolator.EASE_OUT);
            resetRotation.play();
        });
        return panel;
    }

    private static Background gridBackground() {
        WritableImage tile = new WritableImage(36, 36);
        Color line = Color.rgb(139, 61, 255, 0.05);
        for (int y = 0; y < 36; y++) {
            for (int x = 0; x < 36; x++) {
                tile.getPixelWriter().setColor(x, y, x == 0 || y == 0 ? line : Color.TRANSPARENT);
            }
        }
        BackgroundImage image = new BackgroundImage(
                tile,
                BackgroundRepeat.REPEAT,
                BackgroundRepeat.REPEAT,
                BackgroundPosition.DEFAULT,
                BackgroundSize.DEFAULT
        );
        return new Background(image);
    }

    private static void animateGlow(Node glow, double seconds, double scaleX, double scaleY, double rotation) {
        ScaleTransition scale = new ScaleTransition(Duration.seconds(seconds), glow);
        scale.setToX(scaleX);
        scale.setToY(scaleY);
        scale.setAutoReverse(true);
        scale.setCycleCount(TranslateTransition.INDEFINITE);
        scale.setInterpolator(Interpolator.EASE_BOTH);
        RotateTransition rotate = new RotateTransition(Duration.seconds(seconds), glow);
        rotate.setToAngle(rotation);
        rotate.setAutoReverse(true);
        rotate.setCycleCount(TranslateTransition.INDEFINITE);
        rotate.setInterpolator(Interpolator.EASE_BOTH);
        new ParallelTransition(scale, rotate).play();
    }

    private static Label sparkle(String styleClass) {
        Label star = lbl("\u2726", styleClass);
        star.setMouseTransparent(true);
        return star;
    }

    private static void animateSparkle(Node star, double seconds, double delaySeconds) {
        star.setOpacity(0.25);
        ScaleTransition scale = new ScaleTransition(Duration.seconds(seconds), star);
        scale.setFromX(0.85);
        scale.setToX(1.2);
        scale.setFromY(0.85);
        scale.setToY(1.2);
        scale.setAutoReverse(true);
        scale.setCycleCount(TranslateTransition.INDEFINITE);
        scale.setInterpolator(Interpolator.EASE_BOTH);
        FadeTransition fade = new FadeTransition(Duration.seconds(seconds), star);
        fade.setFromValue(0.25);
        fade.setToValue(1);
        fade.setAutoReverse(true);
        fade.setCycleCount(TranslateTransition.INDEFINITE);
        fade.setInterpolator(Interpolator.EASE_BOTH);
        ParallelTransition twinkle = new ParallelTransition(scale, fade);
        twinkle.setDelay(Duration.seconds(delaySeconds));
        twinkle.play();
    }

    private static void animateMascot(Node mascot, Node shadow) {
        TranslateTransition floating = new TranslateTransition(Duration.seconds(4.6), mascot);
        floating.setToY(-9);
        floating.setAutoReverse(true);
        floating.setCycleCount(TranslateTransition.INDEFINITE);
        floating.setInterpolator(Interpolator.EASE_BOTH);
        floating.play();

        shadow.setOpacity(0.28);
        ScaleTransition shadowScale = new ScaleTransition(Duration.seconds(4.6), shadow);
        shadowScale.setToX(0.88);
        shadowScale.setToY(0.88);
        shadowScale.setAutoReverse(true);
        shadowScale.setCycleCount(TranslateTransition.INDEFINITE);
        shadowScale.setInterpolator(Interpolator.EASE_BOTH);
        FadeTransition shadowFade = new FadeTransition(Duration.seconds(4.6), shadow);
        shadowFade.setToValue(0.16);
        shadowFade.setAutoReverse(true);
        shadowFade.setCycleCount(TranslateTransition.INDEFINITE);
        shadowFade.setInterpolator(Interpolator.EASE_BOTH);
        new ParallelTransition(shadowScale, shadowFade).play();
    }

    /* panneau droit */

    private StackPane rightPanel() {
        banner.getStyleClass().add("au-banner");
        banner.setWrapText(true);
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.setVisible(false);
        banner.setManaged(false);

        mainView = register ? registerView() : loginView();
        forgotView = forgotView();
        showView(mainView);

        SVGPath person = new SVGPath();
        person.setContent("M12 12c2.7 0 4.8-2.1 4.8-4.8S14.7 2.4 12 2.4 7.2 4.5 7.2 7.2 9.3 12 12 12zm0 2.4c-3.2 0-9.6 1.6-9.6 4.8v1.2c0 .7.5 1.2 1.2 1.2h16.8c.7 0 1.2-.5 1.2-1.2v-1.2c0-3.2-6.4-4.8-9.6-4.8z");
        person.getStyleClass().add("au-avatar-path");
        StackPane avatar = new StackPane(person);
        avatar.getStyleClass().add("au-avatar");
        avatar.setMinSize(48, 48);
        avatar.setPrefSize(48, 48);
        avatar.setMaxSize(48, 48);
        heading.getStyleClass().add("au-title");
        heading.setText(register ? "Créer un compte" : "Bon retour !");
        subtitle.getStyleClass().add("au-subtitle");
        subtitle.setText(register
                ? "Renseignez vos informations pour commencer"
                : "Entrez vos identifiants de connexion");
        VBox title = new VBox(6, heading, subtitle);
        title.setAlignment(Pos.CENTER);

        Button modeButton = button(register ? "Se connecter" : "S'inscrire",
                switchMode, "au-mode-link");
        Label modePrompt = lbl(register ? "Vous avez déjà un compte ?" : "Vous n'avez pas de compte ?",
                "au-mode-prompt");
        HBox modeSwitch = new HBox(4, modePrompt, modeButton);
        modeSwitch.setAlignment(Pos.CENTER);

        VBox form = new VBox(0, avatar, title, banner, mainView, forgotView, modeSwitch);
        form.setMaxWidth(420);
        form.setMaxHeight(Region.USE_PREF_SIZE);
        VBox.setMargin(avatar, new Insets(0, 0, 16, 0));
        VBox.setMargin(title, new Insets(0, 0, 28, 0));
        VBox.setMargin(banner, new Insets(0, 0, 20, 0));
        VBox.setMargin(mainView, new Insets(0, 0, 0, 0));
        VBox.setMargin(forgotView, new Insets(0, 0, 0, 0));
        VBox.setMargin(modeSwitch, new Insets(28, 0, 0, 0));

        StackPane panel = new StackPane(form);
        panel.getStyleClass().add("au-right");
        StackPane.setAlignment(form, Pos.CENTER);
        return panel;
    }

    private VBox loginView() {
        Button forgot = button("Mot de passe oublié ?", () -> {
            hideBanner();
            heading.setText("Mot de passe oublié ?");
            subtitle.setText("Recevez un lien de réinitialisation par e-mail");
            showView(forgotView);
        }, "au-link");
        VBox pass = field("Mot de passe", passwordControl(password, passwordText, "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022"));

        email.setPromptText("etudiant@pylo.dev");
        email.getStyleClass().add("au-input");
        email.setOnAction(e -> submit());
        password.setOnAction(e -> submit());
        passwordText.setOnAction(e -> submit());

        CheckBox remember = new CheckBox("Se souvenir de moi");
        remember.setSelected(true);
        remember.getStyleClass().add("au-remember");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox options = new HBox(8, remember, spacer, forgot);
        options.setAlignment(Pos.CENTER_LEFT);

        Button submit = submitButton("Se connecter", this::submit);
        VBox view = new VBox(16, field("E-mail", email), pass, options, submit);
        VBox.setMargin(submit, new Insets(4, 0, 0, 0));
        return view;
    }

    private VBox registerView() {
        lastName.setPromptText("Votre nom");
        lastName.getStyleClass().add("au-input");
        firstName.setPromptText("Votre prénom");
        firstName.getStyleClass().add("au-input");
        email.setPromptText("amine@pylo.dev");
        email.getStyleClass().add("au-input");
        lastName.setOnAction(e -> submit());
        firstName.setOnAction(e -> submit());
        email.setOnAction(e -> submit());
        password.setOnAction(e -> submit());
        passwordText.setOnAction(e -> submit());
        confirmPassword.setOnAction(e -> submit());
        confirmPasswordText.setOnAction(e -> submit());

        VBox lastNameField = field("Nom", lastName);
        VBox firstNameField = field("Prénom", firstName);
        HBox names = new HBox(12, lastNameField, firstNameField);
        names.getStyleClass().add("au-name-fields");
        HBox.setHgrow(lastNameField, Priority.ALWAYS);
        HBox.setHgrow(firstNameField, Priority.ALWAYS);

        VBox pass = field("Mot de passe", passwordControl(password, passwordText, "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022"));
        VBox confirm = field("Confirmer le mot de passe",
                passwordControl(confirmPassword, confirmPasswordText, "Retapez votre mot de passe"));

        Label hint = lbl("Au moins " + MIN_PASSWORD
                + " caractères, une lettre majuscule et un chiffre.", "au-hint-password");
        hint.setWrapText(true);

        Button submit = submitButton("S'inscrire", this::submit);
        VBox view = new VBox(16, names, field("E-mail", email), pass, confirm, hint, submit);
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
            heading.setText(register ? "Créer un compte" : "Bon retour !");
            subtitle.setText(register
                    ? "Renseignez vos informations pour commencer"
                    : "Entrez vos identifiants de connexion");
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

    /* = composants */

    private VBox field(String label, Node control) {
        VBox box = new VBox(6, lbl(label, "au-label"), control);
        box.setFillWidth(true);
        return box;
    }

    /** Champ mot de passe avec bouton « Voir / Masquer » à droite. */
    private Node passwordControl(PasswordField field, TextField plain, String prompt) {
        field.setPromptText(prompt);
        plain.setPromptText(prompt);
        field.getStyleClass().addAll("au-input", "au-input-pw");
        plain.getStyleClass().addAll("au-input", "au-input-pw");
        plain.textProperty().bindBidirectional(field.textProperty());
        plain.setVisible(false);
        plain.setManaged(false);

        Button see = new Button("Voir");
        see.getStyleClass().add("au-see");
        see.setCursor(Cursor.HAND);
        see.setFocusTraversable(false);
        see.setOnAction(e -> {
            boolean show = !plain.isVisible();
            plain.setVisible(show);
            plain.setManaged(show);
            field.setVisible(!show);
            field.setManaged(!show);
            see.setText(show ? "Masquer" : "Voir");
        });

        StackPane box = new StackPane(field, plain, see);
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

    /* ==validation */

    private void submit() {
        hideBanner();
        String surname = lastName.getText().trim();
        String givenName = firstName.getText().trim();
        String mail = email.getText().trim();
        String pass = password.getText();

        if (register && (surname.isEmpty() || givenName.isEmpty())) {
            showBanner("Veuillez indiquer votre nom et votre prénom.", true);
            return;
        }
        if (!mail.matches(EMAIL_REGEX)) {
            showBanner("Veuillez saisir une adresse e-mail valide.", true);
            return;
        }
        if (!register && pass.isEmpty()) {
            showBanner("Veuillez saisir votre mot de passe.", true);
            return;
        }
        if (register) {
            String problem = passwordProblem(pass, confirmPassword.getText());
            if (problem != null) {
                showBanner(problem, true);
                return;
            }
        }

        String fullName = register ? givenName + " " + surname : null;
        String error = handler.submit(fullName, mail, pass, register ? "APPRENANT" : null);
        if (error != null && !error.isEmpty()) {
            showBanner(error, true);
        }
    }

    /**
     * Renvoie le premier problème du mot de passe saisi, ou null s'il est valide.
     * Les règles sont celles de la politique : longueur, majuscule, chiffre,
     * et confirmation identique.
     */
    private static String passwordProblem(String pass, String confirmation) {
        String password = pass == null ? "" : pass;
        String again = confirmation == null ? "" : confirmation;

        if (password.isEmpty()) {
            return "Veuillez saisir un mot de passe.";
        }
        if (password.length() < MIN_PASSWORD) {
            return "Le mot de passe doit contenir au moins " + MIN_PASSWORD + " caractères.";
        }
        if (password.chars().noneMatch(Character::isUpperCase)) {
            return "Le mot de passe doit contenir au moins une lettre majuscule.";
        }
        if (password.chars().noneMatch(Character::isDigit)) {
            return "Le mot de passe doit contenir au moins un chiffre.";
        }
        if (again.isEmpty()) {
            return "Veuillez confirmer votre mot de passe.";
        }
        if (!password.equals(again)) {
            return "Les deux mots de passe ne sont pas identiques.";
        }
        return null;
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

    /* ======= utilitaires */

    private Node img(String file, ObservableValue<? extends Number> width, double aspect) {
        DoubleBinding w = Bindings.createDoubleBinding(() -> Math.max(0, width.getValue().doubleValue()), width);
        StackPane box = new StackPane();
        box.getStyleClass().add("au-robot");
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