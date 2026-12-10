package com.pylo.view.pages.admin;

import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Squelette commun aux pages de gestion des comptes de l'administrateur :
 * en-tête avec compteur, création / modification / suppression de compte,
 * recherche / filtres et tableau (5 colonnes avec colonne « milieu », 4 sans).
 * Les données sont fictives (démo) et ne sont pas persistées.
 */
abstract class AdminAccountsPage extends VBox {

    /** Une ligne du tableau : le statut est modifiable via le bouton d'action. */
    static final class Account {

        private String name;
        private String email;
        private String middle;       // rôle (page Utilisateurs)
        private String chipStyle;    // classes CSS de la pastille
        private String avatarStyle;  // classes CSS de l'avatar
        private boolean active;

        Account(String name, String email, String middle,
                String chipStyle, String avatarStyle, boolean active) {
            this.name = name;
            this.email = email;
            this.middle = middle;
            this.chipStyle = chipStyle;
            this.avatarStyle = avatarStyle;
            this.active = active;
        }

        String initials() {
            StringBuilder out = new StringBuilder();
            for (String part : name.split(" ")) {
                if (!part.isEmpty()) {
                    out.append(part.charAt(0));
                }
            }
            return out.substring(0, Math.min(2, out.length())).toUpperCase();
        }
    }

    /** Filtre de statut demandé par le tableau de bord avant d'ouvrir la page. */
    private static String pendingStatusFilter;

    /** Largeurs relatives : nom, e-mail, milieu, statut, actions. */
    private static final double[] WIDTHS_WITH_MIDDLE = {22, 26, 16, 12, 24};
    /** Largeurs relatives sans colonne milieu : nom, e-mail, statut, actions. */
    private static final double[] WIDTHS_NO_MIDDLE = {28, 34, 14, 24};
    private static final String ALL_ROLES = "Tous les rôles";
    private static final String ALL_STATUS = "Tous les statuts";

    private final List<Account> accounts;
    private final boolean withRoleFilter;
    private final boolean hasMiddleColumn;
    private final boolean withDeleteButton;
    private final String firstAction;
    private final String[] columnTitles;
    private final String[] creatableRoles;
    private final String newMiddle;

    private final GridPane table = new GridPane();
    private final Label countChip = new Label();
    private final TextField search = new TextField();
    private final ComboBox<String> roleFilter = new ComboBox<>();
    private final ComboBox<String> statusFilter = new ComboBox<>();

    /** Demande l'ouverture de la page avec un filtre de statut déjà appliqué. */
    static void requestStatusFilter(String status) {
        pendingStatusFilter = status;
    }

    AdminAccountsPage(String title,
                      String subtitle,
                      String searchPrompt,
                      boolean withRoleFilter,
                      String primaryAction,
                      String firstAction,
                      String pageCss,
                      String[] columnTitles,
                      String newMiddle,
                      String[] creatableRoles,
                      List<Account> accounts) {
        this(title, subtitle, searchPrompt, withRoleFilter, primaryAction, firstAction,
                pageCss, columnTitles, newMiddle, creatableRoles, accounts, false);
    }

    /** Variante avec un bouton « Supprimer » directement dans la colonne Actions. */
    AdminAccountsPage(String title,
                      String subtitle,
                      String searchPrompt,
                      boolean withRoleFilter,
                      String primaryAction,
                      String firstAction,
                      String pageCss,
                      String[] columnTitles,
                      String newMiddle,
                      String[] creatableRoles,
                      List<Account> accounts,
                      boolean withDeleteButton) {
        super(18);
        this.withDeleteButton = withDeleteButton;
        this.accounts = new ArrayList<>(accounts);
        this.withRoleFilter = withRoleFilter;
        this.firstAction = firstAction;
        this.columnTitles = columnTitles.clone();
        this.hasMiddleColumn = columnTitles.length > 4;
        this.creatableRoles = creatableRoles.clone();
        this.newMiddle = newMiddle;

        getStyleClass().add("admin-page");
        loadStylesheets("/css/pages/admin.css", pageCss);

        getChildren().addAll(
                buildHeader(title, subtitle, primaryAction),
                buildToolbar(searchPrompt),
                buildTableCard()
        );

        if (pendingStatusFilter != null) {
            statusFilter.setValue(pendingStatusFilter);
            pendingStatusFilter = null;
        }

        render();
    }

