package com.pylo.view.pages.teacher.dashboard;

import com.pylo.domain.assessment.Tentative;
import com.pylo.domain.assessment.Test;
import com.pylo.domain.learning.Niveau;
import com.pylo.domain.user.Apprenant;
import com.pylo.domain.user.Enseignant;
import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.CatalogueService;
import com.pylo.view.pages.teacher.common.NiveauStatus;
import com.pylo.view.pages.teacher.common.TeacherUi;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tableau de bord Enseignant PYLO (Python) — Design fidèle au prototype HTML/Tailwind :
 * - 3 KPI réels : Apprenants, Cours actifs, À corriger
 * - Dernières soumissions filtrables (Tous / Exercices / Tests) avec barre latérale, jauge, Corriger & ✓
 * - Mes cours en grille 3 colonnes avec vraies images (et bouton Image fonctionnel)
 * - Panneau droit : Activités pédagogiques (Calendrier + Activités du jour)
 */
public class DashboardView extends HBox {

    private static final int MAX_SUBMISSIONS = 4;
    private static final int MAX_COURSES = 3;

    private static final DateTimeFormatter MONTH_SHORT =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRENCH);
    private static final DateTimeFormatter FULL_DAY =
            DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH);
    private static final String[] DAY_LABELS = {"Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"};

    private final Enseignant teacher = TeacherUi.currentTeacher();
    private final List<Niveau> levels = teacher != null
            ? CatalogueService.getInstance().findNiveaux(teacher)
            : List.of();
    private final Map<Test, Niveau> levelByTest = indexLevelsByTest();
    private final List<Tentative> realAttempts = collectAttempts();

    // États interactifs
    private final List<SubmissionItem> submissions;
    private final Set<String> reviewedIds = new HashSet<>();
    private final Map<String, Image> customCourseImages = new HashMap<>();
    private String activeFilter = "TOUS"; // TOUS | EXERCICE | TEST
    private LocalDate selectedDate = LocalDate.now();

    // Conteneurs dynamiques
    private final VBox submissionsListBox = new VBox(10);
    private final HBox filterBar = new HBox(4);
    private final Label pendingBadge = new Label();
    private final Label pendingKpiValue = new Label();
    private final HBox weekStrip = new HBox(4);
    private final Label selectedDateSummary = new Label();
    private final VBox activitiesListBox = new VBox(12);
    private final Label activitiesCountBadge = new Label();

    private record SubmissionItem(
            String id,
            String studentName,
            String initials,
            String avatarStyle,    // av-ink | av-yellow | av-violet | av-light
            String metaSubtitle,   // ex: "Niveau 1 · Soumis il y a 25 min"
            String moduleTag,      // ex: "Conditions"
            String topicTitle,     // ex: "Structures if / elif / else"
            int score,
            String typeKey,        // EXERCICE | TEST
            String typeLabel       // Exercice | Test
    ) {}

    private record CourseCardItem(
            String id,
            String title,
            String levelBadge,     // ex: "NIVEAU 1"
            String countBadge,     // ex: "12 exercices"
            String metaLeft,       // ex: "3 niveaux · 12 exercices"
            String metaRight,      // ex: "Modifié il y a 2h"
            String imageRef,
            int themeIndex,
            int progress,
            String barStyle        // bar-violet | bar-yellow | bar-ink
    ) {}

    private record ActivityEvent(
            String category,
            String statusText,
            String statusStyle,    // st-violet | st-yellow | st-soft
            String accentClass,    // act-accent-violet | act-accent-yellow | act-accent-ink
            String title,
            String subtitle,
            String detailText,
            String tag1,
            String tag2,
            String tag3,
            Route targetRoute
    ) {}

    public DashboardView() {
        super(24);
        getStyleClass().addAll("page", "t-page", "td-root");
        setAlignment(Pos.TOP_LEFT);
        setMinWidth(0);

        this.submissions = buildSubmissionItems();

        VBox leftColumn = new VBox(24,
                buildKpiRow(),
                buildSubmissionsSection(),
                buildCoursesSection()
        );
        leftColumn.getStyleClass().add("td-left-col");
        leftColumn.setMinWidth(0);
        HBox.setHgrow(leftColumn, Priority.ALWAYS);

        VBox rightColumn = buildPedagogicalPanel();
        rightColumn.setMinWidth(320);
        rightColumn.setPrefWidth(345);
        rightColumn.setMaxWidth(365);

        getChildren().addAll(leftColumn, rightColumn);
    }

    /* =====================================================================
       1. STATISTIQUES RAPIDES (3 KPI réels PYLO)
       ===================================================================== */

    private HBox buildKpiRow() {
        long realLearners = realAttempts.stream().map(Tentative::getApprenant).distinct().count();
        int realCourses = levels.stream().mapToInt(n -> n.getCours().size()).sum();
        long pendingCount = countPendingSubmissions();

        boolean hasRealData = !levels.isEmpty() || !realAttempts.isEmpty();
        String learnersText = hasRealData ? formatTwoDigits(realLearners) : "55";
        String coursesText = hasRealData ? formatTwoDigits(realCourses) : "08";
        pendingKpiValue.setText(formatTwoDigits(pendingCount));

        // Styles exacts des 3 cartes KPI du prototype HTML
        HBox learnersCard = buildKpiCard(
                "fth-users", "kpi-icon-violet",
                new Label(learnersText),
                "Apprenants",
                Route.TESTS_MANAGEMENT
        );
        HBox coursesCard = buildKpiCard(
                "fth-book-open", "kpi-icon-yellow",
                new Label(coursesText),
                "Cours actifs",
                resolveCoursesRoute()
        );
        HBox pendingCard = buildKpiCard(
                "fth-check-square", "kpi-icon-dark",
                pendingKpiValue,
                "À corriger",
                Route.TESTS_MANAGEMENT
        );

        HBox.setHgrow(learnersCard, Priority.ALWAYS);
        HBox.setHgrow(coursesCard, Priority.ALWAYS);
        HBox.setHgrow(pendingCard, Priority.ALWAYS);

        HBox row = new HBox(16, learnersCard, coursesCard, pendingCard);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinWidth(0);
        return row;
    }

    private HBox buildKpiCard(String iconLiteral, String iconClass, Label valueLabel, String subtitle, Route target) {
        FontIcon icon = new FontIcon(iconLiteral);
        icon.getStyleClass().add("td-kpi-glyph");

        StackPane iconWrap = new StackPane(icon);
        iconWrap.getStyleClass().addAll("td-kpi-icon", iconClass);

        valueLabel.getStyleClass().add("td-kpi-value");

        Label subLabel = new Label(subtitle);
        subLabel.getStyleClass().add("td-kpi-label");

        VBox texts = new VBox(2, valueLabel, subLabel);
        texts.setAlignment(Pos.CENTER_LEFT);

        HBox card = new HBox(14, iconWrap, texts);
        card.getStyleClass().addAll("pylo-card", "pylo-card-hover", "td-kpi-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        if (target != null) {
            card.setOnMouseClicked(e -> NavigationService.getInstance().navigateTo(target));
        }
        return card;
    }

    /* =====================================================================
       2. DERNIÈRES SOUMISSIONS (Design exact .hw-row du prototype HTML)
       ===================================================================== */

    private VBox buildSubmissionsSection() {
        Label title = new Label("Dernières soumissions");
        title.getStyleClass().add("td-section-title");

        pendingBadge.getStyleClass().add("td-pending-badge");
        updatePendingCounters();

        HBox leftHead = new HBox(10, title, pendingBadge);
        leftHead.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        rebuildFilterBar();

        Region sep = new Region();
        sep.getStyleClass().add("td-head-divider");

        Hyperlink viewAll = new Hyperlink("Voir tout");
        viewAll.getStyleClass().add("td-view-all");
        viewAll.setOnAction(e -> NavigationService.getInstance().navigateTo(Route.TESTS_MANAGEMENT));

        HBox header = new HBox(10, leftHead, spacer, filterBar, sep, viewAll);
        header.setAlignment(Pos.CENTER_LEFT);

        submissionsListBox.setMinWidth(0);
        rebuildSubmissionsList();

        return new VBox(14, header, submissionsListBox);
    }

    private void rebuildFilterBar() {
        filterBar.getChildren().clear();
        filterBar.setAlignment(Pos.CENTER_RIGHT);

        filterBar.getChildren().addAll(
                buildFilterPill("Tous", "TOUS"),
                buildFilterPill("Exercices", "EXERCICE"),
                buildFilterPill("Tests", "TEST")
        );
    }

    private Button buildFilterPill(String label, String key) {
        Button btn = new Button(label);
        btn.getStyleClass().add("hw-filter-pill");
        if (activeFilter.equals(key)) {
            btn.getStyleClass().add("active");
        }
        btn.setOnAction(e -> {
            activeFilter = key;
            rebuildFilterBar();
            rebuildSubmissionsList();
        });
        return btn;
    }

    private void rebuildSubmissionsList() {
        submissionsListBox.getChildren().clear();

        List<SubmissionItem> filtered = submissions.stream()
                .filter(s -> !reviewedIds.contains(s.id()))
                .filter(s -> activeFilter.equals("TOUS") || s.typeKey().equals(activeFilter))
                .limit(MAX_SUBMISSIONS)
                .toList();

        if (filtered.isEmpty()) {
            Label empty = new Label("Toutes les soumissions de cette catégorie ont été corrigées.");
            empty.getStyleClass().add("td-empty-text");
            HBox box = new HBox(empty);
            box.getStyleClass().addAll("pylo-card", "td-empty-card");
            box.setAlignment(Pos.CENTER);
            submissionsListBox.getChildren().add(box);
            return;
        }

        for (SubmissionItem item : filtered) {
            submissionsListBox.getChildren().add(buildSubmissionRow(item));
        }
    }

    private HBox buildSubmissionRow(SubmissionItem item) {
        boolean isTest = "TEST".equals(item.typeKey());

        // 1. Barre latérale colorée 3px à l'intérieur de la carte (.hw-accent-bar)
        Region accentBar = new Region();
        accentBar.getStyleClass().addAll("hw-accent-bar", isTest ? "accent-violet" : "accent-yellow");
        accentBar.setMinWidth(3);
        accentBar.setPrefWidth(3);
        accentBar.setMaxWidth(3);

        // 2. Avatar carré 36x36 r-5 + Identité + Niveau Python
        Label avatar = new Label(item.initials());
        avatar.getStyleClass().addAll("hw-avatar", item.avatarStyle());
        avatar.setAlignment(Pos.CENTER);

        Label nameLbl = new Label(item.studentName());
        nameLbl.getStyleClass().add("hw-student-name");

        Label metaLbl = new Label(item.metaSubtitle());
        metaLbl.getStyleClass().add("hw-student-meta");

        VBox identity = new VBox(2, nameLbl, metaLbl);
        identity.setMinWidth(145);
        identity.setPrefWidth(165);

        HBox studentCell = new HBox(11, avatar, identity);
        studentCell.setAlignment(Pos.CENTER_LEFT);

        // 3. Tag module Python (#F2F3F6) + intitulé
        Label subjectTag = new Label(item.moduleTag());
        subjectTag.getStyleClass().add("hw-subject-tag");
        subjectTag.setMinWidth(Region.USE_PREF_SIZE);

        Label topicLbl = new Label(item.topicTitle());
        topicLbl.getStyleClass().add("hw-topic");
        topicLbl.setMinWidth(0);

        HBox topicCell = new HBox(9, subjectTag, topicLbl);
        topicCell.setAlignment(Pos.CENTER_LEFT);
        topicCell.setMinWidth(0);
        HBox.setHgrow(topicCell, Priority.ALWAYS);

        // 4. Jauge visuelle de score (w-16 = 64px) + pourcentage
        String barClass = item.score() >= 80
                ? "bar-ink"
                : item.score() >= 70 ? "bar-yellow" : "bar-violet";
        StackPane scoreBar = buildProgressBar(item.score() / 100.0, barClass, 64, 6);

        Label scoreLbl = new Label(item.score() + "%");
        scoreLbl.getStyleClass().addAll("hw-score", item.score() < 70 ? "score-violet" : "score-ink");
        scoreLbl.setMinWidth(36);
        scoreLbl.setAlignment(Pos.CENTER_RIGHT);

        HBox scoreCell = new HBox(9, scoreBar, scoreLbl);
        scoreCell.setAlignment(Pos.CENTER_LEFT);

        // 5. Badge Type (Test / Exercice) + bouton Corriger + validation rapide ✓
        Label typeBadge = new Label(item.typeLabel());
        typeBadge.getStyleClass().add(isTest ? "hw-badge-test" : "hw-badge-quiz");
        typeBadge.setMinWidth(66);
        typeBadge.setAlignment(Pos.CENTER);

        Button gradeBtn = new Button("Corriger");
        gradeBtn.getStyleClass().add("hw-action-btn");
        gradeBtn.setOnAction(e -> NavigationService.getInstance().navigateTo(Route.TESTS_MANAGEMENT));

        FontIcon checkIcon = new FontIcon("fth-check");
        checkIcon.getStyleClass().add("hw-check-icon");
        Button approveBtn = new Button();
        approveBtn.getStyleClass().add("hw-check-btn");
        approveBtn.setGraphic(checkIcon);
        approveBtn.setTooltip(new Tooltip("Valider rapidement (" + item.score() + "%)"));
        approveBtn.setOnAction(e -> {
            reviewedIds.add(item.id());
            updatePendingCounters();
            rebuildSubmissionsList();
            rebuildActivitiesList();
        });

        HBox actionsCell = new HBox(8, typeBadge, gradeBtn, approveBtn);
        actionsCell.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(12, accentBar, studentCell, topicCell, scoreCell, actionsCell);
        row.getStyleClass().add("hw-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinWidth(0);
        return row;
    }

    private List<SubmissionItem> buildSubmissionItems() {
        List<SubmissionItem> result = new ArrayList<>();
        String[] avatarStyles = {"av-ink", "av-yellow", "av-violet", "av-light"};

        List<Tentative> sortedReal = realAttempts.stream()
                .sorted(Comparator.comparing(Tentative::getDateDebut).reversed())
                .limit(MAX_SUBMISSIONS)
                .toList();

        int idx = 0;
        for (Tentative t : sortedReal) {
            Apprenant a = t.getApprenant();
            Test test = t.getTest();
            Niveau niv = levelByTest.get(test);

            String name = safeName(a.getPrenom(), a.getNom());
            String levelText = niv != null ? "Niveau " + niv.getOrdre() : "Python";
            String dateText = t.getDateDebut() != null
                    ? t.getDateDebut().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
                    : "Récent";
            int score = resolveScorePercent(t);

            result.add(new SubmissionItem(
                    "real-" + idx,
                    name,
                    initialsOf(a.getPrenom(), a.getNom()),
                    avatarStyles[idx % avatarStyles.length],
                    levelText + " · " + dateText,
                    niv != null ? niv.getNom() : "Python",
                    test != null && test.getTitre() != null ? test.getTitre() : "Test de validation",
                    score,
                    "TEST",
                    "Test"
            ));
            idx++;
        }

        if (result.isEmpty()) {
            result.addAll(List.of(
                    new SubmissionItem("s1", "Alex Johnson", "AJ", "av-ink",
                            "Niveau 1 · Soumis il y a 25 min", "Conditions", "Structures if / elif / else",
                            92, "TEST", "Test"),
                    new SubmissionItem("s2", "Monika Doki", "MD", "av-yellow",
                            "Niveau 1 · Soumis il y a 1h", "Variables", "Types & Conversions Python",
                            75, "EXERCICE", "Exercice"),
                    new SubmissionItem("s3", "Olivia Williams", "OW", "av-violet",
                            "Niveau 2 · Soumis il y a 2h", "Boucles", "Boucles for & while",
                            65, "EXERCICE", "Exercice"),
                    new SubmissionItem("s4", "James Davis", "JD", "av-light",
                            "Niveau 3 · Soumis hier", "Fonctions", "Paramètres & Récursivité",
                            83, "TEST", "Test")
            ));
        }

        return result;
    }

    private long countPendingSubmissions() {
        return submissions.stream().filter(s -> !reviewedIds.contains(s.id())).count();
    }

    private void updatePendingCounters() {
        long pending = countPendingSubmissions();
        pendingBadge.setText(pending + " à corriger");
        pendingKpiValue.setText(formatTwoDigits(pending));
    }

    /* =====================================================================
       3. MES COURS (Grille 3 colonnes exacte + bouton Image + largeur fixe)
       ===================================================================== */

    private VBox buildCoursesSection() {
        List<CourseCardItem> cards = buildCourseItems();

        Label title = new Label("Mes cours");
        title.getStyleClass().add("td-section-title");

        Label countPill = new Label(cards.size() + " cours actifs");
        countPill.getStyleClass().add("td-count-pill");

        HBox leftHead = new HBox(10, title, countPill);
        leftHead.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button newCourseBtn = new Button("+ Nouveau cours");
        newCourseBtn.getStyleClass().add("btn-primary");
        newCourseBtn.setOnAction(e -> NavigationService.getInstance().navigateTo(resolveCoursesRoute()));

        HBox header = new HBox(12, leftHead, spacer, newCourseBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        grid.setMinWidth(0);
        grid.setMaxWidth(Double.MAX_VALUE);

        int count = Math.min(cards.size(), MAX_COURSES);
        for (int i = 0; i < count; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setMinWidth(0);
            col.setPrefWidth(0);
            col.setPercentWidth(100.0 / count);
            col.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(col);

            grid.add(buildCourseCard(cards.get(i)), i, 0);
        }

        return new VBox(12, header, grid);
    }

    private List<CourseCardItem> buildCourseItems() {
        List<CourseCardItem> items = new ArrayList<>();
        String[] barStyles = {"bar-violet", "bar-yellow", "bar-ink"};
        int idx = 0;

        for (Niveau level : levels) {
            int exCount = level.getExercices().size();
            boolean complete = NiveauStatus.isComplete(level);

            for (Object cours : level.getCours()) {
                String titre = readStringProperty(cours, "getTitre", "getNom", "getTitle");
                if (titre == null || titre.isBlank()) {
                    titre = "Cours Python — " + level.getNom();
                }
                String imgRef = readStringProperty(
                        cours,
                        "getImageUrl", "getImagePath", "getImage", "getCouverture", "getCoverUrl", "getThumbnail", "getPhoto"
                );
                int progress = complete ? 91 : Math.min(82, 48 + exCount * 8);

                items.add(new CourseCardItem(
                        "course-" + idx,
                        titre,
                        "NIVEAU " + level.getOrdre(),
                        exCount + " exercices",
                        "Niveau " + level.getOrdre() + " · " + exCount + " ex.",
                        complete ? "Publié" : "En cours",
                        imgRef,
                        idx,
                        progress,
                        barStyles[idx % barStyles.length]
                ));
                idx++;
                if (items.size() >= MAX_COURSES) {
                    return items;
                }
            }
        }

        List<CourseCardItem> demoCourses = List.of(
                new CourseCardItem(
                        "demo-c1", "Introduction à Python",
                        "NIVEAU 1", "12 exercices",
                        "3 niveaux · 12 exercices", "Modifié il y a 2h",
                        null, 0, 78, "bar-violet"
                ),
                new CourseCardItem(
                        "demo-c2", "Structures de données",
                        "NIVEAU 2", "8 exercices",
                        "2 niveaux · 8 exercices", "Modifié hier",
                        null, 1, 62, "bar-yellow"
                ),
                new CourseCardItem(
                        "demo-c3", "Fonctions & Algorithmes",
                        "NIVEAU 3", "15 exercices",
                        "3 niveaux · 15 exercices", "Modifié il y a 3j",
                        null, 2, 91, "bar-ink"
                )
        );

        for (CourseCardItem demo : demoCourses) {
            if (items.size() >= MAX_COURSES) {
                break;
            }
            items.add(demo);
        }

        return items;
    }

    private VBox buildCourseCard(CourseCardItem item) {
        StackPane cover = buildCourseCover(item);

        // Titre + pourcentage violet à droite (exactement comme le HTML)
        Label titleLbl = new Label(item.title());
        titleLbl.getStyleClass().add("course-title");
        titleLbl.setMinWidth(0);

        Region titleSpacer = new Region();
        HBox.setHgrow(titleSpacer, Priority.ALWAYS);

        Label pctLbl = new Label(item.progress() + "%");
        pctLbl.getStyleClass().add("course-pct");

        HBox titleRow = new HBox(8, titleLbl, titleSpacer, pctLbl);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        StackPane progressBar = buildProgressBar(item.progress() / 100.0, item.barStyle(), -1, 6);

        VBox middle = new VBox(10, titleRow, progressBar);
        middle.getStyleClass().add("course-body");
        middle.setMinWidth(0);

        // Footer carte : "3 niveaux · 12 exercices" | "Modifié il y a 2h"
        Label leftMeta = new Label(item.metaLeft());
        leftMeta.getStyleClass().add("course-meta-strong");

        Region footSpacer = new Region();
        HBox.setHgrow(footSpacer, Priority.ALWAYS);

        Label rightMeta = new Label(item.metaRight());
        rightMeta.getStyleClass().add("course-meta-muted");

        HBox footer = new HBox(8, leftMeta, footSpacer, rightMeta);
        footer.getStyleClass().add("course-footer");
        footer.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(cover, middle, footer);
        card.getStyleClass().addAll("pylo-card", "pylo-card-hover", "course-card");
        card.setMinWidth(0);
        card.setPrefWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setOnMouseClicked(e -> NavigationService.getInstance().navigateTo(resolveCoursesRoute()));
        return card;
    }

    private StackPane buildCourseCover(CourseCardItem item) {
        double coverHeight = 136;

        Image resolved = customCourseImages.get(item.id());
        if (resolved == null) {
            resolved = loadRealCourseImage(item.imageRef());
        }
        if (resolved == null) {
            resolved = generatePythonCover(item.themeIndex());
        }

        ImageView imageView = new ImageView(resolved);
        imageView.setSmooth(true);
        imageView.setPreserveRatio(false);
        // Empêche l'image d'étirer la largeur des colonnes
        imageView.setManaged(false);

        // Dégradé sombre discret en bas (identique au HTML)
        Region gradientOverlay = new Region();
        gradientOverlay.getStyleClass().add("course-cover-gradient");
        gradientOverlay.setMouseTransparent(true);

        // Badges haut : NIVEAU jaune à gauche, compteur exercices noir à droite
        Label levelBadge = new Label(item.levelBadge());
        levelBadge.getStyleClass().add("course-badge-level");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        Label countBadge = new Label(item.countBadge());
        countBadge.getStyleClass().add("course-badge-count");

        HBox topOverlay = new HBox(8, levelBadge, topSpacer, countBadge);
        topOverlay.setAlignment(Pos.CENTER_LEFT);
        topOverlay.setPadding(new Insets(10, 10, 0, 10));

        // Bouton blanc "Image" en bas à droite (ouvre un FileChooser)
        FontIcon imgIcon = new FontIcon("fth-image");
        imgIcon.getStyleClass().add("course-img-btn-icon");
        Button imageBtn = new Button("Image", imgIcon);
        imageBtn.getStyleClass().add("course-img-btn");
        imageBtn.setOnAction(e -> {
            e.consume();
            chooseCourseImage(item, imageView, coverHeight);
        });

        StackPane cover = new StackPane(imageView, gradientOverlay, topOverlay, imageBtn);
        cover.getStyleClass().add("course-cover");
        cover.setMinWidth(0);
        cover.setPrefWidth(0);
        cover.setMaxWidth(Double.MAX_VALUE);
        cover.setMinHeight(coverHeight);
        cover.setPrefHeight(coverHeight);
        cover.setMaxHeight(coverHeight);

        StackPane.setAlignment(topOverlay, Pos.TOP_LEFT);
        StackPane.setAlignment(imageBtn, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(imageBtn, new Insets(0, 10, 10, 0));

        imageView.fitWidthProperty().bind(cover.widthProperty());
        imageView.fitHeightProperty().bind(cover.heightProperty());
        cover.widthProperty().addListener((obs, oldW, newW) -> {
            double w = newW.doubleValue();
            if (w > 0 && imageView.getImage() != null) {
                applyCenterCrop(imageView, imageView.getImage(), w / coverHeight);
            }
        });

        // Clip r-5 en haut pour épouser la carte sans déborder
        Rectangle clip = new Rectangle();
        clip.setArcWidth(10);
        clip.setArcHeight(10);
        clip.widthProperty().bind(cover.widthProperty());
        clip.heightProperty().bind(cover.heightProperty());
        cover.setClip(clip);

        return cover;
    }

    private void chooseCourseImage(CourseCardItem item, ImageView imageView, double coverHeight) {
        if (getScene() == null || getScene().getWindow() == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir une image pour « " + item.title() + " »");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.webp")
        );
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file != null) {
            Image img = new Image(file.toURI().toString(), false);
            if (!img.isError()) {
                customCourseImages.put(item.id(), img);
                imageView.setImage(img);
                double w = imageView.getFitWidth();
                if (w > 0) {
                    applyCenterCrop(imageView, img, w / coverHeight);
                }
            }
        }
    }

    /* =====================================================================
       4. PANNEAU DROIT : ACTIVITÉS PÉDAGOGIQUES (Exact <aside> du HTML)
       ===================================================================== */

    private VBox buildPedagogicalPanel() {
        Label title = new Label("Activités pédagogiques");
        title.getStyleClass().add("aside-title");

        Label monthPill = new Label(capitalize(LocalDate.now().format(MONTH_SHORT)));
        monthPill.getStyleClass().add("aside-month-pill");

        HBox titleGroup = new HBox(8, title, monthPill);
        titleGroup.setAlignment(Pos.CENTER_LEFT);

        Region headSpacer = new Region();
        HBox.setHgrow(headSpacer, Priority.ALWAYS);

        FontIcon calIcon = new FontIcon("fth-calendar");
        calIcon.getStyleClass().add("aside-cal-icon");
        Button calBtn = new Button();
        calBtn.getStyleClass().add("aside-cal-btn");
        calBtn.setGraphic(calIcon);
        calBtn.setTooltip(new Tooltip("Revenir à aujourd'hui"));
        calBtn.setOnAction(e -> {
            selectedDate = LocalDate.now();
            rebuildWeekStrip();
            updateSelectedDateSummary();
        });

        HBox head = new HBox(8, titleGroup, headSpacer, calBtn);
        head.setAlignment(Pos.CENTER_LEFT);

        selectedDateSummary.getStyleClass().add("aside-date-sub");
        updateSelectedDateSummary();

        // Bandeau semaine 7 jours
        weekStrip.getStyleClass().add("week-strip");
        weekStrip.setAlignment(Pos.CENTER);
        rebuildWeekStrip();

        // Sous-en-tête "Activités du jour"
        Label subTitle = new Label("Activités du jour");
        subTitle.getStyleClass().add("aside-subtitle");

        activitiesCountBadge.getStyleClass().add("aside-count-badge");

        HBox subLeft = new HBox(8, subTitle, activitiesCountBadge);
        subLeft.setAlignment(Pos.CENTER_LEFT);

        Region subSpacer = new Region();
        HBox.setHgrow(subSpacer, Priority.ALWAYS);

        Hyperlink viewAll = new Hyperlink("Voir tout");
        viewAll.getStyleClass().add("td-view-all");
        viewAll.setOnAction(e -> NavigationService.getInstance().navigateTo(Route.LEVELS_MANAGEMENT));

        HBox subHead = new HBox(8, subLeft, subSpacer, viewAll);
        subHead.setAlignment(Pos.CENTER_LEFT);

        rebuildActivitiesList();

        VBox aside = new VBox(16, head, selectedDateSummary, weekStrip, subHead, activitiesListBox);
        aside.getStyleClass().addAll("pylo-card", "aside-panel");
        return aside;
    }

    private void rebuildWeekStrip() {
        weekStrip.getChildren().clear();
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            boolean isSelected = day.equals(selectedDate);

            Label dow = new Label(DAY_LABELS[i]);
            dow.getStyleClass().add("week-day-short");
            if (isSelected) {
                dow.getStyleClass().add("active");
            }

            Label num = new Label(String.valueOf(day.getDayOfMonth()));
            num.getStyleClass().add("week-day-num");
            num.setAlignment(Pos.CENTER);
            if (isSelected) {
                num.getStyleClass().add("active");
            }

            VBox cell = new VBox(7, dow, num);
            cell.getStyleClass().add("week-day-cell");
            cell.setAlignment(Pos.CENTER);
            HBox.setHgrow(cell, Priority.ALWAYS);
            cell.setOnMouseClicked(e -> {
                selectedDate = day;
                rebuildWeekStrip();
                updateSelectedDateSummary();
                rebuildActivitiesList();
            });

            weekStrip.getChildren().add(cell);
        }
    }

    private void updateSelectedDateSummary() {
        String dateText = capitalize(selectedDate.format(FULL_DAY));
        selectedDateSummary.setText(dateText + " · 3 activités");
    }

    private void rebuildActivitiesList() {
        activitiesListBox.getChildren().clear();
        List<ActivityEvent> events = buildPedagogicalEvents();
        activitiesCountBadge.setText(String.valueOf(events.size()));

        for (ActivityEvent ev : events) {
            activitiesListBox.getChildren().add(buildActivityCard(ev));
        }
    }

    private List<ActivityEvent> buildPedagogicalEvents() {
        long pending = countPendingSubmissions();
        String latestCourse = levels.stream()
                .flatMap(n -> n.getCours().stream())
                .map(c -> readStringProperty(c, "getTitre", "getNom", "getTitle"))
                .filter(s -> s != null && !s.isBlank())
                .findFirst()
                .orElse("Introduction à Python");

        String latestTest = levels.stream()
                .map(Niveau::getTest)
                .filter(t -> t != null && t.getTitre() != null && !t.getTitre().isBlank())
                .map(Test::getTitre)
                .findFirst()
                .orElse("Variables et types Python");

        return List.of(
                new ActivityEvent(
                        "Test Python",
                        "Publié", "st-violet",
                        "act-accent-violet",
                        "Publication d'un test",
                        latestTest,
                        "Date limite : 28 novembre",
                        "N1", "PY", "Test",
                        Route.TESTS_MANAGEMENT
                ),
                new ActivityEvent(
                        "Correction",
                        "En attente", "st-yellow",
                        "act-accent-yellow",
                        "Correction des soumissions",
                        "Exercices · Conditions Python",
                        pending + " soumission(s) en attente",
                        "AJ", "MD", "+" + pending,
                        Route.TESTS_MANAGEMENT
                ),
                new ActivityEvent(
                        "Cours Python",
                        "Terminé", "st-soft",
                        "act-accent-ink",
                        "Mise à jour d'un cours",
                        latestCourse,
                        "Ajout d'un nouvel exercice",
                        "N1", "EX", "OK",
                        resolveCoursesRoute()
                )
        );
    }

    private HBox buildActivityCard(ActivityEvent ev) {
        // Bordure gauche épaisse 4px (identique à border-l-4 du HTML)
        Region leftAccent = new Region();
        leftAccent.getStyleClass().addAll("act-left-stripe", ev.accentClass());
        leftAccent.setMinWidth(4);
        leftAccent.setPrefWidth(4);
        leftAccent.setMaxWidth(4);

        Label catLbl = new Label(ev.category());
        catLbl.getStyleClass().add("act-category");

        Label statusLbl = new Label(ev.statusText());
        statusLbl.getStyleClass().addAll("act-status", ev.statusStyle());

        Region headSpacer = new Region();
        HBox.setHgrow(headSpacer, Priority.ALWAYS);

        FontIcon editIcon = new FontIcon("fth-edit-2");
        editIcon.getStyleClass().add("act-edit-icon");

        HBox topLine = new HBox(7, catLbl, statusLbl, headSpacer, editIcon);
        topLine.setAlignment(Pos.CENTER_LEFT);

        Label titleLbl = new Label(ev.title());
        titleLbl.getStyleClass().add("act-title");
        titleLbl.setWrapText(true);

        Label subLbl = new Label(ev.subtitle());
        subLbl.getStyleClass().add("act-sub");
        subLbl.setWrapText(true);

        Label detailLbl = new Label(ev.detailText());
        detailLbl.getStyleClass().add("act-detail");

        Region footSpacer = new Region();
        HBox.setHgrow(footSpacer, Priority.ALWAYS);

        // Mini vignettes carrées 5px (exactement comme AJ / MD / +5 du HTML)
        Label b1 = new Label(ev.tag1());
        b1.getStyleClass().addAll("act-mini-badge", "mini-ink");
        b1.setAlignment(Pos.CENTER);

        Label b2 = new Label(ev.tag2());
        b2.getStyleClass().addAll("act-mini-badge", "mini-yellow");
        b2.setAlignment(Pos.CENTER);

        Label b3 = new Label(ev.tag3());
        b3.getStyleClass().addAll("act-mini-badge", "mini-soft");
        b3.setAlignment(Pos.CENTER);

        HBox badges = new HBox(3, b1, b2, b3);
        badges.setAlignment(Pos.CENTER_RIGHT);

        HBox bottomLine = new HBox(8, detailLbl, footSpacer, badges);
        bottomLine.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(5, topLine, titleLbl, subLbl, bottomLine);
        content.getStyleClass().add("act-content");
        HBox.setHgrow(content, Priority.ALWAYS);

        HBox card = new HBox(leftAccent, content);
        card.getStyleClass().add("act-card");
        card.setOnMouseClicked(e -> NavigationService.getInstance().navigateTo(ev.targetRoute()));
        return card;
    }

    /* =====================================================================
       PROGRESS BAR & COUVERTURES PYTHON
       ===================================================================== */

    private StackPane buildProgressBar(double ratio, String fillStyle, double fixedWidth, double height) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));

        Region track = new Region();
        track.getStyleClass().add("pylo-progress-track");
        track.setMinHeight(height);
        track.setPrefHeight(height);
        track.setMaxHeight(height);
        if (fixedWidth > 0) {
            track.setMinWidth(fixedWidth);
            track.setPrefWidth(fixedWidth);
            track.setMaxWidth(fixedWidth);
        }

        Region fill = new Region();
        fill.getStyleClass().addAll("pylo-progress-fill", fillStyle);
        fill.setMinHeight(height);
        fill.setPrefHeight(height);
        fill.setMaxHeight(height);
        fill.maxWidthProperty().bind(track.widthProperty().multiply(clamped));

        StackPane bar = new StackPane(track, fill);
        bar.setAlignment(Pos.CENTER_LEFT);
        if (fixedWidth > 0) {
            bar.setMinWidth(fixedWidth);
            bar.setPrefWidth(fixedWidth);
            bar.setMaxWidth(fixedWidth);
        }
        return bar;
    }

    private Image loadRealCourseImage(String ref) {
        if (ref == null || ref.isBlank()) {
            return null;
        }
        String trimmed = ref.trim();
        try {
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("file:")) {
                Image img = new Image(trimmed, false);
                return img.isError() ? null : img;
            }
            URL res = getClass().getResource(trimmed.startsWith("/") ? trimmed : "/" + trimmed);
            if (res != null) {
                Image img = new Image(res.toExternalForm(), false);
                return img.isError() ? null : img;
            }
            File f = new File(trimmed);
            if (f.exists() && f.isFile()) {
                Image img = new Image(f.toURI().toString(), false);
                return img.isError() ? null : img;
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private void applyCenterCrop(ImageView view, Image img, double targetRatio) {
        double w = img.getWidth();
        double h = img.getHeight();
        if (w <= 0 || h <= 0 || targetRatio <= 0) {
            return;
        }
        double imgRatio = w / h;
        if (Math.abs(imgRatio - targetRatio) < 0.03) {
            view.setViewport(null);
            return;
        }
        if (imgRatio > targetRatio) {
            double newW = h * targetRatio;
            view.setViewport(new Rectangle2D((w - newW) / 2.0, 0, newW, h));
        } else {
            double newH = w / targetRatio;
            view.setViewport(new Rectangle2D(0, (h - newH) / 2.0, w, newH));
        }
    }

    /** 3 couvertures Python inspirées des 3 styles visuels de la capture (sombre schéma, clair code, IDE portable). */
    private WritableImage generatePythonCover(int themeIndex) {
        double w = 540;
        double h = 272;
        Canvas canvas = new Canvas(w, h);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        int variant = Math.abs(themeIndex) % 3;
        if (variant == 0) {
            // Style 1 : Tableau sombre schématique Python (comme la carte 1 de la capture)
            gc.setFill(Color.web("#161922"));
            gc.fillRect(0, 0, w, h);
            drawGrid(gc, w, h, Color.rgb(255, 255, 255, 0.07));

            gc.setStroke(Color.rgb(166, 107, 255, 0.45));
            gc.setLineWidth(1.5);
            gc.strokeRoundRect(30, 58, 225, 146, 8, 8);
            gc.strokeRoundRect(285, 76, 225, 118, 8, 8);
            gc.strokeLine(255, 130, 285, 130);

            gc.setFont(Font.font("Consolas", FontWeight.BOLD, 18));
            gc.setFill(Color.web("#FFD65A"));
            gc.fillText("def intro_python():", 46, 94);
            gc.setFill(Color.WHITE);
            gc.fillText("  age = 20", 46, 126);
            gc.fillText("  if age >= 18:", 46, 154);
            gc.setFill(Color.web("#A66BFF"));
            gc.fillText("    return True", 46, 182);

            gc.setFill(Color.web("#FFFFFF", 0.85));
            gc.fillText(">>> print('PYLO')", 302, 120);
            gc.setFill(Color.web("#FFD65A"));
            gc.fillText("PYLO  # OK", 302, 154);
        } else if (variant == 1) {
            // Style 2 : Feuille claire typographique Python (comme la carte 2 de la capture)
            gc.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#F4F5F8")), new Stop(1, Color.web("#E3E6EE"))));
            gc.fillRect(0, 0, w, h);
            drawGrid(gc, w, h, Color.rgb(32, 35, 44, 0.05));

            gc.setFont(Font.font("Consolas", FontWeight.BOLD, 24));
            gc.setFill(Color.web("#20232C"));
            gc.fillText("data = [12, 24, 36, 48]", 42, 100);
            gc.setFill(Color.web("#7028D9"));
            gc.fillText("notes = {'Python': 18, 'Algo': 16}", 42, 146);
            gc.setFill(Color.web("#20232C"));
            gc.fillText("moy = sum(data) / len(data)", 42, 192);
        } else {
            // Style 3 : Écran IDE moderne sur fond doux (comme la carte 3 de la capture)
            gc.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#DCDCE6")), new Stop(1, Color.web("#C5C6D6"))));
            gc.fillRect(0, 0, w, h);

            // Châssis écran éditeur
            gc.setFill(Color.web("#20232C"));
            gc.fillRoundRect(54, 42, 380, 196, 10, 10);
            gc.setFill(Color.web("#2B2F3B"));
            gc.fillRect(54, 42, 74, 196);

            // Tasse jaune stylisée à droite (clin d'œil à la capture)
            gc.setFill(Color.web("#FFD65A"));
            gc.fillRoundRect(452, 138, 56, 68, 8, 8);

            // Lignes de code Python
            gc.setFont(Font.font("Consolas", FontWeight.BOLD, 17));
            gc.setFill(Color.web("#A66BFF"));
            gc.fillText("def tri_rapide(tab):", 144, 92);
            gc.setFill(Color.WHITE);
            gc.fillText("  if len(tab) <= 1:", 144, 122);
            gc.setFill(Color.web("#FFD65A"));
            gc.fillText("    return tab", 144, 150);
            gc.setFill(Color.web("#C9D1E6"));
            gc.fillText("  pivot = tab[0]", 144, 180);
            gc.fillText("  return sorted(tab)", 144, 208);
        }

        SnapshotParameters sp = new SnapshotParameters();
        sp.setFill(Color.TRANSPARENT);
        return canvas.snapshot(sp, null);
    }

    private void drawGrid(GraphicsContext gc, double w, double h, Color color) {
        gc.setStroke(color);
        gc.setLineWidth(1.0);
        for (double x = 28; x < w; x += 32) {
            gc.strokeLine(x, 0, x, h);
        }
        for (double y = 28; y < h; y += 32) {
            gc.strokeLine(0, y, w, y);
        }
    }

    /* =====================================================================
       UTILITAIRES
       ===================================================================== */

    private Route resolveCoursesRoute() {
        for (Route r : Route.values()) {
            if (r.name().toUpperCase(Locale.ROOT).contains("COURS")) {
                return r;
            }
        }
        return Route.LEVELS_MANAGEMENT;
    }

    private Map<Test, Niveau> indexLevelsByTest() {
        Map<Test, Niveau> map = new HashMap<>();
        for (Niveau level : levels) {
            if (level.getTest() != null) {
                map.put(level.getTest(), level);
            }
        }
        return map;
    }

    private List<Tentative> collectAttempts() {
        return levels.stream()
                .map(Niveau::getTest)
                .filter(test -> test != null)
                .flatMap(test -> test.getTentatives().stream())
                .toList();
    }

    private int resolveScorePercent(Tentative attempt) {
        String score = readStringProperty(attempt, "getScore", "getNote", "getPourcentage");
        if (score != null) {
            try {
                double val = Double.parseDouble(score);
                return (int) Math.round(val <= 1.0 ? val * 100.0 : Math.min(100.0, val));
            } catch (NumberFormatException ignored) {
                // fallback
            }
        }
        return 78;
    }

    private String readStringProperty(Object target, String... methodNames) {
        if (target == null) {
            return null;
        }
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name);
                Object val = m.invoke(target);
                if (val != null) {
                    String s = val.toString().trim();
                    if (!s.isEmpty()) {
                        return s;
                    }
                }
            } catch (Exception ignored) {
                // Essaie le getter suivant
            }
        }
        return null;
    }

    private String formatTwoDigits(long value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private String safeName(String prenom, String nom) {
        String p = prenom != null ? prenom.trim() : "";
        String n = nom != null ? nom.trim() : "";
        String full = (p + " " + n).trim();
        return full.isEmpty() ? "Apprenant" : full;
    }

    private String initialsOf(String prenom, String nom) {
        String p = (prenom != null && !prenom.isBlank()) ? prenom.trim().substring(0, 1) : "";
        String n = (nom != null && !nom.isBlank()) ? nom.trim().substring(0, 1) : "";
        String res = (p + n).toUpperCase(Locale.ROOT);
        return res.isEmpty() ? "A" : res;
    }
}