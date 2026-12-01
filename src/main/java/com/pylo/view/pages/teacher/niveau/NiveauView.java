package com.pylo.view.pages.teacher.niveau;

import com.pylo.domain.assessment.Test;
import com.pylo.domain.learning.Niveau;
import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.CatalogueService;
import com.pylo.view.pages.teacher.common.NiveauStatus;
import com.pylo.view.pages.teacher.common.TeacherPage;
import com.pylo.view.pages.teacher.common.TeacherUi;
import com.pylo.view.pages.teacher.cours.CoursView;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.Effect;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Gestion des niveaux (Levels) — reproduction du prototype HTML PYLO :
 * en-tête éditorial, 3 cartes KPI de synthèse, filtres rapides,
 * cartes verticales réorganisables et aperçu étudiant.
 * (La frise « 01 Débutant · 02 Intermédiaire · 03 Avancé » a été supprimée.)
 */
public class NiveauView extends TeacherPage {

    static final String CSS_PATH = "/css/pages/teacher-level-edit.css";
    private static final String DRAG_PREFIX = "pylo-level:";

    private enum Filter { ALL, PUBLISHED, DRAFT }

    private final CatalogueService service = CatalogueService.getInstance();
    private Filter filter = Filter.ALL;

    public NiveauView() {
        getStyleClass().remove("page");
        showList();
    }

    @Override
    protected Node buildList(Label message) {
        List<Niveau> levels = loadSortedLevels();

        VBox listBox = new VBox(12);
        listBox.setFillWidth(true);
        listBox.setMaxWidth(Double.MAX_VALUE);

        Button btnAll = filterPill();
        Button btnPub = filterPill();
        Button btnDraft = filterPill();
        Label summary = lbl("", "lv-summary");

        Runnable refresh = () -> {
            updateCounters(levels, btnAll, btnPub, btnDraft, summary);
            toggleClass(btnAll, "active", filter == Filter.ALL);
            toggleClass(btnPub, "active", filter == Filter.PUBLISHED);
            toggleClass(btnDraft, "active", filter == Filter.DRAFT);
            renderRows(listBox, levels);
        };

        btnAll.setOnAction(e -> { filter = Filter.ALL; refresh.run(); });
        btnPub.setOnAction(e -> { filter = Filter.PUBLISHED; refresh.run(); });
        btnDraft.setOnAction(e -> { filter = Filter.DRAFT; refresh.run(); });

        refresh.run();

        VBox container = new VBox(18, buildListHeader(levels));
        if (message != null) {
            if (!message.managedProperty().isBound()) {
                message.managedProperty().bind(message.visibleProperty());
            }
            container.getChildren().add(message);
        }
        container.getChildren().addAll(
                buildKpiRow(levels),
                buildFilterBar(btnAll, btnPub, btnDraft, summary),
                listBox,
                buildQuickAdd());

        return wrapPage(container);
    }

    /* ===================== EN-TÊTE ÉDITORIAL ===================== */

    private HBox buildListHeader(List<Niveau> levels) {
        Label title = lbl("Levels", "lv-title");
        Label sub = lbl("Organisez les étapes de vos cours Python.", "lv-subtitle");
        sub.setWrapText(true);
        VBox copy = new VBox(5, title, sub);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Button previewBtn = btn("Aperçu étudiant", "fth-eye", "btn-secondary", () -> openStudentPreview(levels));
        Button addBtn = btn("Ajouter", "fth-plus", "btn-primary", () -> openForm(null));
        HBox right = new HBox(10, previewBtn, addBtn);
        right.setAlignment(Pos.CENTER_RIGHT);

        HBox header = new HBox(16, copy, right);
        header.setAlignment(Pos.BOTTOM_LEFT);
        header.getStyleClass().add("lv-header");
        return header;
    }

    /* ===================== SYNTHÈSE DU PARCOURS (3 KPI) ===================== */