    /** Charge une feuille de style du dossier css/pages, si elle est présente. */
    private void loadStylesheets(String... paths) {
        for (String path : paths) {
            URL css = getClass().getResource(path);
            if (css != null) {
                getStylesheets().add(css.toExternalForm());
            }
        }
    }

    /* ------------------------------------------------------------------ */
    /* En-tête                                                            */
    /* ------------------------------------------------------------------ */

    private Node buildHeader(String title, String subtitle, String primaryAction) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("admin-page-title");

        countChip.getStyleClass().add("admin-count");

        HBox titleRow = new HBox(10, titleLabel, countChip);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("admin-page-subtitle");

        VBox texts = new VBox(5, titleRow, subtitleLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(16, texts, spacer);
        header.setAlignment(Pos.CENTER_LEFT);

        if (primaryAction != null) {
            Button create = new Button(primaryAction);
            create.setGraphic(AdminIcons.of(AdminIcons.PLUS, 15, "admin-icon-on-primary"));
            create.getStyleClass().add("admin-btn-primary");
            create.setTooltip(new Tooltip("Ouvrir le formulaire de création d'un compte"));
            create.setMinWidth(Region.USE_PREF_SIZE);
            create.setOnAction(e -> openCreateForm());
            header.getChildren().add(create);
        }
        return header;
    }

    /* ------------------------------------------------------------------ */
    /* Utilitaires de formulaire                                          */
    /* ------------------------------------------------------------------ */

    private static String chipFor(String role) {
        return switch (role) {
            case "Admin" -> "admin-role-admin";
            case "Enseignant" -> "admin-role-teacher";
            default -> "admin-role-learner";
        };
    }

    private static String avatarFor(String role) {
        return switch (role) {
            case "Admin" -> "admin-avatar-admin";
            case "Enseignant" -> "admin-avatar-teacher";
            default -> "admin-avatar-learner";
        };
    }

    /** Retourne un message d'erreur, ou null si les champs sont valides. */
    private String validate(String fullName, String mail, Account ignore) {
        if (fullName.isEmpty()) {
            return "Le nom complet est obligatoire.";
        }
        if (!mail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "Saisis un email valide, par exemple prenom.nom@pylo.dev.";
        }
        for (Account existing : accounts) {
            if (existing != ignore && existing.email.equalsIgnoreCase(mail)) {
                return "Cet email est déjà utilisé par " + existing.name + ".";
            }
        }
        return null;
    }

    private TextField input(String prompt, String value) {
        TextField field = new TextField(value);
        field.setPromptText(prompt);
        field.getStyleClass().add("admin-input");
        return field;
    }

