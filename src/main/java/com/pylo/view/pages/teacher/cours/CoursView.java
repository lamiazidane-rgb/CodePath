package com.pylo.view.pages.teacher.cours;

import com.pylo.domain.assessment.Test;
import com.pylo.domain.learning.Cours;
import com.pylo.domain.learning.Cours.Chapitre;
import com.pylo.domain.learning.Cours.Lecon;
import com.pylo.domain.learning.Cours.StatutCours;
import com.pylo.domain.learning.Exercice;
import com.pylo.domain.learning.Niveau;
import com.pylo.service.CatalogueService;
import com.pylo.view.pages.teacher.common.TeacherPage;
import com.pylo.view.pages.teacher.common.TeacherUi;
import com.pylo.view.pages.teacher.exercice.ExerciceFormView;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.Effect;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Module « Gestion des cours (Courses) » — fidèle au prototype HTML PYLO et complété
 * par la charte partagée des niveaux.
 * Regroupe : Catalogue en grille, Page Détails du cours (programme, chapitres/leçons,
 * vérification & publication) et point de navigation unique {@link CoursFlow}.
 */
public class CoursView extends TeacherPage {

    static final String CSS_PATH = "/css/pages/teacher-courses.css";
    static final String DEFAULT_COVER = "/images/courses/default-course.jpg";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private enum Filter { ALL, PUBLISHED, DRAFT }

    private static final class LevelOption {
        final Niveau level;
        final String label;