    private GridPane buildKpiRow(List<Niveau> levels) {
        int total = levels.size();
        int published = 0, totalCourses = 0, totalEx = 0, totalTests = 0;
        Niveau nextVal = null;

        for (Niveau lvl : levels) {
            if (NiveauStatus.isComplete(lvl)) {
                published++;
            }
            totalCourses += countCourses(lvl);
            totalEx += countExercises(lvl);
            if (lvl.getTest() != null) {
                totalTests++;
            }
            if (nextVal == null && lvl.getDateFin() != null) {
                nextVal = lvl;
            }
        }
        int rate = total == 0 ? 0 : (int) Math.round((published * 100.0) / total);

        HBox kpi1 = kpiCard(
                "PUBLICATION DU PARCOURS",
                kpiInline(rate + "%", published + " / " + total + " publiés", "lv-kpi-accent"),
                null,
                "fth-check-circle", "lv-kpi-icon-violet");

        HBox kpi2 = kpiCard(
                "VOLUME PÉDAGOGIQUE",
                kpiInline(totalCourses + " cours", totalEx + " ex. · " + totalTests + (totalTests > 1 ? " tests" : " test"), "lv-kpi-sub"),
                null,
                "fth-layers", "lv-kpi-icon-yellow");

        String valDate = nextVal == null ? "Non définie" : nextVal.getDateFin().format(TeacherUi.DATE);
        String valLabel = nextVal == null ? "Aucune date cible" : safeName(nextVal);
        HBox kpi3 = kpiCard(
                "PROCHAINE VALIDATION",
                lbl(valDate, "lv-kpi-value-sm"),
                lbl(valLabel, "lv-kpi-sub-sm"),
                "fth-calendar", "lv-kpi-icon-dark");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }
        grid.add(kpi1, 0, 0);
        grid.add(kpi2, 1, 0);
        grid.add(kpi3, 2, 0);
        return grid;
    }

    private static HBox kpiInline(String main, String side, String sideClass) {
        HBox line = new HBox(8, lbl(main, "lv-kpi-value"), lbl(side, sideClass));
        line.setAlignment(Pos.BASELINE_LEFT);
        return line;
    }

    private static HBox kpiCard(String kicker, Node valueNode, Node subNode, String icon, String iconStyle) {
        VBox copy = new VBox(3, lbl(kicker, "lv-kpi-kicker"), valueNode);
        if (subNode != null) {
            copy.getChildren().add(subNode);
        }
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        StackPane badge = new StackPane(new FontIcon(icon));
        badge.getStyleClass().addAll("lv-kpi-icon", iconStyle);

        HBox card = new HBox(12, copy, badge);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("lv-kpi-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    /* ===================== BARRE DE FILTRES ===================== */

    private HBox buildFilterBar(Button btnAll, Button btnPub, Button btnDraft, Label summary) {
        HBox filters = new HBox(6, btnAll, btnPub, btnDraft);
        filters.setAlignment(Pos.CENTER_LEFT);

        FontIcon hintIcon = new FontIcon("fth-menu");
        hintIcon.getStyleClass().add("lv-hint-icon");
        HBox dragHint = new HBox(6, hintIcon, lbl("Glisser pour réorganiser", "lv-hint"));
        dragHint.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox right = new HBox(12, summary, lbl("|", "lv-hint-sep"), dragHint);
        right.setAlignment(Pos.CENTER_RIGHT);

        HBox bar = new HBox(12, filters, spacer, right);
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    /* ===================== LIGNES DES NIVEAUX (.level-row) ===================== */

    private void renderRows(VBox listBox, List<Niveau> all) {
        listBox.getChildren().clear();
        boolean canReorder = filter == Filter.ALL;

        List<Niveau> visible = new ArrayList<>();
        for (Niveau lvl : all) {
            boolean pub = NiveauStatus.isComplete(lvl);
            if ((filter == Filter.PUBLISHED && !pub) || (filter == Filter.DRAFT && pub)) {
                continue;
            }
            visible.add(lvl);
        }

        if (visible.isEmpty()) {
            listBox.getChildren().add(buildEmptyCard(all.isEmpty()));
            return;
        }
        for (Niveau lvl : visible) {
            listBox.getChildren().add(buildLevelRow(lvl, all.indexOf(lvl), all, canReorder));
        }
    }

    private HBox buildLevelRow(Niveau level, int index, List<Niveau> all, boolean canReorder) {
        boolean pub = NiveauStatus.isComplete(level);
        String stepStr = String.format("%02d", Math.max(1, index + 1));

        /* Poignée + flèches Monter / Descendre */
        FontIcon dragIc = new FontIcon("fth-more-vertical");
        dragIc.getStyleClass().add("lv-drag-icon");
        StackPane dragHandle = new StackPane(dragIc);
        dragHandle.setPadding(new Insets(2));
        dragHandle.setCursor(canReorder ? Cursor.OPEN_HAND : Cursor.DEFAULT);

        Button up = moveBtn("fth-chevron-up", "Monter", !canReorder || index <= 0, () -> reorder(all, index, index - 1));
        Button down = moveBtn("fth-chevron-down", "Descendre", !canReorder || index >= all.size() - 1, () -> reorder(all, index, index + 1));
        HBox reorderBox = new HBox(2, dragHandle, new VBox(1, up, down));
        reorderBox.setAlignment(Pos.CENTER_LEFT);

        /* Carré numéroté 40x40 bordé (01, 02, 03) */
        Label stepBox = lbl(stepStr, "lv-step-box", pub ? "lv-step-pub" : "lv-step-draft");

        /* Titre + dates Début / Validation + description */
        Label title = lbl(safeName(level), "lv-row-title");
        Label dates = lbl(formatRowDates(level), "lv-row-date");
        HBox titleLine = new HBox(8, title, dates);
        titleLine.setAlignment(Pos.CENTER_LEFT);

        Label desc = lbl(firstLine(level), "lv-row-desc");

        VBox copy = new VBox(3, titleLine, desc);
        copy.getStyleClass().add("lv-row-copy");
        copy.setMinWidth(0);
        copy.setOnMouseClicked(e -> openCourses(level));
        HBox.setHgrow(copy, Priority.ALWAYS);

        /* Droite : N cours · X ex. · Y test · Publié/Brouillon | Dupliquer / Modifier / Supprimer */
        Button coursBtn = btn(countCourses(level) + " cours", null, "lv-pill-btn", () -> openCourses(level));

        int ex = countExercises(level);
        int tests = level.getTest() == null ? 0 : 1;
        Label resBtn = lbl(ex + " ex. · " + tests + (tests > 1 ? " tests" : " test"),
                "lv-pill-btn", "lv-pill-btn-muted");
        resBtn.setCursor(Cursor.DEFAULT);

        Label statusPill = lbl(pub ? "Publié" : "Brouillon", "lv-status-pill", pub ? "lv-status-pub" : "lv-status-draft");
        statusPill.setMinWidth(Region.USE_PREF_SIZE);

        HBox actions = new HBox(4,
                iconBtn("fth-copy", "Dupliquer ce niveau", false, () -> duplicate(level, all)),
                iconBtn("fth-edit-2", "Modifier le niveau", false, () -> openForm(level)),
                iconBtn("fth-trash-2", "Supprimer le niveau", true, () -> delete(level)));
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.getStyleClass().add("lv-actions-sep");

        HBox right = new HBox(10, coursBtn, resBtn, statusPill, actions);
        right.setAlignment(Pos.CENTER_RIGHT);
        right.setMinWidth(Region.USE_PREF_SIZE);

        HBox row = new HBox(14, reorderBox, stepBox, copy, right);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("level-row");

        if (canReorder) {
            wireDrag(row, index, all);
        }
        return row;
    }

    private void wireDrag(HBox row, int index, List<Niveau> all) {
        row.setOnDragDetected(e -> {
            Dragboard db = row.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(DRAG_PREFIX + index);
            db.setContent(content);
            toggleClass(row, "dragging", true);
            e.consume();
        });
        row.setOnDragOver(e -> {
            Dragboard db = e.getDragboard();
            if (e.getGestureSource() != row && db.hasContent(DataFormat.PLAIN_TEXT)
                    && db.getString() != null && db.getString().startsWith(DRAG_PREFIX)) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        row.setOnDragEntered(e -> {
            if (e.getGestureSource() != row && e.getDragboard().hasString()
                    && e.getDragboard().getString().startsWith(DRAG_PREFIX)) {
                toggleClass(row, "drag-over", true);
            }
        });
        row.setOnDragExited(e -> toggleClass(row, "drag-over", false));
        row.setOnDragDropped(e -> {
            toggleClass(row, "drag-over", false);
            boolean ok = false;
            String data = e.getDragboard().getString();
            if (data != null && data.startsWith(DRAG_PREFIX)) {
                try {
                    int src = Integer.parseInt(data.substring(DRAG_PREFIX.length()));
                    if (src >= 0 && src < all.size() && src != index) {
                        reorder(all, src, index);
                        ok = true;
                    }
                } catch (NumberFormatException ignored) { }
            }
            e.setDropCompleted(ok);
            e.consume();
        });
        row.setOnDragDone(e -> {
            toggleClass(row, "dragging", false);
            toggleClass(row, "drag-over", false);
            e.consume();
        });
    }

    private VBox buildEmptyCard(boolean noLevels) {
        Label title = lbl(noLevels ? "Aucun niveau trouvé" : "Aucun niveau pour ce filtre", "lv-section-title");
        Label sub = lbl(noLevels
                ? "Créez votre premier palier pédagogique pour démarrer le parcours."
                : "Modifiez votre filtre ou créez un nouveau palier pédagogique.", "lv-subtitle");
        Button cta = btn(noLevels ? "Créer un niveau" : "Afficher tous les niveaux",
                noLevels ? "fth-plus" : "fth-x",
                noLevels ? "btn-primary" : "btn-secondary",
                () -> {
                    if (noLevels) {
                        openForm(null);
                    } else {
                        filter = Filter.ALL;
                        showList();
                    }
                });
        VBox box = new VBox(10, title, sub, cta);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(36));
        box.getStyleClass().add("pylo-card");
        return box;
    }

    private Button buildQuickAdd() {
        Button b = btn("Ajouter un palier au parcours", "fth-plus", "lv-quick-add", () -> openForm(null));
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    /* ===================== APERÇU ÉTUDIANT (SIMULATION APPRENANT) ===================== */

    private Node buildStudentPreviewView(List<Niveau> levels) {
        Label badge = lbl("SIMULATION APPRENANT", "lv-preview-badge");
        Label title = lbl("Parcours Python · S1 — Vue Étudiant", "lv-modal-title");
        Label sub = lbl("Seuls les niveaux et cours publiés sont accessibles aux apprenants.", "lv-modal-sub");
        sub.setWrapText(true);
        VBox headCopy = new VBox(5, badge, title, sub);
        headCopy.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(headCopy, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("lv-close-btn");
        closeBtn.setOnAction(e -> showList());

        HBox header = new HBox(12, headCopy, closeBtn);
        header.setAlignment(Pos.TOP_LEFT);
        header.getStyleClass().add("lv-modal-head");

        VBox rows = new VBox(10);
        if (levels.isEmpty()) {
            rows.getChildren().add(lbl("Aucun niveau à prévisualiser pour le moment.", "lv-hint"));
        } else {
            for (int i = 0; i < levels.size(); i++) {
                Niveau lvl = levels.get(i);
                boolean pub = NiveauStatus.isComplete(lvl);
                String stepStr = String.format("%02d", i + 1);

                Label step = lbl(stepStr, "lv-preview-step", pub ? "lv-preview-step-pub" : "lv-preview-step-locked");
                Label name = lbl(safeName(lvl), "lv-row-title");
                Label pill = lbl(pub ? "Accessible" : "Verrouillé (Brouillon)", "lv-status-pill",
                        pub ? "lv-status-pub" : "lv-status-draft");
                HBox top = new HBox(8, name, pill);
                top.setAlignment(Pos.CENTER_LEFT);

                VBox mid = new VBox(3, top, lbl(firstLine(lvl), "lv-row-desc"));
                mid.setMinWidth(0);
                HBox.setHgrow(mid, Priority.ALWAYS);

                int tests = lvl.getTest() == null ? 0 : 1;
                VBox stats = new VBox(2,
                        lbl(countCourses(lvl) + " cours", "lv-preview-stat"),
                        lbl(countExercises(lvl) + " ex. · " + tests + (tests > 1 ? " tests" : " test"), "lv-preview-stat-sub"));
                stats.setAlignment(Pos.CENTER_RIGHT);
                stats.setMinWidth(Region.USE_PREF_SIZE);

                HBox item = new HBox(14, step, mid, stats);
                item.setAlignment(Pos.CENTER_LEFT);
                item.getStyleClass().add("lv-preview-row");
                if (!pub) {
                    item.getStyleClass().add("lv-preview-row-locked");
                }
                rows.getChildren().add(item);
            }
        }

        HBox footer = new HBox(btn("Fermer l'aperçu", null, "btn-dark", this::showList));
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("lv-modal-footer");

        VBox card = new VBox(18, header, rows, footer);
        card.getStyleClass().add("lv-modal-card");
        card.setMaxWidth(680);
        card.setFillWidth(true);

        VBox root = new VBox(card);
        root.getStyleClass().addAll("page", "t-page", "lv-root", "lv-modal-wrap");
        root.setAlignment(Pos.TOP_CENTER);
        root.setFillWidth(true);
        attachStylesheet(root);
        return root;
    }

    /* ===================== ACTIONS MÉTIER ===================== */

    /**
     * Ouvre le formulaire niveau seul, centré, dans une fenêtre modale transparente :
     * la page Niveaux reste derrière (floue + assombrie), rien d'autre n'est affiché.
     */
    private void openForm(Niveau level) {
        int nextOrder = loadSortedLevels().stream().mapToInt(Niveau::getOrdre).max().orElse(0) + 1;

        FormDialog[] ref = new FormDialog[1];
        Runnable close = () -> {
            if (ref[0] != null) {
                ref[0].close();
            } else {
                showList();
            }
        };
        NiveauFormView view = new NiveauFormView(level, nextOrder, close, text -> {
            showList(text, false);       // la page se rafraîchit derrière…
            if (ref[0] != null) {
                ref[0].close();          // …pendant que le formulaire disparaît en fondu
            }
        });

        if (getScene() == null || getScene().getWindow() == null) {
            showModal(view);             // secours : ancien comportement
            return;
        }
        ref[0] = FormDialog.show(this, view);
    }

    private void openCourses(Niveau level) {
        NavigationService.getInstance().navigateTo(Route.COURSES_MANAGEMENT, () -> new CoursView(level));
    }

    private void openStudentPreview(List<Niveau> levels) {
        showView(buildStudentPreviewView(levels));
    }

    private void duplicate(Niveau level, List<Niveau> all) {
        int nextOrder = all.stream().mapToInt(Niveau::getOrdre).max().orElse(0) + 1;
        String copyName = safeName(level) + " (Copie)";
        String desc = level.getDescription() == null ? "" : level.getDescription();
        LocalDate start = level.getDateDebut() == null ? LocalDate.now() : level.getDateDebut();
        int duree = Math.max(1, level.getDuree());
        LocalDate end = level.getDateFin() == null ? start.plusDays(duree) : level.getDateFin();
        int seuil = (int) Math.round(level.getSeuilReussite());
        try {
            service.creerNiveau(TeacherUi.currentTeacher(), copyName, desc, nextOrder, start, end, seuil, duree);
            showList("Niveau « " + safeName(level) + " » dupliqué en brouillon.", false);
        } catch (RuntimeException ex) {
            showList(ex.getMessage() == null ? "Impossible de dupliquer ce niveau." : ex.getMessage(), true);
        }
    }

    private void reorder(List<Niveau> all, int from, int to) {
        if (from < 0 || to < 0 || from >= all.size() || to >= all.size() || from == to) {
            return;
        }
        List<Niveau> updated = new ArrayList<>(all);
        Niveau moved = updated.remove(from);
        updated.add(to, moved);
        try {
            for (int i = 0; i < updated.size(); i++) {
                Niveau n = updated.get(i);
                int target = i + 1;
                if (n.getOrdre() != target) {
                    service.modifierNiveau(n, n.getNom(), n.getDescription() == null ? "" : n.getDescription(),
                            target, n.getDateDebut(), n.getDateFin(), (int) Math.round(n.getSeuilReussite()), n.getDuree());
                }
            }
            showList("Ordre des niveaux mis à jour.", false);
        } catch (RuntimeException ex) {
            showList(ex.getMessage() == null ? "Impossible de réorganiser les niveaux." : ex.getMessage(), true);
        }
    }

    private void delete(Niveau level) {
        Test test = level.getTest();
        if (test != null && !test.getTentatives().isEmpty()) {
            showList("« " + safeName(level) + " » a déjà été tenté par des apprenants : il ne peut pas être supprimé.", true);
            return;
        }
        String content = countCourses(level) + " cours, " + countExercises(level)
                + " exercice(s) et le test de ce niveau seront aussi supprimés.";
        if (TeacherUi.confirm(this, "Supprimer le niveau", "Supprimer « " + safeName(level) + " » ? " + content, "Supprimer")) {
            service.supprimerNiveau(level);
            showList("Niveau « " + safeName(level) + " » supprimé.", false);
        }
    }

    /* ===================== FENÊTRE MODALE DU FORMULAIRE ===================== */

    /**
     * Fenêtre transparente posée exactement sur la fenêtre de l'application.
     * Elle ne contient que : un voile sombre + la carte du formulaire centrée.
     * Le flou (GaussianBlur) est appliqué à la racine de la fenêtre parente uniquement,
     * donc jamais au formulaire (qui vit dans une autre fenêtre).
     */
    static final class FormDialog {
        private static final Duration IN = Duration.millis(220);
        private static final Duration OUT = Duration.millis(160);
        private static final double BLUR_RADIUS = 8;

        private final Window owner;
        private final Parent ownerRoot;
        private final Effect previousEffect;
        private final GaussianBlur blur = new GaussianBlur(0);
        private final Stage stage = new Stage(StageStyle.TRANSPARENT);
        private final StackPane root = new StackPane();
        private final StackPane holder = new StackPane();
        private final ChangeListener<Number> boundsSync = (o, a, b) -> syncBounds();
        private Timeline anim;
        private boolean closing;

        static FormDialog show(Node ownerNode, Region form) {
            FormDialog dialog = new FormDialog(ownerNode, form);
            dialog.open();
            return dialog;
        }

        private FormDialog(Node ownerNode, Region form) {
            Scene ownerScene = ownerNode.getScene();
            owner = ownerScene.getWindow();
            ownerRoot = ownerScene.getRoot();
            previousEffect = ownerRoot.getEffect();

            /* Carte centrée ; marges latérales réduites sur petit écran */
            form.setMaxWidth(580);
            form.setMaxHeight(Region.USE_PREF_SIZE);
            holder.setAlignment(Pos.CENTER);
            holder.setPadding(new Insets(36, 16, 36, 16));
            holder.setStyle("-fx-background-color: transparent;");
            holder.getChildren().add(form);

            /* Défilement si l'écran est trop bas (la carte reste centrée sinon) */
            ScrollPane scroller = new ScrollPane(holder);
            scroller.setFitToWidth(true);
            scroller.setFitToHeight(true);
            scroller.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroller.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scroller.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

            root.getStyleClass().add("lv-vars");
            root.setStyle("-fx-background-color: rgba(20, 22, 30, 0.50);");
            root.getChildren().add(scroller);

            Scene scene = new Scene(root);
            scene.setFill(Color.TRANSPARENT);
            URL css = NiveauView.class.getResource(CSS_PATH);
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            }

            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setScene(scene);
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
            ownerRoot.setEffect(blur);

            stage.show();
            play(true, null);
        }

        void close() {
            if (closing) {
                return;
            }
            closing = true;
            play(false, () -> {
                owner.xProperty().removeListener(boundsSync);
                owner.yProperty().removeListener(boundsSync);
                owner.widthProperty().removeListener(boundsSync);
                owner.heightProperty().removeListener(boundsSync);
                ownerRoot.setEffect(previousEffect);     // supprime le flou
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
            stage.setWidth(s.getWidth());
            stage.setHeight(s.getHeight());
        }

        private void play(boolean show, Runnable done) {
            if (anim != null) {
                anim.stop();
            }
            double t = show ? 1 : 0;
            Interpolator ip = show ? Interpolator.SPLINE(0.2, 0.8, 0.2, 1) : Interpolator.EASE_IN;
            anim = new Timeline(new KeyFrame(show ? IN : OUT,
                    new KeyValue(blur.radiusProperty(), BLUR_RADIUS * t, ip),
                    new KeyValue(root.opacityProperty(), t, ip),
                    new KeyValue(holder.translateYProperty(), (1 - t) * 18, ip),
                    new KeyValue(holder.scaleXProperty(), 0.97 + 0.03 * t, ip),
                    new KeyValue(holder.scaleYProperty(), 0.97 + 0.03 * t, ip)));
            if (done != null) {
                anim.setOnFinished(e -> done.run());
            }
            anim.play();
        }
    }

    /* ===================== UTILITAIRES ===================== */

    private static VBox wrapPage(VBox container) {
        container.getStyleClass().add("lv-container");
        container.setMaxWidth(Double.MAX_VALUE);
        container.setFillWidth(true);

        VBox root = new VBox(container);
        root.getStyleClass().add("lv-root");
        root.setAlignment(Pos.TOP_CENTER);
        root.setFillWidth(true);
        root.setMaxWidth(Double.MAX_VALUE);
        attachStylesheet(root);
        return root;
    }

    private static void attachStylesheet(Region root) {
        URL css = NiveauView.class.getResource(CSS_PATH);
        if (css != null) {
            root.getStylesheets().add(css.toExternalForm());
        }
    }

    private void updateCounters(List<Niveau> levels, Button all, Button pub, Button draft, Label summary) {
        int published = 0, exercises = 0, tests = 0;
        for (Niveau lvl : levels) {
            if (NiveauStatus.isComplete(lvl)) {
                published++;
            }
            exercises += countExercises(lvl);
            if (lvl.getTest() != null) {
                tests++;
            }
        }
        all.setText("Tous (" + levels.size() + ")");
        pub.setText("Publiés (" + published + ")");
        draft.setText("Brouillons (" + (levels.size() - published) + ")");
        summary.setText(exercises + (exercises > 1 ? " exercices" : " exercice") + " · "
                + tests + (tests > 1 ? " tests" : " test") + " au total");
    }

    private List<Niveau> loadSortedLevels() {
        List<Niveau> raw = service.findNiveaux(TeacherUi.currentTeacher());
        List<Niveau> list = raw == null ? new ArrayList<>() : new ArrayList<>(raw);
        list.sort(Comparator.comparingInt(Niveau::getOrdre));
        return list;
    }

    private static Button filterPill() {
        Button b = new Button();
        b.getStyleClass().add("filter-pill");
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    private static Button btn(String text, String icon, String style, Runnable action) {
        Button b = new Button(text);
        if (icon != null) {
            b.setGraphic(new FontIcon(icon));
            b.setGraphicTextGap(7);
        }
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.getStyleClass().add(style);
        b.setOnAction(e -> action.run());
        return b;
    }

    private static Button moveBtn(String icon, String tip, boolean disabled, Runnable action) {
        Button b = new Button();
        b.setGraphic(new FontIcon(icon));
        b.getStyleClass().add("lv-move-btn");
        b.setDisable(disabled);
        b.setTooltip(new Tooltip(tip));
        b.setOnAction(e -> action.run());
        return b;
    }

    private static Button iconBtn(String icon, String tip, boolean del, Runnable action) {
        Button b = new Button();
        b.setGraphic(new FontIcon(icon));
        b.getStyleClass().add("lv-icon-btn");
        if (del) {
            b.getStyleClass().add("lv-icon-btn-del");
        }
        b.setTooltip(new Tooltip(tip));
        b.setOnAction(e -> action.run());
        return b;
    }

    private static Label lbl(String text, String... classes) {
        Label l = new Label(text);
        l.getStyleClass().addAll(classes);
        return l;
    }

    private static void toggleClass(Node n, String cls, boolean enabled) {
        if (enabled) {
            if (!n.getStyleClass().contains(cls)) {
                n.getStyleClass().add(cls);
            }
        } else {
            n.getStyleClass().remove(cls);
        }
    }

    private static String formatShortDate(LocalDate d) {
        return d == null ? "—" : d.format(TeacherUi.DATE);
    }

    private static String formatRowDates(Niveau l) {
        String s = "· Début " + formatShortDate(l.getDateDebut());
        if (l.getDateFin() != null) {
            s += " · Validation " + formatShortDate(l.getDateFin());
        }
        return s;
    }

    private static String firstLine(Niveau l) {
        String d = l.getDescription();
        return d == null || d.isBlank() ? "Aucune description" : d.strip().split("\\R", 2)[0];
    }

    private static String safeName(Niveau l) {
        return l.getNom() == null || l.getNom().isBlank() ? "Sans nom" : l.getNom();
    }

    private static int countCourses(Niveau l) { return l.getCours() == null ? 0 : l.getCours().size(); }
    private static int countExercises(Niveau l) { return l.getExercices() == null ? 0 : l.getExercices().size(); }
}