    private ComboBox<String> combo(List<String> items, String value) {
        ComboBox<String> box = new ComboBox<>();
        box.getItems().addAll(items);
        box.setValue(value);
        box.getStyleClass().addAll("admin-combo", "admin-input");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private Label errorLabel() {
        Label error = new Label();
        error.getStyleClass().add("admin-form-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);
        return error;
    }

    private void showError(Label error, String message) {
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
    }

    private Dialog<ButtonType> newDialog(String title) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.setResizable(false);
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().addAll(getStylesheets());
        pane.getStyleClass().add("admin-dialog");
        return dialog;
    }

    /* ------------------------------------------------------------------ */
    /* Formulaire de création                                             */
    /* ------------------------------------------------------------------ */

    private void openCreateForm() {
        Dialog<ButtonType> dialog = newDialog("Créer un compte");
        DialogPane pane = dialog.getDialogPane();

        TextField name = input("Ex. Karim Benali", "");
        TextField email = input("prenom.nom@pylo.dev", "");
        ComboBox<String> role = combo(List.of(creatableRoles), creatableRoles[0]);
        ComboBox<String> status = combo(List.of("Actif", "Inactif"), "Actif");
        Label error = errorLabel();

        VBox form = new VBox(16,
                field("Nom complet", name, null),
                field("Email", email, null),
                field("Rôle", role, null),
                field("Statut", status, null),
                error);
        form.setPrefWidth(420);
        pane.setContent(form);

        ButtonType createType = new ButtonType("Créer", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().addAll(cancelType, createType);

        Node createButton = pane.lookupButton(createType);
        createButton.getStyleClass().add("admin-btn-primary");

        createButton.addEventFilter(ActionEvent.ACTION, event -> {
            String problem = validate(name.getText().trim(), email.getText().trim(), null);
            if (problem != null) {
                showError(error, problem);
                event.consume();
            }
        });

        dialog.showAndWait()
                .filter(type -> type == createType)
                .ifPresent(type -> {
                    accounts.add(0, created(
                            name.getText().trim(),
                            email.getText().trim(),
                            role.getValue(),
                            "Actif".equals(status.getValue())));
                    search.clear();
                    roleFilter.setValue(ALL_ROLES);
                    statusFilter.setValue(ALL_STATUS);
                    render();
                });
    }

    /** Construit le compte créé en respectant la nature de la page. */
    private Account created(String name, String email, String role, boolean active) {
        if (withRoleFilter) {
            return new Account(name, email, role, chipFor(role), avatarFor(role), active);
        }

        String chip = accounts.isEmpty() ? "admin-chip-neutral" : accounts.get(0).chipStyle;
        String avatar = accounts.isEmpty() ? "admin-avatar-teacher" : accounts.get(0).avatarStyle;
        return new Account(name, email, newMiddle, chip, avatar, active);
    }

    /* ------------------------------------------------------------------ */
    /* Formulaire de modification + suppression                           */
    /* ------------------------------------------------------------------ */

    private void openEditForm(Account account) {
        Dialog<ButtonType> dialog = newDialog("Modifier le compte");
        DialogPane pane = dialog.getDialogPane();

        TextField name = input("Ex. Karim Benali", account.name);
        TextField email = input("prenom.nom@pylo.dev", account.email);
        ComboBox<String> status = combo(List.of("Actif", "Inactif"),
                account.active ? "Actif" : "Inactif");
        Label error = errorLabel();

        VBox form = new VBox(16,
                field("Nom complet", name, null),
                field("Email", email, null));

        ComboBox<String> role = null;
        if (withRoleFilter) {
            role = combo(List.of(creatableRoles), account.middle);
            form.getChildren().add(field("Rôle", role, null));
        }
        form.getChildren().addAll(field("Statut", status, null), error);
        form.setPrefWidth(420);
        pane.setContent(form);

        ButtonType deleteType = new ButtonType("Supprimer", ButtonBar.ButtonData.LEFT);
        ButtonType cancelType = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType saveType = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(deleteType, cancelType, saveType);

        pane.lookupButton(saveType).getStyleClass().add("admin-btn-primary");
        Node deleteButton = pane.lookupButton(deleteType);
        deleteButton.getStyleClass().add("admin-btn-danger");

        // Enregistrer : validation avant fermeture.
        pane.lookupButton(saveType).addEventFilter(ActionEvent.ACTION, event -> {
            String problem = validate(name.getText().trim(), email.getText().trim(), account);
            if (problem != null) {
                showError(error, problem);
                event.consume();
            }
        });

        // Supprimer : message de confirmation ; le formulaire reste ouvert si on annule.
        deleteButton.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            if (confirmDelete(account, pane)) {
                accounts.remove(account);
                render();
                dialog.setResult(deleteType);
                dialog.close();
            }
        });

        final ComboBox<String> roleBox = role;
        dialog.showAndWait()
                .filter(type -> type == saveType)
                .ifPresent(type -> {
                    account.name = name.getText().trim();
                    account.email = email.getText().trim();
                    account.active = "Actif".equals(status.getValue());
                    if (roleBox != null) {
                        account.middle = roleBox.getValue();
                        account.chipStyle = chipFor(account.middle);
                        account.avatarStyle = avatarFor(account.middle);
                    }
                    render();
                });
    }

    /** Affiche la confirmation de suppression ; retourne true si l'admin confirme. */
    private boolean confirmDelete(Account account, Node owner) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        if (owner.getScene() != null) {
            alert.initOwner(owner.getScene().getWindow());
        }
        alert.setTitle("Confirmer la suppression");
        alert.setHeaderText("Supprimer " + account.name + " ?");
        alert.setContentText("Cette action est définitive : le compte de "
                + account.name + " sera supprimé. Voulez-vous continuer ?");