        LevelOption(Niveau level, String label) {
            this.level = level;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final Comparator<Cours> ORDER = Comparator
            .comparingInt((Cours c) -> c.getNiveau() == null ? 0 : c.getNiveau().getOrdre())
            .thenComparingInt(Cours::getOrdre);

    private final CatalogueService service = CatalogueService.getInstance();
    private final CoursFlow flow = new CoursFlow(
            this::showView, this::showModal, this::closeModal, this::isModalOpen,
            this::showList, this::showList, this::buildCourseDetail,
            () -> CoursView.this);
    private Filter filter = Filter.ALL;
    private Niveau levelFilter;

    public CoursView() {
        this(null);
    }

    public CoursView(Niveau level) {
        getStyleClass().remove("page");
        this.levelFilter = level;
        showList();
    }

    /* ===================== 1. CATALOGUE DES COURS ===================== */

    @Override
    protected Node buildList(Label message) {
        List<Niveau> rawLevels = service.findNiveaux(TeacherUi.currentTeacher());
        List<Niveau> levels = rawLevels == null ? new ArrayList<>() : new ArrayList<>(rawLevels);
        levels.sort(Comparator.comparingInt(Niveau::getOrdre));

        List<Cours> rawCourses = service.findCours(TeacherUi.currentTeacher());
        List<Cours> courses = rawCourses == null ? new ArrayList<>() : new ArrayList<>(rawCourses);

        ComboBox<LevelOption> levelBox = new ComboBox<>();
        levelBox.getStyleClass().add("pylo-select");
        levelBox.setMinWidth(230);
        levelBox.getItems().add(new LevelOption(null, "Tous les niveaux"));
        for (Niveau n : levels) {
            levelBox.getItems().add(new LevelOption(n, TeacherUi.levelLabel(n)));
        }
        int selectedIdx = levelFilter == null ? 0 : Math.max(0, levels.indexOf(levelFilter) + 1);
        levelBox.getSelectionModel().select(selectedIdx);
        hookPopup(levelBox);

        Button btnAll = filterPill("Tous");
        Button btnPub = filterPill("Publiés");
        Button btnDraft = filterPill("Brouillons");

        GridPane grid = createGrid(3, 20, 20);
        grid.setMaxWidth(Double.MAX_VALUE);

        Runnable refresh = () -> {
            toggleClass(btnAll, "active", filter == Filter.ALL);
            toggleClass(btnPub, "active", filter == Filter.PUBLISHED);
            toggleClass(btnDraft, "active", filter == Filter.DRAFT);

            List<Cours> visible = new ArrayList<>();
            for (Cours c : courses) {
                boolean matchLevel = levelFilter == null || levelFilter.equals(c.getNiveau());
                boolean matchStatus = filter == Filter.ALL
                        || (filter == Filter.PUBLISHED && c.getStatut() == StatutCours.PUBLIE)
                        || (filter == Filter.DRAFT && c.getStatut() == StatutCours.BROUILLON);
                if (matchLevel && matchStatus) {
                    visible.add(c);
                }
            }
            visible.sort(ORDER);

            grid.getChildren().clear();
            if (visible.isEmpty()) {
                Node empty = buildEmptyCatalog(levels.isEmpty(), courses.isEmpty());
                GridPane.setColumnSpan(empty, 3);
                grid.add(empty, 0, 0);
                return;
            }
            for (int i = 0; i < visible.size(); i++) {
                grid.add(buildCourseCard(visible.get(i)), i % 3, i / 3);
            }
        };

        btnAll.setOnAction(e -> { filter = Filter.ALL; refresh.run(); });
        btnPub.setOnAction(e -> { filter = Filter.PUBLISHED; refresh.run(); });
        btnDraft.setOnAction(e -> { filter = Filter.DRAFT; refresh.run(); });
        levelBox.valueProperty().addListener((o, a, b) -> {
            levelFilter = b == null ? null : b.level;
            refresh.run();
        });
        refresh.run();

        VBox headCopy = new VBox(5,
                lbl("Gestion des cours (Courses)", "cr-title", "lv-title"),
                wrap(lbl("Regroupez vos leçons par thème et associez chaque cours à un niveau.",
                        "cr-subtitle", "lv-subtitle")));
        HBox.setHgrow(headCopy, Priority.ALWAYS);

        HBox header = new HBox(16, headCopy, btn("+ Ajouter un cours", null, "btn-primary",
                () -> flow.form(null, levelFilter)));
        header.setAlignment(Pos.BOTTOM_LEFT);
        header.getStyleClass().addAll("cr-header", "lv-header");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox filterBar = new HBox(12,
                lbl("Filtrer par niveau :", "cr-filter-label"),
                levelBox,
                spacer,
                new HBox(6, btnAll, btnPub, btnDraft));
        filterBar.setAlignment(Pos.CENTER_LEFT);

        VBox container = new VBox(20, header);
        if (message != null) {
            if (!message.managedProperty().isBound()) {
                message.managedProperty().bind(message.visibleProperty());
            }
            container.getChildren().add(message);
        }
        container.getChildren().addAll(filterBar, grid);
        return wrapPage(container);
    }

    private VBox buildCourseCard(Cours course) {
        Label levelBadge = lbl(TeacherUi.levelLabel(course.getNiveau()), "cr-badge-level");
        Label statusBadge = statusBadge(course.getStatut(), false);

        StackPane top = new StackPane(cover(course.getImageCouverture(), 144, true), levelBadge, statusBadge);
        StackPane.setAlignment(levelBadge, Pos.TOP_LEFT);
        StackPane.setMargin(levelBadge, new Insets(10));
        StackPane.setAlignment(statusBadge, Pos.TOP_RIGHT);
        StackPane.setMargin(statusBadge, new Insets(10));
        top.setCursor(Cursor.HAND);
        top.setOnMouseClicked(e -> flow.detail(course));

        String hours = formatHours(course.dureeTotaleMinutes() > 0 ? course.dureeTotaleMinutes() : course.getDureeMinutes());
        Label meta = lbl("Ordre #" + course.getOrdre() + " · " + course.nombreLecons() + " leçon(s) · " + hours, "cr-card-meta");
        Label name = wrap(lbl(course.getTitre(), "cr-card-title"));
        name.setOnMouseClicked(e -> flow.detail(course));

        Label desc = wrap(lbl(orDefault(course.getDescription(), "Aucune description"), "cr-card-desc"));
        desc.setMinHeight(36);
        desc.setPrefHeight(36);
        desc.setMaxHeight(36);

        VBox body = new VBox(6, meta, name, desc);
        body.getStyleClass().add("cr-card-body");

        Button del = new Button("✕");
        del.getStyleClass().add("cr-del-btn");
        del.setTooltip(new Tooltip("Supprimer le cours"));
        del.setOnAction(e -> deleteCourse(course));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox footer = new HBox(8,
                btn("Ouvrir le cours", null, "btn-primary", () -> flow.detail(course)),
                spacer,
                btn("Modifier", null, "btn-secondary", () -> flow.form(course)),
                del);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("cr-card-footer");

        VBox card = new VBox(0, top, body, footer);
        card.getStyleClass().add("cr-card");
        card.setFillWidth(true);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox buildEmptyCatalog(boolean noLevels, boolean noCourses) {
        String title = noLevels ? "Aucun niveau disponible"
                : noCourses ? "Aucun cours pour le moment" : "Aucun cours pour ce filtre";
        String sub = noLevels
                ? "Créez d'abord un niveau dans « Gestion des niveaux » : un cours appartient toujours à un niveau."
                : noCourses ? "Créez votre premier cours pour commencer à ajouter des leçons."
                : "Modifiez le niveau ou le statut, ou créez un nouveau cours.";
        VBox box = new VBox(10, lbl(title, "cr-section-title"), wrap(lbl(sub, "cr-subtitle")));
        if (!noLevels) {
            box.getChildren().add(btn("+ Ajouter un cours", null, "btn-primary",
                    () -> flow.form(null, levelFilter)));
        }
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(36));
        box.getStyleClass().add("pylo-card");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private void deleteCourse(Cours course) {
        if (TeacherUi.confirm(this, "Supprimer le cours",
                "Supprimer le cours « " + course.getTitre() + " » avec ses leçons ?", "Supprimer")) {
            service.supprimerCours(course);
            showList("Cours « " + course.getTitre() + " » supprimé.", false);
        }
    }

    /* ===================== 2. PAGE DÉTAILS DU COURS ===================== */

    private Node buildCourseDetail(Cours course, String info) {
        Label banner = new Label();
        banner.setWrapText(true);
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.managedProperty().bind(banner.visibleProperty());
        if (info == null || info.isBlank()) {
            banner.setVisible(false);
        } else {
            showBanner(banner, info, false);
        }

        /* Barre supérieure : Retour aux cours + Prévisualiser + Publier / Draft */
        Button backLink = new Button("← Retour aux cours");
        backLink.getStyleClass().add("cr-link-btn");
        backLink.setOnAction(e -> flow.list());

        HBox crumb = new HBox(8, backLink, lbl("/", "cr-subtle"), lbl("Détails du cours", "cr-muted"));
        crumb.setAlignment(Pos.CENTER_LEFT);

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        Button previewBtn = btn("Prévisualiser le cours", "fth-eye", "btn-secondary",
                () -> flow.previewCourse(course, () -> flow.detail(course)));
        Button publishBtn = course.getStatut() == StatutCours.PUBLIE
                ? btn("Repasser en Draft", null, "btn-secondary", () -> changeCourseStatus(course, StatutCours.BROUILLON, banner))
                : btn("Publier le cours", null, "btn-primary", () -> changeCourseStatus(course, StatutCours.PUBLIE, banner));

        HBox topBar = new HBox(10, crumb, topSpacer, previewBtn, publishBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);

        /* Carte d'informations du cours */
        HBox infoCard = buildDetailInfoCard(course, banner);

        /* Carte Programme du cours (Leçons + Chapitres) */
        VBox programCard = buildProgramCard(course, banner);

        /* Grille inférieure : Vérification & Publication | Exercices & Test du niveau */
        GridPane bottomGrid = createGrid(2, 18, 18);
        bottomGrid.add(buildPublicationCard(course, banner), 0, 0);
        bottomGrid.add(buildLevelAssessmentsCard(course), 1, 0);

        VBox container = new VBox(18, topBar, banner, infoCard, programCard, bottomGrid);
        return wrapPage(container);
    }

    private HBox buildDetailInfoCard(Cours course, Label banner) {
        Button replaceOverlay = new Button("Remplacer l'image");
        replaceOverlay.getStyleClass().add("cr-cover-overlay");
        replaceOverlay.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        replaceOverlay.setOnAction(e -> replaceCoverQuick(course));

        StackPane coverPane = new StackPane(cover(course.getImageCouverture(), 116, false), replaceOverlay);
        coverPane.setMinSize(184, 116);
        coverPane.setPrefSize(184, 116);
        coverPane.setMaxSize(184, 116);

        Label levelChip = lbl("Niveau " + TeacherUi.levelLabel(course.getNiveau()), "cr-badge", "cr-badge-pub");
        Label statusChip = statusBadge(course.getStatut(), true);
        String hours = formatHours(course.dureeTotaleMinutes() > 0 ? course.dureeTotaleMinutes() : course.getDureeMinutes());
        Label meta = lbl("Ordre #" + course.getOrdre() + " · " + hours + " · Modifié le " + formatDate(course.getDateModification()), "cr-subtle");
        HBox chips = new HBox(8, levelChip, statusChip, meta);
        chips.setAlignment(Pos.CENTER_LEFT);

        Label title = wrap(lbl(course.getTitre(), "cr-detail-title", "lv-title"));
        Label desc = wrap(lbl(orDefault(course.getDescription(), "Aucune description"), "cr-muted"));

        Button imgLink = new Button("Changer l'image");
        imgLink.getStyleClass().add("cr-link-btn");
        imgLink.setOnAction(e -> replaceCoverQuick(course));

        Button editLink = new Button("Modifier les informations");
        editLink.getStyleClass().add("cr-link-muted");
        editLink.setOnAction(e -> flow.form(course));

        HBox links = new HBox(10, imgLink, lbl("·", "cr-subtle"), editLink);
        links.setAlignment(Pos.CENTER_LEFT);

        VBox copy = new VBox(8, chips, title, desc, links);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox card = new HBox(20, coverPane, copy);
        card.setAlignment(Pos.TOP_LEFT);
        card.getStyleClass().addAll("pylo-card", "cr-detail-info");
        return card;
    }

    private void replaceCoverQuick(Cours course) {
        chooseFile(this, "Image de couverture", "*.png", "*.jpg", "*.jpeg", "*.gif").ifPresent(file -> {
            course.setImageCouverture(file.getAbsolutePath());
            flow.save(course);
            flow.detail(course, "Image de couverture mise à jour.");
        });
    }

    private VBox buildProgramCard(Cours course, Label banner) {
        List<Chapitre> chapters = new ArrayList<>(course.getChapitres());
        chapters.sort(Comparator.comparingInt(Chapitre::getOrdre));
        int totalLessons = course.nombreLecons();

        VBox titleBox = new VBox(2,
                lbl("PROGRAMME DU COURS", "cr-section-kicker"),
                lbl("Leçons (" + totalLessons + ")", "cr-section-title"));
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        Button addChapterBtn = btn("+ Chapitre", null, "btn-secondary", () -> addOrEditChapter(course, null));
        Button addLessonBtn = btn("+ Ajouter une leçon", null, "btn-primary", () -> addLessonQuick(course));

        HBox head = new HBox(10, titleBox, addChapterBtn, addLessonBtn);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("cr-prog-head");

        VBox card = new VBox(0, head);
        card.getStyleClass().add("pylo-card");

        if (totalLessons == 0 && chapters.size() <= 1) {
            VBox empty = new VBox(10,
                    lbl("0", "cr-empty-badge"),
                    lbl("Aucune leçon pour le moment", "cr-section-title"),
                    wrap(lbl("Commencez par ajouter la première leçon (titre, ordre, durée, objectif, contenu pédagogique et exemples Python).", "cr-muted")),
                    btn("+ Ajouter une leçon", null, "btn-primary", () -> addLessonQuick(course)));
            empty.setAlignment(Pos.CENTER);
            empty.setPadding(new Insets(36));
            card.getChildren().add(empty);
            return card;
        }

        boolean showChapterHeaders = chapters.size() > 1;
        int globalIndex = 0;
        for (int cIdx = 0; cIdx < chapters.size(); cIdx++) {
            Chapitre ch = chapters.get(cIdx);
            if (showChapterHeaders) {
                card.getChildren().add(buildChapterBar(course, ch, cIdx == 0, cIdx == chapters.size() - 1));
            }
            List<Lecon> lessons = new ArrayList<>(ch.getLecons());
            lessons.sort(Comparator.comparingInt(Lecon::getOrdre));
            if (lessons.isEmpty() && showChapterHeaders) {
                Label emptyCh = lbl("Aucune leçon dans ce chapitre.", "cr-subtle");
                emptyCh.setPadding(new Insets(12, 20, 12, 20));
                card.getChildren().add(emptyCh);
            }
            for (int lIdx = 0; lIdx < lessons.size(); lIdx++) {
                globalIndex++;
                card.getChildren().add(buildLessonRow(course, ch, lessons.get(lIdx), globalIndex,
                        lIdx == 0, lIdx == lessons.size() - 1));
            }
        }

        Region footSpacer = new Region();
        HBox.setHgrow(footSpacer, Priority.ALWAYS);
        HBox foot = new HBox(12,
                btn("+ Ajouter une leçon", null, "btn-secondary", () -> addLessonQuick(course)),
                footSpacer,
                lbl("Règle PYLO : Niveau ➔ Cours ➔ Leçons ➔ Exercices ➔ Test", "cr-subtle"));
        foot.setAlignment(Pos.CENTER_LEFT);
        foot.getStyleClass().add("cr-prog-foot");
        card.getChildren().add(foot);
        return card;
    }

    private HBox buildChapterBar(Cours course, Chapitre chapter, boolean first, boolean last) {
        Label title = lbl("Chapitre " + chapter.getOrdre() + " — " + chapter.getTitre(), "cr-chapter-title");
        Label count = lbl(chapter.getLecons().size() + " leçon(s)", "cr-subtle");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addHere = btn("+ Leçon", null, "btn-secondary", () -> flow.lessonEditor(course, chapter, null));
        addHere.getStyleClass().add("btn-sm");

        HBox bar = new HBox(8, title, count, spacer,
                addHere,
                iconBtn("fth-chevron-up", "Monter le chapitre", first, false, () -> moveChapter(course, chapter, -1)),
                iconBtn("fth-chevron-down", "Descendre le chapitre", last, false, () -> moveChapter(course, chapter, 1)),
                iconBtn("fth-edit-2", "Renommer le chapitre", false, false, () -> addOrEditChapter(course, chapter)),
                iconBtn("fth-trash-2", "Supprimer le chapitre", false, true, () -> deleteChapter(course, chapter)));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("cr-chapter-bar");
        return bar;
    }

    private HBox buildLessonRow(Cours course, Chapitre chapter, Lecon lesson, int num, boolean first, boolean last) {
        boolean pub = course.getStatut() == StatutCours.PUBLIE;
        Label numBox = lbl(String.valueOf(num), "cr-lesson-num", pub ? "cr-lesson-num-pub" : "cr-lesson-num-draft");

        Label title = lbl(num + ". " + lesson.getTitre(), "cr-lesson-title");
        String meta = duration(lesson.getDureeMinutes()) + " · "
                + lesson.getExemples().size() + " exemple(s) · "
                + lesson.getRessources().size() + " ressource(s) · "
                + (pub ? "Publié" : "Brouillon");
        VBox copy = new VBox(2, title, lbl(meta, "cr-lesson-meta"));
        copy.setCursor(Cursor.HAND);
        copy.setOnMouseClicked(e -> flow.lessonEditor(course, chapter, lesson));
        HBox.setHgrow(copy, Priority.ALWAYS);

        Button previewBtn = btn("Aperçu", "fth-eye", "btn-secondary",
                () -> flow.previewLesson(lesson, () -> flow.detail(course)));
        previewBtn.getStyleClass().add("btn-sm");

        Button editBtn = btn("Modifier", null, "btn-secondary",
                () -> flow.lessonEditor(course, chapter, lesson));
        editBtn.getStyleClass().add("btn-sm");

        HBox row = new HBox(10,
                numBox,
                copy,
                iconBtn("fth-chevron-up", "Monter la leçon", first, false, () -> moveLesson(course, chapter, lesson, -1)),
                iconBtn("fth-chevron-down", "Descendre la leçon", last, false, () -> moveLesson(course, chapter, lesson, 1)),
                previewBtn,
                editBtn,
                iconBtn("fth-trash-2", "Supprimer la leçon", false, true, () -> deleteLesson(course, chapter, lesson)));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("cr-lesson-row");
        return row;
    }

    private VBox buildPublicationCard(Cours course, Label banner) {
        List<String> problems = course.verifierPublication();
        VBox checkBox = new VBox(5);
        if (problems.isEmpty()) {
            Label ok = lbl("✓ Le cours est complet et prêt à être publié.", "cr-check-ok");
            ok.setMaxWidth(Double.MAX_VALUE);
            checkBox.getChildren().add(ok);
        } else {
            checkBox.getStyleClass().add("cr-check-warn");
            checkBox.getChildren().add(lbl("À corriger avant la publication :", "cr-chapter-title"));
            for (String p : problems) {
                checkBox.getChildren().add(wrap(lbl("• " + p, "cr-muted")));
            }
        }

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_LEFT);
        if (course.getStatut() == StatutCours.BROUILLON) {
            Button pub = btn("Publier le cours", "fth-upload-cloud", "btn-primary",
                    () -> changeCourseStatus(course, StatutCours.PUBLIE, banner));
            pub.setDisable(!problems.isEmpty());
            actions.getChildren().add(pub);
        } else if (course.getStatut() == StatutCours.PUBLIE) {
            actions.getChildren().add(btn("Repasser en brouillon", "fth-edit-3", "btn-secondary",
                    () -> changeCourseStatus(course, StatutCours.BROUILLON, banner)));
        } else {
            actions.getChildren().add(btn("Restaurer en brouillon", "fth-rotate-ccw", "btn-secondary",
                    () -> changeCourseStatus(course, StatutCours.BROUILLON, banner)));
        }
        if (course.getStatut() != StatutCours.ARCHIVE) {
            actions.getChildren().add(btn("Archiver", "fth-archive", "btn-secondary",
                    () -> changeCourseStatus(course, StatutCours.ARCHIVE, banner)));
        }

        VBox card = new VBox(12,
                new VBox(2, lbl("PUBLICATION", "cr-section-kicker"), lbl("Vérification et publication", "cr-section-title")),
                checkBox,
                actions);
        card.getStyleClass().addAll("pylo-card", "cr-sub-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox buildLevelAssessmentsCard(Cours course) {
        Niveau lvl = course.getNiveau();
        Test test = lvl == null ? null : lvl.getTest();
        int qCount = test == null || test.getQuestions() == null ? 0 : test.getQuestions().size();

        List<Exercice> exercises = service.findExercices(course);
        VBox exerciseRows = new VBox(8);
        if (exercises.isEmpty()) {
            exerciseRows.getChildren().add(lbl("Aucun exercice dans ce cours.", "cr-subtle"));
        } else {
            for (Exercice exercise : exercises) {
                String detail = exercise.getQuestions().size() + " question(s) · "
                        + exercise.getDureeMinutes() + " min · "
                        + TeacherUi.number(exercise.getBareme()) + " points";
                HBox row = new HBox(10,
                        new VBox(2,
                                lbl(exercise.getTitre(), "cr-chapter-title"),
                                lbl(detail, "cr-subtle")),
                        spacer(),
                        lbl(exercise.isPublie() ? "Publié" : "Brouillon", "cr-badge",
                                exercise.isPublie() ? "cr-badge-pub" : "cr-badge-draft"));
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("cr-sub-row");
                exerciseRows.getChildren().add(row);
            }
        }

        Button addExercise = btn("Ajouter un exercice", "fth-plus", "btn-primary",
                () -> flow.openModal(new ExerciceFormView(course, null,
                        () -> flow.detail(course),
                        text -> flow.detail(course, text))));
        HBox exerciseHeader = new HBox(10,
                new VBox(2, lbl("Exercices de ce cours", "cr-chapter-title"),
                        lbl(exercises.size() + " exercice(s)", "cr-subtle")),
                spacer(),
                addExercise);
        exerciseHeader.setAlignment(Pos.CENTER_LEFT);

        HBox testRow = new HBox(10,
                new VBox(2, lbl("Test d'évaluation", "cr-chapter-title"),
                        lbl(test == null ? "Aucun test associé à ce niveau"
                                : qCount + " question(s) · Seuil " + Math.round(lvl.getSeuilReussite()) + " %", "cr-subtle")),
                spacer(),
                lbl(test == null ? "Draft" : "Actif", "cr-badge", test == null ? "cr-badge-draft" : "cr-badge-pub"));
        testRow.setAlignment(Pos.CENTER_LEFT);
        testRow.getStyleClass().add("cr-sub-row");

        VBox card = new VBox(10,
                new VBox(2, lbl("PRATIQUE & ÉVALUATION", "cr-section-kicker"),
                        lbl("Exercices du cours et évaluation du niveau", "cr-section-title")),
                exerciseHeader,
                exerciseRows,
                testRow);
        card.getStyleClass().addAll("pylo-card", "cr-sub-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    /* ===================== ACTIONS DÉTAILS ===================== */

    private void addLessonQuick(Cours course) {
        Chapitre target;
        if (course.getChapitres().isEmpty()) {
            target = new Chapitre(Cours.nouvelId(), "Programme du cours", null, null, 1, 0);
            course.ajouterChapitre(target);
            flow.save(course);
        } else {
            List<Chapitre> sorted = new ArrayList<>(course.getChapitres());
            sorted.sort(Comparator.comparingInt(Chapitre::getOrdre));
            target = sorted.get(sorted.size() - 1);
        }
        flow.lessonEditor(course, target, null);
    }

    private void addOrEditChapter(Cours course, Chapitre existing) {
        flow.openModal(CoursFormView.chapterForm(course, existing,
                () -> flow.detail(course),
                message -> {
                    flow.save(course);
                    flow.detail(course, message);
                }));
    }

    private void moveChapter(Cours course, Chapitre chapter, int delta) {
        course.deplacerChapitre(chapter, delta);
        flow.save(course);
        flow.detail(course, "Ordre des chapitres mis à jour.");
    }

    private void deleteChapter(Cours course, Chapitre chapter) {
        if (TeacherUi.confirm(this, "Supprimer le chapitre",
                "Supprimer le chapitre « " + chapter.getTitre() + " » et ses leçons ?", "Supprimer")) {
            course.retirerChapitre(chapter);
            flow.save(course);
            flow.detail(course, "Chapitre « " + chapter.getTitre() + " » supprimé.");
        }
    }

    private void moveLesson(Cours course, Chapitre chapter, Lecon lesson, int delta) {
        chapter.deplacerLecon(lesson, delta);
        flow.save(course);
        flow.detail(course, "Ordre des leçons mis à jour.");
    }

    private void deleteLesson(Cours course, Chapitre chapter, Lecon lesson) {
        if (TeacherUi.confirm(this, "Supprimer la leçon",
                "Supprimer la leçon « " + lesson.getTitre() + " » ?", "Supprimer")) {
            chapter.retirerLecon(lesson);
            flow.save(course);
            flow.detail(course, "Leçon « " + lesson.getTitre() + " » supprimée.");
        }
    }

    private void changeCourseStatus(Cours course, StatutCours target, Label banner) {
        String error = flow.changeStatus(course, target);
        if (error == null) {
            flow.detail(course, "Statut du cours mis à jour : " + target.getLibelle() + ".");
        } else {
            showBanner(banner, error, true);
        }
    }

    /* ===================== FLUX DE NAVIGATION DU MODULE ===================== */

    static final class CoursFlow {
        private final CatalogueService service = CatalogueService.getInstance();
        private final Consumer<Node> viewer;
        private final Consumer<Node> modalViewer;
        private final Runnable modalCloser;
        private final java.util.function.BooleanSupplier modalIsOpen;
        private final Runnable toList;
        private final BiConsumer<String, Boolean> toListWithMsg;
        private final java.util.function.BiFunction<Cours, String, Node> detailFactory;
        private final Supplier<Node> ownerSupplier;

        CoursFlow(Consumer<Node> viewer, Consumer<Node> modalViewer, Runnable modalCloser,
                  java.util.function.BooleanSupplier modalIsOpen, Runnable toList, BiConsumer<String, Boolean> toListWithMsg,
                  java.util.function.BiFunction<Cours, String, Node> detailFactory,
                  Supplier<Node> ownerSupplier) {
            this.viewer = viewer;
            this.modalViewer = modalViewer;
            this.modalCloser = modalCloser;
            this.modalIsOpen = modalIsOpen;
            this.toList = toList;
            this.toListWithMsg = toListWithMsg;
            this.detailFactory = detailFactory;
            this.ownerSupplier = ownerSupplier;
        }

        void show(Node view) {
            if (modalIsOpen.getAsBoolean()) {
                modalViewer.accept(view);
            } else {
                viewer.accept(view);
            }
        }

        void openModal(Node view) { modalViewer.accept(view); }

        void list() {
            modalCloser.run();
            toList.run();
        }

        void list(String message, boolean error) {
            modalCloser.run();
            toListWithMsg.accept(message, error);
        }

        void detail(Cours course) { detail(course, null); }

        void detail(Cours course, String info) {
            modalCloser.run();
            viewer.accept(detailFactory.apply(course, info));
        }

        void form(Cours course) {
            form(course, course == null ? null : course.getNiveau());
        }

        /**
         * Ouvre le formulaire cours seul, centré, dans une fenêtre modale transparente :
         * la page Cours reste en arrière-plan (floue + assombrie), rien d'autre n'est affiché.
         */
        void form(Cours course, Niveau selectedLevel) {
            List<Niveau> raw = service.findNiveaux(TeacherUi.currentTeacher());
            if (raw == null || raw.isEmpty()) {
                list("Créez d'abord un niveau dans « Gestion des niveaux » : un cours appartient toujours à un niveau.", true);
                return;
            }
            List<Niveau> levels = new ArrayList<>(raw);
            levels.sort(Comparator.comparingInt(Niveau::getOrdre));

            CoursFormView view = new CoursFormView(this, course, levels, selectedLevel);
            Node owner = ownerSupplier == null ? null : ownerSupplier.get();
            if (owner == null || owner.getScene() == null || owner.getScene().getWindow() == null) {
                openModal(view);                       // secours : ancien comportement
                return;
            }
            FormDialog dialog = FormDialog.show(owner, view);
            view.setOnDismiss(dialog::close);
        }

        void lessonEditor(Cours course, Chapitre chapter, Lecon lesson) {
            openModal(new LeconStudioView(this, course, chapter, lesson));
        }

        void previewLesson(Lecon lesson, Runnable back) {
            show(LeconStudioView.previewLesson(lesson, back));
        }

        void previewCourse(Cours course, Runnable back) {
            show(LeconStudioView.previewCourse(course, back));
        }

        void courseSaved(Cours course, boolean created, String text) {
            if (created) {
                detail(course, text + " Ajoutez maintenant vos leçons.");
            } else {
                detail(course, text);
            }
        }

        void save(Cours course) { service.enregistrerCours(course); }

        String changeStatus(Cours course, StatutCours status) {
            try {
                course.changerStatut(status);
                save(course);
                return null;
            } catch (IllegalStateException e) {
                return e.getMessage();
            }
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
            form.setMaxWidth(620);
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

            root.getStyleClass().add("cr-vars");
            root.setStyle("-fx-background-color: rgba(20, 22, 30, 0.50);");
            root.getChildren().add(scroller);

            Scene scene = new Scene(root);
            scene.setFill(Color.TRANSPARENT);
            attachToScene(scene);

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

    /* ===================== OUTILS PARTAGÉS & STYLES ===================== */

    static void attachStyles(Region root) {
        URL url = CoursView.class.getResource(CSS_PATH);
        if (url != null && !root.getStylesheets().contains(url.toExternalForm())) {
            root.getStylesheets().add(url.toExternalForm());
        }
        URL levelUrl = CoursView.class.getResource("/css/pages/teacher-level-edit.css");
        if (levelUrl != null && !root.getStylesheets().contains(levelUrl.toExternalForm())) {
            root.getStylesheets().add(levelUrl.toExternalForm());
        }
    }

    static void attachToScene(Scene scene) {
        if (scene == null) {
            return;
        }
        URL url = CoursView.class.getResource(CSS_PATH);
        if (url != null && !scene.getStylesheets().contains(url.toExternalForm())) {
            scene.getStylesheets().add(url.toExternalForm());
        }
    }

    static void hookPopup(ComboBox<?> combo) {
        attachStyles(combo);
        combo.setOnShowing(e -> attachToScene(combo.getScene()));
        combo.sceneProperty().addListener((o, a, s) -> attachToScene(s));
    }

    static VBox wrapPage(VBox container) {
        container.getStyleClass().addAll("cr-container", "lv-container");
        container.setMaxWidth(Double.MAX_VALUE);
        container.setFillWidth(true);

        VBox root = new VBox(container);
        root.getStyleClass().addAll("cr-root", "lv-root");
        root.setAlignment(Pos.TOP_CENTER);
        root.setFillWidth(true);
        root.setMaxWidth(Double.MAX_VALUE);
        attachStyles(root);
        return root;
    }

    static GridPane createGrid(int cols, double hgap, double vgap) {
        GridPane grid = new GridPane();
        grid.setHgap(hgap);
        grid.setVgap(vgap);
        for (int i = 0; i < cols; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / cols);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }
        return grid;
    }

    static Image loadImage(String source) {
        if (source != null && !source.isBlank()) {
            String s = source.strip();
            String url = s.matches("(?i)^(https?|file|jar):.*") ? s : new File(s).toURI().toString();
            Image img = new Image(url, 900, 0, true, true);
            if (!img.isError()) {
                return img;
            }
        }
        URL resource = CoursView.class.getResource(DEFAULT_COVER);
        if (resource != null) {
            Image img = new Image(resource.toExternalForm(), 900, 0, true, true);
            return img.isError() ? null : img;
        }
        return null;
    }

    static Node cover(String source, double height, boolean topOnly) {
        StackPane box = new StackPane();
        box.setMinSize(0, height);
        box.setPrefHeight(height);
        box.setMaxHeight(height);
        box.getStyleClass().add("cr-cover");

        Image image = loadImage(source);
        if (image == null) {
            FontIcon icon = new FontIcon("fth-book-open");
            icon.getStyleClass().add("cr-cover-icon");
            box.getChildren().add(icon);
            box.getStyleClass().add("cr-cover-empty");
        } else {
            ImageView view = new ImageView(image);
            view.setManaged(false);
            view.setPreserveRatio(false);
            view.setSmooth(true);
            view.setFitHeight(height);
            view.fitWidthProperty().bind(box.widthProperty());

            Runnable crop = () -> {
                double w = box.getWidth();
                double iw = image.getWidth();
                double ih = image.getHeight();
                if (w <= 0 || iw <= 0 || ih <= 0) {
                    return;
                }
                double ratio = w / height;
                double vw;
                double vh;
                if (iw / ih > ratio) {
                    vh = ih;
                    vw = ih * ratio;
                } else {
                    vw = iw;
                    vh = iw / ratio;
                }
                view.setViewport(new Rectangle2D((iw - vw) / 2, (ih - vh) / 2, vw, vh));
            };
            box.widthProperty().addListener((o, a, b) -> crop.run());
            crop.run();
            box.getChildren().add(view);
        }

        Rectangle clip = new Rectangle();
        clip.setArcWidth(10);
        clip.setArcHeight(10);
        clip.widthProperty().bind(box.widthProperty());
        clip.setHeight(topOnly ? height + 10 : height);
        box.setClip(clip);
        return box;
    }

    static Label statusBadge(StatutCours status, boolean english) {
        if (status == StatutCours.PUBLIE) {
            return lbl(english ? "Published" : "Publié", "cr-badge", "cr-badge-pub");
        }
        if (status == StatutCours.ARCHIVE) {
            return lbl("Archivé", "cr-badge", "cr-badge-archive");
        }
        return lbl(english ? "Draft" : "Brouillon", "cr-badge", "cr-badge-draft");
    }

    static Label lbl(String text, String... classes) {
        Label l = new Label(text);
        l.getStyleClass().addAll(classes);
        return l;
    }

    static Label wrap(Label l) {
        l.setWrapText(true);
        return l;
    }

    static Button btn(String text, String icon, String style, Runnable action) {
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

    static Button iconBtn(String icon, String tip, boolean disabled, boolean del, Runnable action) {
        Button b = new Button();
        b.setGraphic(new FontIcon(icon));
        b.getStyleClass().add("cr-icon-btn");
        if (del) {
            b.getStyleClass().add("cr-icon-btn-del");
        }
        b.setDisable(disabled);
        b.setTooltip(new Tooltip(tip));
        b.setOnAction(e -> action.run());
        return b;
    }

    static Button filterPill(String text) {
        Button b = new Button(text);
        b.getStyleClass().add("filter-pill");
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    static void toggleClass(Node n, String cls, boolean on) {
        if (on) {
            if (!n.getStyleClass().contains(cls)) {
                n.getStyleClass().add(cls);
            }
        } else {
            n.getStyleClass().remove(cls);
        }
    }

    static void showBanner(Label banner, String text, boolean error) {
        banner.getStyleClass().setAll("label", error ? "cr-error-banner" : "cr-info-banner");
        banner.setText(text);
        banner.setVisible(true);
    }

    static Optional<File> chooseFile(Node owner, String title, String... patterns) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        if (patterns.length > 0) {
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichiers acceptés", patterns));
        }
        return Optional.ofNullable(chooser.showOpenDialog(owner.getScene().getWindow()));
    }

    static String duration(int minutes) {
        if (minutes <= 0) {
            return "—";
        }
        int h = minutes / 60;
        int m = minutes % 60;
        if (h == 0) {
            return m + " min";
        }
        return m == 0 ? h + " h" : h + " h " + String.format("%02d", m);
    }

    static String formatHours(int minutes) {
        if (minutes <= 0) {
            return "1h";
        }
        int h = Math.max(1, (minutes + 30) / 60);
        return h + "h";
    }

    static String formatDate(LocalDate date) {
        return date == null ? "—" : DATE.format(date);
    }

    static String orDefault(String s, String fallback) {
        return s == null || s.isBlank() ? fallback : s;
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}