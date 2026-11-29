package com.pylo.view.pages.visitor;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.RowConstraints;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Page d'accueil visiteur PYLO : reproduction fidèle de la landing page HTML.
 *
 * <p>Sections : navigation flottante, hero, How It Works, Why PYLO (bento), Journey,
 * Experience (éditeur), CTA, FAQ, footer. Toutes les illustrations et icônes sont des
 * images à placer dans {@code /images/home/} (voir {@link #IMG}).
 * Si une image est absente, un cadre en pointillés indique son nom de fichier.</p>
 */
public final class HomePage extends StackPane {

    private enum Mode { WIDE, MEDIUM, COMPACT }

    /** Dossier des images (resources). Modifie-le si tes images sont ailleurs. */
    private static final String IMG = "/images/home/";
    private static final String CSS = "/css/pages/home.css";
    private static final String FONTS = "/com/pylo/view/fonts/";

    private static final PseudoClass STEP_ON = PseudoClass.getPseudoClass("step-on");
    private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");
    private static final PseudoClass OPEN = PseudoClass.getPseudoClass("open");

    private static final double WIDE_FROM = 1024;
    private static final double MEDIUM_FROM = 768;

    private final Runnable onLogin;
    private final Runnable onRegister;

    private final ScrollPane scroll = new ScrollPane();
    private final VBox page = new VBox();
    private final List<Consumer<Mode>> responsive = new ArrayList<>();
    private final List<Button> navButtons = new ArrayList<>();
    private final List<VBox> stepCols = new ArrayList<>();
    private final List<StackPane> stages = new ArrayList<>();

    private Mode mode;
    private HBox navTrack;
    private Button navMenu;
    private Button backHome;
    private boolean backShown;

    private Node secHome, secHow, secWhy, secJourney, secExperience, secCta, secFaq, secFooter;

    private Node howHeader;
    private final List<Node> howCols = new ArrayList<>();
    private boolean howRevealed;

    public HomePage(Runnable onLogin, Runnable onRegister) {
        this.onLogin = onLogin;
        this.onRegister = onRegister;

        loadFonts();
        URL css = HomePage.class.getResource(CSS);
        if (css != null) {
            getStylesheets().add(css.toExternalForm());
        }
        getStyleClass().add("hp-root");

        // Les sections sont créées d'abord : les boutons de navigation les référencent.
        secWhy = band(why(), 1152, "hp-band-why");
        secJourney = band(journey(), 1024, "hp-band-journey");
        secExperience = band(experience(), 1024, "hp-band-exp");
        ((Region) secExperience).setBackground(gridBackground());
        secCta = band(cta(), 1024, "hp-band-cta");
        secFaq = band(faq(), 1152, "hp-band-faq");
        secFooter = band(footer(), 1152, "hp-band-footer");
        secHow = band(how(), 1152, "hp-band-how");
        secHome = band(hero(), 896, "hp-band-hero");

        page.getStyleClass().add("hp-page");
        page.setFillWidth(true);
        page.getChildren().addAll(secHome, secHow, secWhy, secJourney, secExperience, secCta, secFaq, secFooter);

        scroll.setContent(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("hp-scroll");

        Node nav = nav();

        backHome = button("\u2191 Accueil", () -> scrollTo(secHome), "hp-back-home");
        backHome.setOpacity(0);
        backHome.setMouseTransparent(true);
        StackPane.setAlignment(backHome, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(backHome, new Insets(0, 24, 24, 0));

        getChildren().addAll(scroll, nav, backHome);

        scroll.vvalueProperty().addListener((o, a, b) -> onScroll());
        scroll.viewportBoundsProperty().addListener((o, a, b) -> onScroll());
        page.heightProperty().addListener((o, a, b) -> onScroll());
        widthProperty().addListener((o, a, b) -> applyMode(modeOf(b.doubleValue())));

        applyMode(Mode.WIDE);
        activateStep(0);

        // Animations d'entrée du hero + filet de sécurité pour la révélation de "How It Works".
        PauseTransition safety = new PauseTransition(Duration.seconds(2));
        safety.setOnFinished(e -> revealHow());
        safety.play();
        Platform.runLater(this::onScroll);
    }

    /* ================================================================ navigation */

    private Node nav() {
        Node logo = img("logo.png", fixed(96), 40.0 / 96);
        HBox logoBox = new HBox(logo);
        logoBox.setAlignment(Pos.CENTER_LEFT);
        logoBox.setCursor(Cursor.HAND);
        logoBox.getStyleClass().add("hp-nav-logo");
        logoBox.setOnMouseClicked(e -> scrollTo(secHome));

        String[] names = {"Accueil", "Fonctionnement", "Pourquoi PYLO", "Parcours", "Expérience", "FAQ"};
        Node[] targets = {secHome, secHow, secWhy, secJourney, secExperience, secFaq};

        navTrack = new HBox(4);
        navTrack.setAlignment(Pos.CENTER);
        navTrack.getStyleClass().add("hp-nav-track");

        ContextMenu menu = new ContextMenu();
        for (int i = 0; i < names.length; i++) {
            Node target = targets[i];
            Button b = button(names[i], () -> scrollTo(target), "hp-nav-link");
            navButtons.add(b);
            navTrack.getChildren().add(b);

            MenuItem item = new MenuItem(names[i]);
            item.setOnAction(e -> scrollTo(target));
            menu.getItems().add(item);
        }

        navMenu = new Button();
        navMenu.setGraphic(icon("menu.png", 20));
        navMenu.getStyleClass().add("hp-nav-menu");
        navMenu.setCursor(Cursor.HAND);
        navMenu.setOnAction(e -> menu.show(navMenu, Side.BOTTOM, 0, 8));

        Button login = button("Connexion", onLogin, "hp-btn-login");

        HBox pill = new HBox(12, logoBox, grow(), navTrack, grow(), navMenu, login);
        pill.setAlignment(Pos.CENTER);
        pill.getStyleClass().add("hp-nav");
        pill.setMaxWidth(1024);
        pill.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane.setAlignment(pill, Pos.TOP_CENTER);
        StackPane.setMargin(pill, new Insets(16, 16, 0, 16));
        return pill;
    }

    /* ================================================================ hero */

    private Node hero() {
        Label l1 = wrap("De zéro à ingénieur,", "hp-h1-accent");
        Label l2 = wrap("Un cours de programmation complet", "hp-h1");
        l1.setTextAlignment(TextAlignment.CENTER);
        l2.setTextAlignment(TextAlignment.CENTER);
        l1.setAlignment(Pos.CENTER);
        l2.setAlignment(Pos.CENTER);
        VBox title = new VBox(4, l1, l2);
        title.setAlignment(Pos.CENTER);

        Label sub = wrap("Commencez votre parcours Python pas à pas avec des leçons interactives, de vrais exercices "
                + "et des projets guidés\u2014aucune expérience préalable requise.", "hp-hero-sub");
        sub.setMaxWidth(560);
        sub.setTextAlignment(TextAlignment.CENTER);
        sub.setAlignment(Pos.CENTER);

        Button secondary = button("J'ai déjà un compte", onLogin, "hp-pill-secondary");
        Button primary = button("Commencer", () -> scrollTo(secCta), "hp-pill-primary");
        lift(secondary, -2);
        lift(primary, -2);
        HBox ctas = new HBox(16, secondary, primary);
        ctas.setAlignment(Pos.CENTER);

        Node egg = img("hero-egg.png", maxWidthOf(620), 340.0 / 620);
        TranslateTransition float1 = new TranslateTransition(Duration.seconds(2.4), egg);
        float1.setByY(-9);
        float1.setAutoReverse(true);
        float1.setCycleCount(TranslateTransition.INDEFINITE);
        float1.setInterpolator(Interpolator.EASE_BOTH);
        float1.play();

        VBox box = new VBox(title, sub, ctas, egg);
        box.setAlignment(Pos.TOP_CENTER);
        VBox.setMargin(sub, new Insets(20, 0, 32, 0));
        VBox.setMargin(ctas, new Insets(0, 0, 48, 0));

        fadeUp(title, 0);
        fadeUp(sub, 100);
        fadeUp(ctas, 200);
        fadeUp(egg, 280);
        return box;
    }

    /* ================================================================ how it works */

    private Node how() {
        Label h = wrap("Comment fonctionne PYLO.", "hp-h2");
        h.setTextAlignment(TextAlignment.CENTER);
        h.setAlignment(Pos.CENTER);
        Label p = wrap("Un parcours clair en trois étapes, conçu pour vous mener de la lecture de votre première règle de syntaxe "
                + "à l'exécution de vrais projets Python.", "hp-section-sub");
        p.setTextAlignment(TextAlignment.CENTER);
        p.setAlignment(Pos.CENTER);
        VBox header = new VBox(16, h, p);
        header.setAlignment(Pos.CENTER);
        header.setMaxWidth(640);
        howHeader = header;

        Node s1 = step(0, "step-1.png", "Étape 01", "Comprendre les bases",
                "Lisez des leçons concises et structurées qui expliquent la syntaxe et la logique de Python en langage simple, sans jargon.",
                "Découvrir l'étape 01", false, () -> { activateStep(0); scrollTo(secWhy); });
        Node s2 = step(1, "step-2.png", "Étape 02", "Pratiquer dans le navigateur",
                "Appliquez chaque notion immédiatement grâce à des exercices de code guidés et une vérification instantanée\u2014aucune installation locale requise.",
                "Découvrir l'étape 02", true, () -> { activateStep(1); scrollTo(secExperience); });
        Node s3 = step(2, "step-3.png", "Étape 03", "Créer de vrais projets",
                "Combinez tout ce que vous avez appris pour créer des jeux, des calculatrices et des scripts d'automatisation que vous serez fier de partager.",
                "Découvrir l'étape 03", false, () -> { activateStep(2); scrollTo(secJourney); });
        howCols.addAll(Arrays.asList(s1, s2, s3));

        // Filet animé sous l'en-tête (desktop uniquement)
        Node connector = connector();
        responsive.add(m -> {
            boolean on = m == Mode.WIDE;
            connector.setVisible(on);
            connector.setManaged(on);
        });

        GridPane grid = grid(48, 3, 3, 1, s1, s2, s3);

        VBox box = new VBox(header, connector, grid);
        box.setAlignment(Pos.TOP_CENTER);
        VBox.setMargin(connector, new Insets(56, 0, 36, 0));
        VBox.setMargin(grid, new Insets(0));

        header.setOpacity(0);
        header.setTranslateY(20);
        for (Node c : howCols) {
            c.setOpacity(0);
            c.setTranslateY(28);
        }
        return box;
    }

    private Node connector() {
        Pane track = new Pane();
        track.getStyleClass().add("hp-connector-track");
        track.setMinHeight(1);
        track.setPrefHeight(1);
        track.setMaxHeight(1);

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(track.widthProperty());
        clip.setHeight(1);
        track.setClip(clip);
        return track;
    }

    private Node step(int idx, String imgFile, String badge, String title, String text,
                      String btnText, boolean yellow, Runnable go) {
        StackPane stage = new StackPane(img(imgFile, maxWidthOf(300), 215.0 / 320));
        stage.setMinHeight(210);
        stage.setPrefHeight(210);
        stage.setAlignment(Pos.CENTER);
        stages.add(stage);

        Label b = lbl(badge, "hp-step-badge");
        Label t = wrap(title, "hp-step-title");
        Label p = wrap(text, "hp-step-text");
        Button btn = button(btnText + "  \u2192", go, "hp-step-btn");
        if (yellow) {
            btn.getStyleClass().add("hp-step-btn-yellow");
        }
        lift(btn, -2);

        VBox col = new VBox(stage, b, t, p, btn);
        col.setAlignment(Pos.TOP_LEFT);
        col.getStyleClass().add("hp-step-col");
        VBox.setMargin(stage, new Insets(0, 0, 24, 0));
        VBox.setMargin(b, new Insets(0, 0, 12, 0));
        VBox.setMargin(t, new Insets(0, 0, 10, 0));
        VBox.setMargin(p, new Insets(0, 0, 20, 0));
        stepCols.add(col);
        col.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> activateStep(idx));
        return col;
    }

    private void activateStep(int idx) {
        for (int i = 0; i < stepCols.size(); i++) {
            boolean on = i == idx;
            stepCols.get(i).pseudoClassStateChanged(STEP_ON, on);
            TranslateTransition t = new TranslateTransition(Duration.millis(400), stages.get(i));
            t.setInterpolator(Interpolator.EASE_BOTH);
            t.setToY(on ? -6 : 0);
            t.play();
        }
    }

    private void revealHow() {
        if (howRevealed) {
            return;
        }
        howRevealed = true;
        riseIn(howHeader, 0);
        for (int i = 0; i < howCols.size(); i++) {
            riseIn(howCols.get(i), 120.0 * i + 80);
        }
    }

    /* ================================================================ why pylo (bento) */

    private Node why() {
        Label h = wrap("Une meilleure façon d'apprendre Python.", "hp-h2");
        h.setTextAlignment(TextAlignment.CENTER);
        h.setAlignment(Pos.CENTER);
        VBox header = new VBox(h);
        header.setAlignment(Pos.CENTER);
        header.setMaxWidth(640);

        /* ---- tuile 1 : Apprenez étape par étape ---- */
        Label t1 = wrap("Apprenez étape par étape", "hp-bento-title");
        Label p1 = wrap("Des leçons structurées décomposent les concepts Python dans un ordre clair et logique pour que les débutants ne se sentent jamais dépassés.",
                "hp-bento-text");
        Button start = button("Commencer à apprendre  \u2192", onRegister, "hp-pill-dark");
        Button roadmap = button("Voir la feuille de route", () -> scrollTo(secJourney), "hp-pill-light");
        HBox btns = new HBox(10, start, roadmap);
        btns.setAlignment(Pos.CENTER_LEFT);
        VBox text1 = new VBox(12, t1, p1, btns);
        text1.setAlignment(Pos.CENTER_LEFT);
        text1.getStyleClass().add("hp-bento-pad");
        VBox.setMargin(btns, new Insets(8, 0, 0, 0));

        Node art1 = img("why-learn.png", maxWidthOf(310), 260.0 / 320);
        GridPane featuredGrid = grid(20, 2, 2, 1, text1, art1);
        GridPane.setValignment(art1, VPos.BOTTOM);
        GridPane.setHalignment(art1, HPos.RIGHT);
        GridPane.setValignment(text1, VPos.CENTER);
        VBox featured = new VBox(featuredGrid);
        featured.getStyleClass().addAll("hp-bento", "hp-bento-featured");
        clipRounded(featured, 26);
        lift(featured, -3);

        /* ---- tuile 2 : Créez des projets pratiques ---- */
        Label t2 = wrap("Créez des projets pratiques", "hp-bento-title");
        Label p2 = wrap("Transformez la théorie en vraies applications en créant des jeux, des outils et des scripts que vous pouvez exécuter et partager.",
                "hp-bento-text");
        HBox avatars = new HBox(-10,
                avatar("AL", 0), avatar("MK", 1), avatar("SR", 2), avatar("YN", 3), avatar("+4k", 4));
        avatars.setAlignment(Pos.CENTER_LEFT);
        VBox top2 = new VBox(12, t2, p2, avatars);
        VBox.setMargin(avatars, new Insets(12, 0, 28, 0));

        VBox tall = new VBox();
        tall.getStyleClass().addAll("hp-bento", "hp-bento-tall");
        Node scene = img("hy-path.png", tall.widthProperty(), 310.0 / 360);
        Region fill = new Region();
        VBox.setVgrow(fill, Priority.ALWAYS);
        VBox.setMargin(scene, new Insets(0, -32, 0, -32));
        tall.getChildren().addAll(top2, fill, scene);
        clipRounded(tall, 26);
        lift(tall, -3);

        /* ---- tuile 3 : Des explications claires ---- */
        Label t3 = wrap("Des explications claires", "hp-bento-title-sm");
        Label p3 = wrap("Chaque règle de syntaxe et chaque message d'erreur est traduit en langage simple, accessible aux débutants.",
                "hp-bento-text-sm");
        VBox light = new VBox(10);
        light.getStyleClass().addAll("hp-bento", "hp-bento-light");
        StackPane frame = new StackPane(img("hy-explain.png", maxWidthOf(620), 340.0 / 620));
        frame.getStyleClass().add("hp-frame");
        frame.setPrefHeight(160);
        frame.setMinHeight(160);
        frame.setMaxHeight(160);
        frame.setAlignment(Pos.BOTTOM_CENTER);
        clipRounded(frame, 16);
        Region fill3 = new Region();
        VBox.setVgrow(fill3, Priority.ALWAYS);
        light.getChildren().addAll(t3, p3, fill3, frame);
        VBox.setMargin(frame, new Insets(10, 0, 0, 0));
        clipRounded(light, 26);
        lift(light, -3);

        /* ---- tuile 4 : Pratiquez avec de vrais exercices ---- */
        Label t4 = wrap("Pratiquez avec de vrais exercices", "hp-bento-title-sm-white");
        Label p4 = wrap("Appliquez chaque nouveau concept immédiatement grâce à des défis de code interactifs avec retour instantané dans votre navigateur.",
                "hp-bento-text-white");
        VBox violet = new VBox(10);
        violet.getStyleClass().addAll("hp-bento", "hp-bento-violet");
        VBox tablet = tablet();
        Region fill4 = new Region();
        VBox.setVgrow(fill4, Priority.ALWAYS);
        violet.getChildren().addAll(t4, p4, fill4, tablet);
        VBox.setMargin(tablet, new Insets(10, 0, 0, 0));
        clipRounded(violet, 26);
        violet.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> tilt(tablet, -1, 6));
        violet.addEventHandler(MouseEvent.MOUSE_EXITED, e -> tilt(tablet, -4, 14));
        lift(violet, -3);

        /* ---- grille bento ---- */
        GridPane bento = new GridPane();
        bento.setHgap(22);
        bento.setVgap(22);
        responsive.add(m -> {
            bento.getChildren().clear();
            bento.getColumnConstraints().clear();
            bento.getRowConstraints().clear();
            if (m == Mode.WIDE) {
                bento.getColumnConstraints().addAll(col(34.01), col(34.01), col(31.98));
                bento.getRowConstraints().addAll(row(300), row(300));
                bento.add(featured, 0, 0, 2, 1);
                bento.add(tall, 2, 0, 1, 2);
                bento.add(light, 0, 1);
                bento.add(violet, 1, 1);
            } else if (m == Mode.MEDIUM) {
                bento.getColumnConstraints().addAll(col(50), col(50));
                bento.getRowConstraints().addAll(row(300), row(380), row(300));
                bento.add(featured, 0, 0, 2, 1);
                bento.add(tall, 0, 1, 2, 1);
                bento.add(light, 0, 2);
                bento.add(violet, 1, 2);
            } else {
                bento.getColumnConstraints().add(col(100));
                bento.getRowConstraints().addAll(row(300), row(380), row(300), row(300));
                bento.add(featured, 0, 0);
                bento.add(tall, 0, 1);
                bento.add(light, 0, 2);
                bento.add(violet, 0, 3);
            }
            for (Node n : new Node[]{featured, tall, light, violet}) {
                GridPane.setFillWidth(n, true);
                GridPane.setFillHeight(n, true);
            }
        });

        VBox box = new VBox(header, bento);
        box.setAlignment(Pos.TOP_CENTER);
        VBox.setMargin(bento, new Insets(48, 0, 0, 0));
        return box;
    }

    private static Node avatar(String text, int i) {
        StackPane s = new StackPane(lbl(text, "hp-av-text", "hp-av-text-" + i));
        s.getStyleClass().addAll("hp-avatar", "hp-av-" + i);
        s.setMinSize(40, 40);
        s.setPrefSize(40, 40);
        s.setMaxSize(40, 40);
        return s;
    }

    private VBox tablet() {
        Label head = lbl("Aperçu de la pratique", "hp-tab-head");
        Label chip = lbl("Retour instantané", "hp-tab-chip");
        HBox headRow = new HBox(8, head, grow(), chip);
        headRow.setAlignment(Pos.CENTER_LEFT);

        Region sep = new Region();
        sep.getStyleClass().add("hp-tab-sep");
        sep.setMinHeight(1);
        sep.setPrefHeight(1);
        sep.setMaxHeight(1);

        HBox stats = new HBox(8,
                stat("Exercices", "24 / 24", 0),
                stat("Précision", "98%", 1),
                stat("Série", "7 jours", 2));

        SVGPath area = new SVGPath();
        area.setContent("M4 38 C36 36 54 18 86 24 C118 30 138 10 172 14 C192 16 206 8 216 6 V46 H4 Z");
        area.getStyleClass().add("hp-chart-area");
        SVGPath line = new SVGPath();
        line.setContent("M4 38 C36 36 54 18 86 24 C118 30 138 10 172 14 C192 16 206 8 216 6");
        line.getStyleClass().add("hp-chart-line");
        Circle dot = new Circle(172, 14, 3.5);
        dot.getStyleClass().add("hp-chart-dot");
        Group chart = new Group(area, line, dot);
        HBox chartBox = new HBox(chart);
        chartBox.setAlignment(Pos.CENTER_LEFT);

        VBox t = new VBox(10, headRow, sep, stats, chartBox);
        t.getStyleClass().add("hp-tablet");
        t.setRotate(-4);
        t.setTranslateY(14);
        return t;
    }

    private static VBox stat(String label, String value, int i) {
        VBox s = new VBox(2, lbl(label, "hp-stat-label"), lbl(value, "hp-stat-value", "hp-stat-value-" + i));
        s.getStyleClass().addAll("hp-stat", "hp-stat-" + i);
        HBox.setHgrow(s, Priority.ALWAYS);
        s.setMaxWidth(Double.MAX_VALUE);
        return s;
    }

    private static void tilt(Node n, double angle, double y) {
        Timeline tl = new Timeline(new KeyFrame(Duration.millis(320),
                new KeyValue(n.rotateProperty(), angle, Interpolator.EASE_BOTH),
                new KeyValue(n.translateYProperty(), y, Interpolator.EASE_BOTH)));
        tl.play();
    }

    /* ================================================================ journey */

    private Node journey() {
        HBox dots = new HBox(8, dot("hp-dot-violet"), dot("hp-dot-yellow"));
        dots.setAlignment(Pos.CENTER_LEFT);
        Label h = wrap("De votre première ligne de code aux vrais projets.", "hp-h2-left");
        h.setMaxWidth(560);
        Label p = wrap("Suivez une progression claire et structurée qui vous mène des bases de la syntaxe à la création d'applications Python complètes.",
                "hp-section-sub-left");
        p.setMaxWidth(460);
        VBox header = new VBox(12, dots, h, p);
        header.setAlignment(Pos.TOP_LEFT);

        String[][] d = {
                {"journey-learn.png", "01", "Apprendre", "Comprenez les fondamentaux de Python et les concepts essentiels."},
                {"journey-practice.png", "02", "Pratiquer", "Améliorez votre logique grâce à des exercices de code."},
                {"journey-build.png", "03", "Construire", "Transformez vos connaissances en projets Python concrets."}
        };
        Node[] cards = new Node[d.length];
        for (int i = 0; i < d.length; i++) {
            StackPane iconWrap = new StackPane();
            iconWrap.setMinSize(36, 36);
            iconWrap.setPrefSize(36, 36);
            iconWrap.setMaxSize(36, 36);
            Circle glow = new Circle(7);
            glow.getStyleClass().add("hp-icon-glow");
            StackPane.setAlignment(glow, Pos.TOP_RIGHT);
            StackPane.setMargin(glow, new Insets(4, 3, 0, 0));
            iconWrap.getChildren().addAll(glow, icon(d[i][0], 28));

            HBox top = new HBox(iconWrap, grow(), lbl(d[i][1], "hp-step-pill"));
            top.setAlignment(Pos.CENTER_LEFT);

            Label title = wrap(d[i][2], "hp-journey-title");
            Label text = wrap(d[i][3], "hp-journey-text");
            VBox inner = new VBox(8, top, title, text);
            inner.getStyleClass().add("hp-journey-inner");
            VBox.setMargin(title, new Insets(16, 0, 0, 0));
            VBox.setVgrow(inner, Priority.ALWAYS);

            VBox card = new VBox(inner);
            card.getStyleClass().add("hp-journey-card");
            lift(card, -4);
            cards[i] = card;
        }
        GridPane grid = grid(22, 3, 3, 1, cards);

        VBox box = new VBox(header, grid);
        VBox.setMargin(grid, new Insets(48, 0, 0, 0));
        return box;
    }

    private static Circle dot(String cls) {
        Circle c = new Circle(4);
        c.getStyleClass().add(cls);
        return c;
    }

    /* ================================================================ experience */

    private Node experience() {
        Label h = wrap("Apprendre Python doit être pratique.", "hp-h2");
        h.setTextAlignment(TextAlignment.CENTER);
        h.setAlignment(Pos.CENTER);
        Label p = wrap("Écrivez du vrai code Python directement dans votre navigateur et voyez immédiatement le résultat\u2014"
                + "sans configuration complexe ni installation locale.", "hp-section-sub");
        p.setTextAlignment(TextAlignment.CENTER);
        p.setAlignment(Pos.CENTER);
        VBox header = new VBox(16, h, p);
        header.setAlignment(Pos.CENTER);
        header.setMaxWidth(640);

        // Barre de fenêtre
        HBox bar = new HBox(8);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("hp-exp-bar");
        for (int i = 0; i < 3; i++) {
            Circle c = new Circle(6);
            c.getStyleClass().add("hp-exp-dot");
            bar.getChildren().add(c);
        }
        Label file = lbl("welcome.py", "hp-exp-file");
        HBox.setMargin(file, new Insets(0, 0, 0, 2));

        Button run = new Button("Exécuter le code");
        Circle runDot = new Circle(3);
        runDot.getStyleClass().add("hp-run-dot");
        run.setGraphic(runDot);
        run.setGraphicTextGap(8);
        run.getStyleClass().add("hp-run-btn");
        run.setCursor(Cursor.HAND);
        bar.getChildren().addAll(file, grow(), run);

        // Éditeur
        Label nums = new Label("1\n2\n3\n4\n5\n6");
        nums.getStyleClass().add("hp-code-lines");
        nums.setTextAlignment(TextAlignment.RIGHT);
        nums.setLineSpacing(6);
        nums.setMinWidth(24);

        TextFlow code = new TextFlow(
                t("name = ", "hp-c-plain"), t("\"PYLO\"", "hp-c-str"), t("\n\n", "hp-c-plain"),
                t("def ", "hp-c-kw"), t("welcome", "hp-c-fn"), t("(student):\n", "hp-c-plain"),
                t("    return ", "hp-c-kw"), t("f\"Bonjour, {student} ! Prêt à coder.\"", "hp-c-str"), t("\n\n", "hp-c-plain"),
                t("print", "hp-c-kw"), t("(welcome(name))", "hp-c-plain"));
        code.setLineSpacing(6);
        HBox.setHgrow(code, Priority.ALWAYS);
        HBox editor = new HBox(16, nums, code);
        editor.getStyleClass().add("hp-code-pane");

        // Console
        Label status = lbl("Prêt", "hp-console-status");
        Label head = lbl("SORTIE DE LA CONSOLE", "hp-console-head");
        HBox consoleHead = new HBox(head, grow(), status);
        consoleHead.setAlignment(Pos.CENTER_LEFT);
        consoleHead.getStyleClass().add("hp-console-headrow");
        Label cmd = lbl("$ python3 welcome.py", "hp-console-cmd");
        Label out = wrap("Bonjour, PYLO ! Prêt à coder.", "hp-console-out");
        VBox consoleTop = new VBox(8, consoleHead, cmd, out);
        HBox consoleFoot = new HBox(lbl("Python 3.12", "hp-console-foot"), grow(), lbl("0.01s", "hp-console-foot"));
        consoleFoot.getStyleClass().add("hp-console-footrow");
        VBox console = new VBox(consoleTop, grow2(), consoleFoot);
        console.getStyleClass().add("hp-console");

        run.setOnAction(e -> {
            status.setText("Exécution...");
            out.setOpacity(0.35);
            PauseTransition pause = new PauseTransition(Duration.millis(220));
            pause.setOnFinished(x -> {
                status.setText("Exécuté");
                out.setText("Bonjour, PYLO ! Prêt à coder.");
                out.setOpacity(1);
            });
            pause.play();
        });

        GridPane body = adaptive(0, 0, new double[]{58.33, 41.67}, new double[]{100}, new double[]{100}, editor, console);
        GridPane.setFillHeight(editor, true);
        GridPane.setFillHeight(console, true);

        VBox window = new VBox(bar, body);
        window.getStyleClass().add("hp-exp-window");
        clipRounded(window, 16);

        VBox box = new VBox(header, window);
        VBox.setMargin(window, new Insets(48, 0, 0, 0));
        return box;
    }

    private static Text t(String s, String cls) {
        Text t = new Text(s);
        t.getStyleClass().add(cls);
        return t;
    }

    /* ================================================================ CTA */

    private Node cta() {
        Label h = wrap("Votre première ligne de code commence ici.", "hp-cta-title");
        h.setTextAlignment(TextAlignment.CENTER);
        h.setAlignment(Pos.CENTER);
        Label p = wrap("Tout ce dont vous avez besoin pour apprendre Python, une étape à la fois.", "hp-cta-sub");
        p.setTextAlignment(TextAlignment.CENTER);
        p.setAlignment(Pos.CENTER);
        p.setMaxWidth(560);
        Button btn = button("Commencer à apprendre  \u2192", onRegister, "hp-cta-btn");
        lift(btn, -2);

        VBox banner = new VBox(16, h, p, btn);
        banner.setAlignment(Pos.CENTER);
        banner.getStyleClass().add("hp-cta-banner");
        VBox.setMargin(btn, new Insets(14, 0, 0, 0));
        return banner;
    }

    /* ================================================================ FAQ */

    private Node faq() {
        Label a = lbl("Questions", "hp-h2-left");
        Label b = lbl("fréquentes", "hp-h2-left");
        VBox titleBox = new VBox(a, b);
        Node art = img("faq-illustration.png", maxWidthOf(330), 265.0 / 360);
        VBox left = new VBox(36, titleBox, art);
        left.setAlignment(Pos.TOP_LEFT);

        List<Runnable> closers = new ArrayList<>();
        VBox right = new VBox(16,
                faqItem("Qu'est-ce que PYLO ?",
                        "PYLO est une plateforme interactive d'apprentissage de Python conçue pour les étudiants et les débutants. Elle réunit "
                                + "des leçons claires et structurées, des exercices de code automatisés et des projets de portfolio guidés dans un "
                                + "espace de travail accessible depuis le navigateur.", closers),
                faqItem("Ai-je besoin d'une expérience préalable en programmation ?",
                        "Aucune expérience préalable n'est requise. Notre programme de 8 modules commence par les fondamentaux de Python\u2014en "
                                + "expliquant pas à pas la syntaxe, les variables et la logique\u2014avant d'aborder les fonctions, les structures "
                                + "de données et la gestion des fichiers.", closers),
                faqItem("Dois-je installer Python sur mon ordinateur ?",
                        "Tout s'exécute directement dans votre navigateur, sans aucune configuration. Vous pouvez écrire du code Python, lancer "
                                + "des tests unitaires automatisés et vérifier vos solutions immédiatement sur ordinateur de bureau, tablette ou "
                                + "portable.", closers),
                faqItem("Comment fonctionnent les exercices pratiques et les cas de test ?",
                        "Chaque leçon comprend des exercices ciblés répartis en trois niveaux : Débutant, Logique et Défi. Lorsque vous testez "
                                + "votre fonction, PYLO vérifie automatiquement plusieurs cas limites et affiche des diagnostics clairs "
                                + "RÉUSSI/ÉCHEC.", closers),
                faqItem("Quels projets vais-je créer sur PYLO ?",
                        "Vous créerez cinq applications complètes : un jeu de devinettes, une calculatrice modulaire, une application de "
                                + "tâches basée sur JSON, un script d'analyse de données CSV et des outils d'organisation automatique de "
                                + "fichiers.", closers));

        return adaptive(40, 48, new double[]{41.67, 58.33}, new double[]{100}, new double[]{100}, left, right);
    }

    private Node faqItem(String question, String answer, List<Runnable> closers) {
        Label q = wrap(question, "hp-faq-q");
        HBox.setHgrow(q, Priority.ALWAYS);
        q.setMaxWidth(Double.MAX_VALUE);

        Label plusText = lbl("+", "hp-faq-plus-text");
        StackPane plus = new StackPane(plusText);
        plus.getStyleClass().add("hp-faq-plus");
        plus.setMinSize(32, 32);
        plus.setPrefSize(32, 32);
        plus.setMaxSize(32, 32);

        HBox trigger = new HBox(14, q, plus);
        trigger.setAlignment(Pos.CENTER_LEFT);
        trigger.getStyleClass().add("hp-faq-trigger");
        trigger.setCursor(Cursor.HAND);

        Label ans = wrap(answer, "hp-faq-answer");
        ans.setVisible(false);
        ans.setManaged(false);

        VBox item = new VBox(trigger, ans);
        item.getStyleClass().add("hp-faq-item");

        Runnable close = () -> {
            ans.setVisible(false);
            ans.setManaged(false);
            item.pseudoClassStateChanged(OPEN, false);
            spin(plus, 0);
        };
        closers.add(close);

        trigger.setOnMouseClicked(e -> {
            boolean willOpen = !ans.isVisible();
            closers.forEach(Runnable::run);
            if (willOpen) {
                ans.setVisible(true);
                ans.setManaged(true);
                item.pseudoClassStateChanged(OPEN, true);
                spin(plus, 45);
                FadeTransition f = new FadeTransition(Duration.millis(240), ans);
                f.setFromValue(0);
                f.setToValue(1);
                f.play();
            }
        });
        return item;
    }

    private static void spin(Node n, double angle) {
        RotateTransition r = new RotateTransition(Duration.millis(240), n);
        r.setToAngle(angle);
        r.play();
    }

    /* ================================================================ footer */

    private Node footer() {
        Button startBtn = button("Commencer à apprendre", () -> scrollTo(secCta), "hp-foot-btn");
        VBox c1 = new VBox(0, lbl("Plateforme PYLO", "hp-foot-brand"), lbl("Apprentissage interactif de Python", "hp-foot-sub"), startBtn);
        VBox.setMargin(startBtn, new Insets(20, 0, 0, 0));

        VBox c2 = column("Pages",
                link("Accueil", () -> scrollTo(secHome)),
                link("Pourquoi PYLO", () -> scrollTo(secWhy)),
                link("Expérience", () -> scrollTo(secExperience)));
        VBox c3 = column("Sections",
                link("Fonctionnement", () -> scrollTo(secHow)),
                link("Pourquoi PYLO", () -> scrollTo(secWhy)),
                link("Parcours d'apprentissage", () -> scrollTo(secJourney)),
                link("Expérience PYLO", () -> scrollTo(secExperience)),
                link("FAQ", () -> scrollTo(secFaq)));
        Runnable toHome = () -> scrollTo(secHome);
        VBox c4 = column("Réseaux sociaux",
                link("Instagram", toHome), link("YouTube", toHome), link("GitHub", toHome),
                link("X", toHome), link("Discord", toHome));
        VBox c5 = column("Contact",
                link("Nous écrire", () -> {
                    ClipboardContent content = new ClipboardContent();
                    content.putString("hello@pylo.dev");
                    Clipboard.getSystemClipboard().setContent(content);
                }),
                link("Centre d'aide", () -> scrollTo(secFaq)));

        GridPane cols = grid(36, 5, 3, 2, c1, c2, c3, c4, c5);

        Label wordmark = new Label("Plateforme PYLO");
        wordmark.getStyleClass().add("hp-wordmark");
        wordmark.styleProperty().bind(Bindings.createStringBinding(
                () -> "-fx-font-size: " + Math.max(34, Math.min(140, getWidth() * 0.11)) + "px;", widthProperty()));
        wordmark.setMaxWidth(Double.MAX_VALUE);
        wordmark.setAlignment(Pos.CENTER);

        VBox box = new VBox(cols, wordmark);
        VBox.setMargin(wordmark, new Insets(72, 0, 0, 0));
        return box;
    }

    private static VBox column(String title, Node... links) {
        VBox v = new VBox(10);
        v.getChildren().add(lbl(title, "hp-foot-title"));
        v.getChildren().addAll(links);
        VBox.setMargin(v.getChildren().get(0), new Insets(0, 0, 6, 0));
        return v;
    }

    private static Button link(String text, Runnable action) {
        return button(text, action, "hp-foot-link");
    }

    /* ================================================================ scroll / reveal / spy */

    private void onScroll() {
        if (getScene() == null) {
            return;
        }
        double viewportH = scroll.getViewportBounds().getHeight();
        if (viewportH <= 0) {
            return;
        }

        // Scroll-spy
        Node[] sections = {secHome, secHow, secWhy, secJourney, secExperience, secCta, secFaq};
        int[] navIndex = {0, 1, 2, 3, 4, -1, 5};
        double pos = scrollY() + 180;
        int current = 0;
        for (int i = 0; i < sections.length; i++) {
            if (offsetOf(sections[i]) <= pos) {
                current = i;
            }
        }
        for (int i = 0; i < navButtons.size(); i++) {
            navButtons.get(i).pseudoClassStateChanged(CURRENT, i == navIndex[current]);
        }

        // Bouton "Accueil" flottant
        boolean show = scrollY() > Math.max(260, offsetOf(secHow) * 0.55);
        if (show != backShown) {
            backShown = show;
            backHome.setMouseTransparent(!show);
            FadeTransition f = new FadeTransition(Duration.millis(250), backHome);
            f.setToValue(show ? 1 : 0);
            f.play();
        }

        // Révélation de "How It Works"
        double howTop = secHow.localToScene(0, 0).getY() - scroll.localToScene(0, 0).getY();
        if (howTop < viewportH * 0.84) {
            revealHow();
        }
    }

    private double scrollY() {
        double max = Math.max(0, page.getHeight() - scroll.getViewportBounds().getHeight());
        return max * scroll.getVvalue();
    }

    private double offsetOf(Node n) {
        if (n.getScene() == null) {
            return 0;
        }
        return n.localToScene(0, 0).getY() - page.localToScene(0, 0).getY();
    }

    private void scrollTo(Node target) {
        double max = page.getHeight() - scroll.getViewportBounds().getHeight();
        if (max <= 0) {
            return;
        }
        double y = target == secHome ? 0 : offsetOf(target) - 96;
        double v = Math.max(0, Math.min(1, y / max));
        new Timeline(new KeyFrame(Duration.millis(600),
                new KeyValue(scroll.vvalueProperty(), v, Interpolator.EASE_BOTH))).play();
    }

    /* ================================================================ responsive */

    private void applyMode(Mode m) {
        if (m == mode) {
            return;
        }
        mode = m;
        page.getStyleClass().removeAll("mode-medium", "mode-compact");
        if (m == Mode.MEDIUM) {
            page.getStyleClass().add("mode-medium");
        } else if (m == Mode.COMPACT) {
            page.getStyleClass().add("mode-compact");
        }
        boolean compact = m == Mode.COMPACT;
        navTrack.setVisible(!compact);
        navTrack.setManaged(!compact);
        navMenu.setVisible(compact);
        navMenu.setManaged(compact);
        for (Consumer<Mode> c : responsive) {
            c.accept(m);
        }
    }

    private static Mode modeOf(double width) {
        if (width >= WIDE_FROM) return Mode.WIDE;
        if (width >= MEDIUM_FROM) return Mode.MEDIUM;
        return Mode.COMPACT;
    }

    private GridPane grid(double gap, int wide, int medium, int compact, Node... items) {
        return adaptive(gap, gap, eq(wide), eq(medium), eq(compact), items);
    }

    private GridPane adaptive(double hgap, double vgap, double[] wide, double[] medium, double[] compact, Node... items) {
        GridPane g = new GridPane();
        g.setHgap(hgap);
        g.setVgap(vgap);
        responsive.add(m -> {
            double[] pct = m == Mode.WIDE ? wide : m == Mode.MEDIUM ? medium : compact;
            g.getChildren().clear();
            g.getColumnConstraints().clear();
            for (double p : pct) {
                g.getColumnConstraints().add(col(p));
            }
            for (int i = 0; i < items.length; i++) {
                Node n = items[i];
                g.add(n, i % pct.length, i / pct.length);
                if (GridPane.getValignment(n) == null) {
                    GridPane.setValignment(n, VPos.TOP);
                }
            }
        });
        return g;
    }

    private static ColumnConstraints col(double percent) {
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(percent);
        c.setHgrow(Priority.ALWAYS);
        return c;
    }

    private static RowConstraints row(double height) {
        RowConstraints r = new RowConstraints();
        r.setPrefHeight(height);
        r.setMinHeight(height);
        r.setMaxHeight(height);
        r.setVgrow(Priority.NEVER);
        return r;
    }

    private static double[] eq(int n) {
        double[] a = new double[n];
        Arrays.fill(a, 100.0 / n);
        return a;
    }

    /* ================================================================ images */

    private static URL resolveImage(String file) {
        String resource = file.startsWith("/") ? file : IMG + file;
        return HomePage.class.getResource(resource);
    }

    private static SimpleDoubleProperty fixed(double w) {
        return new SimpleDoubleProperty(w);
    }

    private DoubleBinding maxWidthOf(double w) {
        return Bindings.createDoubleBinding(() -> Math.min(w, Math.max(120, getWidth() - 64)), widthProperty());
    }

    /**
     * Illustration : image {@code IMG + file} redimensionnée à la largeur demandée.
     * Si le fichier n'existe pas, un cadre en pointillés affiche son nom.
     */
    private Node img(String file, ObservableValue<? extends Number> width, double aspect) {
        DoubleBinding w = Bindings.createDoubleBinding(() -> Math.max(0, width.getValue().doubleValue()), width);
        StackPane box = new StackPane();
        box.getStyleClass().add("hp-img");
        URL url = resolveImage(file);
        if (url != null) {
            ImageView iv = new ImageView(new Image(url.toExternalForm()));
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            iv.fitWidthProperty().bind(w);
            iv.fitHeightProperty().bind(w.multiply(aspect));
            box.getChildren().add(iv);
        } else {
            box.getStyleClass().add("hp-img-missing");
            box.prefWidthProperty().bind(w);
            box.prefHeightProperty().bind(w.multiply(aspect));
            box.setMaxWidth(Region.USE_PREF_SIZE);
            box.setMaxHeight(Region.USE_PREF_SIZE);
            box.getChildren().add(lbl(file, "hp-img-missing-text"));
        }
        return box;
    }

    /** Petite icône carrée (image {@code IMG + file}). */
    private static Node icon(String file, double size) {
        URL url = resolveImage(file);
        if (url != null) {
            ImageView iv = new ImageView(new Image(url.toExternalForm(), size * 2, size * 2, true, true));
            iv.setFitWidth(size);
            iv.setFitHeight(size);
            iv.setPreserveRatio(true);
            return iv;
        }
        Region r = new Region();
        r.getStyleClass().add("hp-icon-missing");
        r.setMinSize(size, size);
        r.setPrefSize(size, size);
        r.setMaxSize(size, size);
        return r;
    }

    private static Background gridBackground() {
        WritableImage tile = new WritableImage(56, 56);
        PixelWriter pw = tile.getPixelWriter();
        Color line = Color.rgb(99, 91, 255, 0.055);
        for (int i = 0; i < 56; i++) {
            pw.setColor(55, i, line);
            pw.setColor(i, 55, line);
        }
        return new Background(
                new BackgroundFill(Color.WHITE, CornerRadii.EMPTY, Insets.EMPTY),
                new BackgroundFill(new ImagePattern(tile, 0, 0, 56, 56, false), CornerRadii.EMPTY, Insets.EMPTY));
    }

    private static void loadFonts() {
        String[] files = {
                "PlusJakartaSans-Medium", "PlusJakartaSans-SemiBold", "PlusJakartaSans-Bold", "PlusJakartaSans-ExtraBold",
                "Inter-Regular", "Inter-Medium", "Inter-SemiBold",
                "JetBrainsMono-Regular", "JetBrainsMono-Medium", "JetBrainsMono-SemiBold"
        };
        for (String f : files) {
            try (InputStream in = HomePage.class.getResourceAsStream(FONTS + f + ".ttf")) {
                if (in != null) {
                    Font.loadFont(in, 12);
                }
            } catch (IOException ignored) {
                // police optionnelle
            }
        }
    }

    /* ================================================================ petits utilitaires */

    private static StackPane band(Node content, double maxWidth, String... classes) {
        VBox inner = new VBox(content);
        inner.setMaxWidth(maxWidth);
        inner.setFillWidth(true);
        inner.getStyleClass().add("hp-inner");
        StackPane band = new StackPane(inner);
        StackPane.setAlignment(inner, Pos.TOP_CENTER);
        band.getStyleClass().addAll(classes);
        return band;
    }

    private static Label lbl(String text, String... css) {
        Label l = new Label(text);
        l.getStyleClass().addAll(css);
        return l;
    }

    private static Label wrap(String text, String... css) {
        Label l = lbl(text, css);
        l.setWrapText(true);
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

    private static Region grow() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private static Region grow2() {
        Region r = new Region();
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    private static void clipRounded(Region r, double radius) {
        Rectangle c = new Rectangle();
        c.setArcWidth(radius * 2);
        c.setArcHeight(radius * 2);
        c.widthProperty().bind(r.widthProperty());
        c.heightProperty().bind(r.heightProperty());
        r.setClip(c);
    }

    private static void lift(Node n, double dy) {
        TranslateTransition in = new TranslateTransition(Duration.millis(240), n);
        in.setToY(dy);
        in.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition out = new TranslateTransition(Duration.millis(240), n);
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

    private static void fadeUp(Node n, double delayMs) {
        n.setOpacity(0);
        n.setTranslateY(16);
        riseIn(n, delayMs);
    }

    private static void riseIn(Node n, double delayMs) {
        FadeTransition f = new FadeTransition(Duration.millis(700), n);
        f.setToValue(1);
        f.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition t = new TranslateTransition(Duration.millis(700), n);
        t.setToY(0);
        t.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition p = new ParallelTransition(f, t);
        p.setDelay(Duration.millis(delayMs));
        p.play();
    }
}