        ButtonType cancel = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType confirm = new ButtonType("Supprimer", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(cancel, confirm);

        DialogPane pane = alert.getDialogPane();
        pane.getStylesheets().addAll(getStylesheets());
        pane.getStyleClass().add("admin-dialog");
        pane.lookupButton(confirm).getStyleClass().add("admin-btn-danger");

        return alert.showAndWait().filter(type -> type == confirm).isPresent();
    }

    /* ------------------------------------------------------------------ */
    /* Recherche et filtres                                               */
    /* ------------------------------------------------------------------ */

    private Node buildToolbar(String searchPrompt) {
        search.setPromptText(searchPrompt);
        search.getStyleClass().add("admin-search-field");
        search.textProperty().addListener((obs, old, now) -> render());

        HBox searchBox = new HBox(8, AdminIcons.of(AdminIcons.SEARCH, 16, "admin-icon-muted"), search);
        searchBox.getStyleClass().add("admin-search");
        searchBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(searchBox, Priority.ALWAYS);
        HBox.setHgrow(search, Priority.ALWAYS);

        HBox bar = new HBox(12, searchBox);
        bar.getStyleClass().add("admin-toolbar");
        bar.setAlignment(Pos.CENTER_LEFT);

        if (withRoleFilter) {
            roleFilter.getItems().addAll(ALL_ROLES, "Admin", "Enseignant", "Apprenant");
            roleFilter.setValue(ALL_ROLES);
            bar.getChildren().add(styleFilter(roleFilter, "Filtrer les comptes par rôle"));
        }

        statusFilter.getItems().addAll(ALL_STATUS, "Actif", "Inactif");
        statusFilter.setValue(ALL_STATUS);
        bar.getChildren().add(styleFilter(statusFilter, "Filtrer les comptes par statut"));

        return bar;
    }

    private ComboBox<String> styleFilter(ComboBox<String> combo, String tooltip) {
        combo.getStyleClass().addAll("admin-combo", "admin-filter");
        combo.setPrefWidth(190);
        combo.setMinWidth(Region.USE_PREF_SIZE);
        combo.setTooltip(new Tooltip(tooltip));
        combo.valueProperty().addListener((obs, old, now) -> render());
        return combo;
    }

    /* ------------------------------------------------------------------ */
    /* Tableau                                                            */
    /* ------------------------------------------------------------------ */

