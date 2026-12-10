package com.pylo.view.pages.admin;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.net.URL;

/**
 * Paramètres de la plateforme : configuration générale, inscriptions et accès,
 * politique de mot de passe, changement de mot de passe.
 * Les valeurs sont fictives et ne sont pas persistées.
 */
public class AdminSettingsPage extends VBox {

    private final TextField platformName = new TextField("PYLO");
    private final TextField adminEmail = new TextField("admin@pylo.dev");
    private final TextArea welcome = new TextArea(
            "Bienvenue sur PYLO — Apprenez Python pas à pas à travers nos stations interactives.");
    private final ComboBox<String> defaultRole = new ComboBox<>();
    private final Spinner<Integer> minLength = new Spinner<>();
    private final CheckBox uppercase = new CheckBox("Exiger au moins une lettre majuscule");
    private final CheckBox digit = new CheckBox("Exiger au moins un chiffre");
    private final Label saveStatus = new Label();
    private final Switch inscriptions = new Switch(true);
    private final PasswordField currentPassword = new PasswordField();
    private final PasswordField newPassword = new PasswordField();
    private final PasswordField confirmPassword = new PasswordField();
    private final Label passwordError = new Label();
    private final Label passwordStatus = new Label();

    private final ToggleGroup tabs = new ToggleGroup();
    private ToggleButton allTab;
    private ToggleButton generalTab;
    private ToggleButton accessTab;
    private ToggleButton securityTab;
    private ToggleButton passwordTab;
    private Node header;
    private Node tabsBar;
    private Node generalCard;
    private Node accessCard;
    private Node securityCard;
    private Node passwordCard;
    private Node footer;

    public AdminSettingsPage() {
        super(18);
        getStyleClass().add("admin-page");

        URL css = getClass().getResource("/css/pages/admin.css");
        if (css != null) {
            getStylesheets().add(css.toExternalForm());
        }

        header = buildHeader();
        tabsBar = buildTabs();
        generalCard = buildGeneralCard();
        accessCard = buildAccessCard();
        securityCard = buildSecurityCard();
        passwordCard = buildPasswordCard();
        footer = buildFooter();

        applyTab();
    }

    /* ------------------------------------------------------------------ */
    /* Filtres d'onglets (Tous / Général / Accès / Sécurité / Mot de passe) */
    /* ------------------------------------------------------------------ */