    private Node buildTableCard() {
        table.getStyleClass().add("admin-table");
        table.setMaxWidth(Double.MAX_VALUE);

        double[] widths = hasMiddleColumn ? WIDTHS_WITH_MIDDLE : WIDTHS_NO_MIDDLE;
        for (double width : widths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setFillWidth(true);
            table.getColumnConstraints().add(column);
        }

        VBox card = new VBox(table);
        card.getStyleClass().addAll("admin-card", "admin-table-card");
        card.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    private void render() {
        table.getChildren().clear();

        for (int i = 0; i < columnTitles.length; i++) {
            Label header = new Label(columnTitles[i]);
            header.getStyleClass().add("admin-th");
            header.setMaxWidth(Double.MAX_VALUE);
            header.setMaxHeight(Double.MAX_VALUE);
            table.add(header, i, 0);
        }

        List<Account> visible = filtered();
        int row = 1;
        for (Account account : visible) {
            int col = 0;
            table.add(nameCell(account), col++, row);
            table.add(textCell(account.email), col++, row);
            if (hasMiddleColumn) {
                table.add(chipCell(account), col++, row);
            }
            table.add(statusCell(account), col++, row);
            table.add(actionsCell(account), col, row);
            row++;
        }

        if (visible.isEmpty()) {
            Label empty = new Label("Aucun compte ne correspond à ces filtres.");
            empty.getStyleClass().add("admin-empty");
            table.add(empty, 0, row, columnTitles.length, 1);
        }

        countChip.setText(withRoleFilter
                ? visible.size() + " / " + accounts.size()
                : String.valueOf(visible.size()));
    }

    private List<Account> filtered() {
        String query = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        String role = roleFilter.getValue();
        String status = statusFilter.getValue();

        List<Account> result = new ArrayList<>();
        for (Account account : accounts) {
            if (!query.isEmpty()
                    && !account.name.toLowerCase().contains(query)
                    && !account.email.toLowerCase().contains(query)
                    && !(hasMiddleColumn && account.middle.toLowerCase().contains(query))) {
                continue;
            }
            if (role != null && !role.equals(ALL_ROLES) && !account.middle.equals(role)) {
                continue;
            }
            if (status != null && !status.equals(ALL_STATUS)
                    && account.active != status.equals("Actif")) {
                continue;
            }
            result.add(account);
        }
        return result;
    }

    /**
     * Cellule de tableau uniforme : chaque cellule est un HBox qui remplit toute la
     * hauteur de la ligne, ce qui aligne les bordures (admin-td) d'une colonne à l'autre.
     */
    private HBox cell(Pos alignment, double spacing, Node... children) {
        HBox cell = new HBox(spacing, children);
        cell.setAlignment(alignment);
        cell.getStyleClass().add("admin-td");
        cell.setMaxWidth(Double.MAX_VALUE);
        cell.setMaxHeight(Double.MAX_VALUE);
        cell.setFillHeight(true);
        GridPane.setFillWidth(cell, true);
        GridPane.setFillHeight(cell, true);
        return cell;
    }

    private Node nameCell(Account account) {
        Label initials = new Label(account.initials());
        initials.getStyleClass().addAll("admin-avatar", account.avatarStyle);
        initials.setMinWidth(Region.USE_PREF_SIZE);

        Label name = new Label(account.name);
        name.getStyleClass().add("admin-cell-name");
        HBox.setHgrow(name, Priority.ALWAYS);
        name.setMaxWidth(Double.MAX_VALUE);

        return cell(Pos.CENTER_LEFT, 10, initials, name);
    }

    private Node textCell(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("admin-cell-muted");
        label.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(label, Priority.ALWAYS);

        return cell(Pos.CENTER_LEFT, 0, label);
    }

    private Node chipCell(Account account) {
        Label chip = new Label(account.middle);
        chip.getStyleClass().addAll("admin-cell-chip", account.chipStyle);
        chip.setMaxWidth(Region.USE_PREF_SIZE);
        chip.setMinWidth(Region.USE_PREF_SIZE);

        return cell(Pos.CENTER_LEFT, 0, chip);
    }

    private Node statusCell(Account account) {
        Label status = new Label(account.active ? "Actif" : "Inactif");
        status.getStyleClass().addAll("admin-status",
                account.active ? "admin-status-on" : "admin-status-off");
        status.setMinWidth(Region.USE_PREF_SIZE);

        return cell(Pos.CENTER_LEFT, 0, status);
    }

    private Node actionsCell(Account account) {
        HBox cell = cell(Pos.CENTER_LEFT, 8);

        // Premier bouton facultatif (« Modifier ») : absent si le libellé est vide.
        if (firstAction != null && !firstAction.isBlank()) {
            Button edit = new Button(firstAction);
            edit.getStyleClass().addAll("admin-btn-secondary", "admin-btn-sm");
            edit.setMinWidth(Region.USE_PREF_SIZE);
            edit.setTooltip(new Tooltip("Modifier ou supprimer le compte de " + account.name));
            edit.setOnAction(e -> openEditForm(account));
            cell.getChildren().add(edit);
        }

        Button toggle = new Button(account.active ? "Désactiver" : "Activer");
        toggle.getStyleClass().addAll("admin-btn-sm",
                account.active ? "admin-btn-danger" : "admin-btn-success");
        toggle.setMinWidth(Region.USE_PREF_SIZE);
        toggle.setTooltip(new Tooltip(account.active
                ? "Suspendre l'accès de " + account.name
                : "Réactiver l'accès de " + account.name));
        toggle.setOnAction(e -> {
            account.active = !account.active;
            render();
        });
        cell.getChildren().add(toggle);

        // Bouton « Supprimer » direct, avec message de confirmation.
        if (withDeleteButton) {
            Button delete = new Button("Supprimer");
            delete.getStyleClass().addAll("admin-btn-sm", "admin-btn-danger");
            delete.setMinWidth(Region.USE_PREF_SIZE);
            delete.setTooltip(new Tooltip("Supprimer le compte de " + account.name));
            delete.setOnAction(e -> {
                if (confirmDelete(account, delete)) {
                    accounts.remove(account);
                    render();
                }
            });
            cell.getChildren().add(delete);
        }

        return cell;
    }

    /* ------------------------------------------------------------------ */
    /* Champ de formulaire                                                */
    /* ------------------------------------------------------------------ */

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
}