    private Node buildTabs() {
        allTab = tab("Tous", "Afficher toutes les sections");
        generalTab = tab("Général", "Nom de la plateforme, email et message d'accueil");
        accessTab = tab("Inscriptions & Accès", "Inscription ouverte et rôle par défaut");
        securityTab = tab("Sécurité", "Règles imposées à tous les mots de passe");
        passwordTab = tab("Mot de passe", "Changer le mot de passe du compte admin");

        allTab.setSelected(true);

        tabs.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
                return;
            }
            applyTab();
        });

        HBox bar = new HBox(6, allTab, generalTab, accessTab, securityTab, passwordTab);
        bar.getStyleClass().add("admin-segmented");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setMaxWidth(Region.USE_PREF_SIZE);
        return bar;
    }

    private ToggleButton tab(String label, String tooltip) {
        ToggleButton button = new ToggleButton(label);
        button.getStyleClass().add("admin-segment");
        button.setToggleGroup(tabs);
        button.setTooltip(new Tooltip(tooltip));
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }

    /** Affiche toutes les cartes pour « Tous », sinon la carte de l'onglet actif. */
    private void applyTab() {
        Toggle active = tabs.getSelectedToggle();

        if (active == allTab) {
            getChildren().setAll(header, tabsBar,
                    generalCard, accessCard, securityCard, passwordCard, footer);
            return;
        }

        Node card;
        if (active == accessTab) {
            card = accessCard;
        } else if (active == securityTab) {
            card = securityCard;
        } else if (active == passwordTab) {
            card = passwordCard;
        } else {
            card = generalCard;
        }

        getChildren().setAll(header, tabsBar, card);

        if (active == generalTab || active == accessTab) {
            getChildren().add(footer);
        }
    }

    /* ------------------------------------------------------------------ */
    /* En-tête                                                            */
    /* ------------------------------------------------------------------ */

    private Node buildHeader() {
        Label title = new Label("Paramètres");
        title.getStyleClass().add("admin-page-title");

        Label subtitle = new Label("Configuration globale de la plateforme PYLO");
        subtitle.getStyleClass().add("admin-page-subtitle");

        return new VBox(5, title, subtitle);
    }

    /* ------------------------------------------------------------------ */
    /* Carte « Général »                                                  */
    /* ------------------------------------------------------------------ */

    private Node buildGeneralCard() {
        styleInput(platformName, 0);
        platformName.setTooltip(new Tooltip("Nom affiché dans l'application"));

        styleInput(adminEmail, 0);
        adminEmail.setTooltip(new Tooltip("Adresse de contact des administrateurs"));

        HBox row = new HBox(20,
                field("Nom de la plateforme", platformName, null),
                field("Email administrateur", adminEmail, null));

        welcome.setWrapText(true);
        welcome.setPrefRowCount(3);
        welcome.getStyleClass().add("admin-textarea");
        welcome.setMaxWidth(Double.MAX_VALUE);
        welcome.setTooltip(new Tooltip("Texte affiché aux visiteurs avant la connexion"));

        VBox message = field("Message d'accueil", welcome,
                "Affiché aux visiteurs sur l'écran de connexion de l'application desktop PYLO.");

        return card(head("Général", null), row, message);
    }

    /* ------------------------------------------------------------------ */
    /* Carte « Inscriptions & Accès »                                     */
    /* ------------------------------------------------------------------ */

    private Node buildAccessCard() {
        Label title = new Label("Inscription ouverte");
        title.getStyleClass().add("admin-toggle-title");

        Label hint = new Label("Autoriser les visiteurs à créer un compte directement depuis PYLO.");
        hint.getStyleClass().add("admin-hint");
        hint.setWrapText(true);

        VBox texts = new VBox(3, title, hint);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox panel = new HBox(16, texts, spacer, inscriptions);
        panel.getStyleClass().add("admin-toggle-row");
        panel.setAlignment(Pos.CENTER_LEFT);

        defaultRole.getItems().addAll("Apprenant", "Enseignant", "Admin");
        defaultRole.setValue("Apprenant");
        defaultRole.getStyleClass().addAll("admin-combo", "admin-input");
        defaultRole.setPrefWidth(470);
        defaultRole.setMaxWidth(Region.USE_PREF_SIZE);
        defaultRole.setTooltip(new Tooltip("Rôle donné aux comptes créés depuis l'inscription"));

        VBox role = field("Rôle attribué par défaut", defaultRole, null);
        role.setMaxWidth(Region.USE_PREF_SIZE);

        return card(head("Inscriptions & Accès", null), panel, role);
    }

    /* ------------------------------------------------------------------ */
    /* Carte « Sécurité — Politique mot de passe »                        */
    /* ------------------------------------------------------------------ */

    private Node buildSecurityCard() {
        Label configurable = new Label("Configurable");
        configurable.getStyleClass().add("admin-chip");
        Tooltip.install(configurable, new Tooltip("Ces règles s'appliquent à tous les mots de passe"));

        minLength.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(6, 32, 8));
        minLength.getStyleClass().add("admin-spinner");
        minLength.setEditable(true);
        minLength.setPrefWidth(300);
        minLength.setMaxWidth(Region.USE_PREF_SIZE);
        minLength.setTooltip(new Tooltip("Nombre de caractères minimum"));

        VBox length = field("Longueur minimale", minLength, null);
        length.setMaxWidth(Region.USE_PREF_SIZE);

        uppercase.setSelected(true);
        uppercase.getStyleClass().add("admin-check");
        uppercase.setTooltip(new Tooltip("Au moins une majuscule dans chaque mot de passe"));

        digit.setSelected(true);
        digit.getStyleClass().add("admin-check");
        digit.setTooltip(new Tooltip("Au moins un chiffre dans chaque mot de passe"));

        VBox checks = new VBox(10, uppercase, digit);

        return card(head("Sécurité — Politique mot de passe", configurable), length, checks);
    }

    /* ------------------------------------------------------------------ */
    /* Carte « Mot de passe » (compte administrateur)                     */
    /* ------------------------------------------------------------------ */

    private Node buildPasswordCard() {
        currentPassword.setPromptText("••••••••");
        currentPassword.setTooltip(new Tooltip("Mot de passe utilisé pour vous connecter"));
        styleInput(currentPassword, 0);

        newPassword.setPromptText("••••••••");
        newPassword.setTooltip(new Tooltip("Nouveau mot de passe, avec les règles de la politique ci-dessus"));
        styleInput(newPassword, 0);

        confirmPassword.setPromptText("••••••••");
        confirmPassword.setTooltip(new Tooltip("Saisissez à nouveau le nouveau mot de passe"));
        styleInput(confirmPassword, 0);

        HBox row = new HBox(20,
                field("Mot de passe actuel", currentPassword, null),
                field("Nouveau mot de passe", newPassword, null),
                field("Confirmer le mot de passe", confirmPassword, null));

        Button change = new Button("Modifier le mot de passe");
        change.getStyleClass().add("admin-btn-primary");
        change.setTooltip(new Tooltip("Appliquer le nouveau mot de passe"));
        change.setOnAction(e -> changePassword());

        passwordError.getStyleClass().add("admin-form-error");
        passwordError.setWrapText(true);

        passwordStatus.getStyleClass().add("admin-save-status");

        VBox actions = new VBox(10, change, passwordError, passwordStatus);
        actions.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label("Sécurité du compte administrateur connecté.");
        hint.getStyleClass().add("admin-hint");

        return card(head("Mot de passe", null), hint, row, actions);
    }

    /** Contrôle les 3 champs avec la politique de mot de passe, sans rien persister. */
    private void changePassword() {
        passwordError.setText("");
        passwordStatus.setText("");

        String current = currentPassword.getText() == null ? "" : currentPassword.getText().trim();
        String next = newPassword.getText() == null ? "" : newPassword.getText();
        String confirm = confirmPassword.getText() == null ? "" : confirmPassword.getText();

        if (current.isEmpty()) {
            passwordError.setText("Saisissez votre mot de passe actuel.");
        } else if (next.length() < minLength.getValue()) {
            passwordError.setText("Le nouveau mot de passe doit contenir au moins "
                    + minLength.getValue() + " caractères.");
        } else if (uppercase.isSelected() && next.chars().noneMatch(Character::isUpperCase)) {
            passwordError.setText("Le nouveau mot de passe doit contenir au moins une majuscule.");
        } else if (digit.isSelected() && next.chars().noneMatch(Character::isDigit)) {
            passwordError.setText("Le nouveau mot de passe doit contenir au moins un chiffre.");
        } else if (!next.equals(confirm)) {
            passwordError.setText("Les deux mots de passe ne sont pas identiques.");
        } else {
            currentPassword.clear();
            newPassword.clear();
            confirmPassword.clear();
            passwordStatus.setText("Mot de passe modifié.");
        }
    }

    /* ------------------------------------------------------------------ */
    /* Pied de page                                                       */
    /* ------------------------------------------------------------------ */

    private Node buildFooter() {
        Button save = new Button("Enregistrer les paramètres");
        save.getStyleClass().add("admin-btn-primary");
        save.setTooltip(new Tooltip("Appliquer les paramètres de la plateforme"));
        save.setOnAction(e -> saveStatus.setText("Paramètres enregistrés"));

        saveStatus.getStyleClass().add("admin-save-status");

        HBox footer = new HBox(12, save, saveStatus);
        footer.setAlignment(Pos.CENTER_LEFT);
        return footer;
    }

    /* ------------------------------------------------------------------ */
    /* Fabriques                                                          */
    /* ------------------------------------------------------------------ */

    /** Carte avec un en-tête séparé du contenu par une bordure. */
    private VBox card(Node head, Node... body) {
        VBox content = new VBox(18, body);
        content.getStyleClass().add("admin-settings-body");

        VBox card = new VBox(head, content);
        card.getStyleClass().addAll("admin-card", "admin-settings-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private HBox head(String title, Label badge) {
        Label label = new Label(title);
        label.getStyleClass().add("admin-card-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox head = new HBox(12, label, spacer);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("admin-card-head");

        if (badge != null) {
            head.getChildren().add(badge);
        }
        return head;
    }

    /** Libellé au-dessus du champ, avec une aide facultative en dessous. */
    private VBox field(String label, Node input, String hint) {
        Label caption = new Label(label);
        caption.getStyleClass().add("admin-field-label");

        VBox box = new VBox(7, caption, input);
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);

        if (hint != null) {
            Label help = new Label(hint);
            help.getStyleClass().add("admin-hint");
            help.setWrapText(true);
            box.getChildren().add(help);
        }
        return box;
    }

    private void styleInput(Node input, double width) {
        input.getStyleClass().add("admin-input");
        if (input instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            if (width > 0) {
                region.setPrefWidth(width);
            }
        }
    }

    /* ------------------------------------------------------------------ */
    /* Interrupteur (Inscription ouverte)                                 */
    /* ------------------------------------------------------------------ */

    private static final class Switch extends StackPane {

        private static final double WIDTH = 46;
        private static final double HEIGHT = 26;
        private static final double KNOB = 18;
        private static final double MARGIN = (HEIGHT - KNOB) / 2;

        private final Region track = new Region();
        private final Circle knob = new Circle(KNOB / 2);
        private boolean on;

        Switch(boolean on) {
            this.on = on;

            track.getStyleClass().add("admin-switch-track");
            track.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            knob.getStyleClass().add("admin-switch-knob");

            getChildren().addAll(track, knob);
            setAlignment(knob, Pos.CENTER_LEFT);
            StackPane.setMargin(knob, new Insets(0, 0, 0, MARGIN));

            setMinSize(WIDTH, HEIGHT);
            setPrefSize(WIDTH, HEIGHT);
            setMaxSize(WIDTH, HEIGHT);
            setCursor(Cursor.HAND);
            setOnMouseClicked(e -> toggle());
            Tooltip.install(this, new Tooltip("Activer ou désactiver l'inscription"));

            apply();
        }

        boolean isOn() {
            return on;
        }

        private void toggle() {
            on = !on;
            apply();
        }

        private void apply() {
            track.getStyleClass().remove("admin-switch-on");
            if (on) {
                track.getStyleClass().add("admin-switch-on");
            }
            knob.setTranslateX(on ? WIDTH - KNOB - 2 * MARGIN : 0);
        }
    }
}