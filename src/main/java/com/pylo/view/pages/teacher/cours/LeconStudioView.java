package com.pylo.view.pages.teacher.cours;

import static com.pylo.view.pages.teacher.cours.CoursFormView.commitSpinner;
import static com.pylo.view.pages.teacher.cours.CoursFormView.field;
import static com.pylo.view.pages.teacher.cours.CoursFormView.styleSpinner;
import static com.pylo.view.pages.teacher.cours.CoursView.attachStyles;
import static com.pylo.view.pages.teacher.cours.CoursView.blankToNull;
import static com.pylo.view.pages.teacher.cours.CoursView.btn;
import static com.pylo.view.pages.teacher.cours.CoursView.chooseFile;
import static com.pylo.view.pages.teacher.cours.CoursView.cover;
import static com.pylo.view.pages.teacher.cours.CoursView.duration;
import static com.pylo.view.pages.teacher.cours.CoursView.hookPopup;
import static com.pylo.view.pages.teacher.cours.CoursView.iconBtn;
import static com.pylo.view.pages.teacher.cours.CoursView.lbl;
import static com.pylo.view.pages.teacher.cours.CoursView.loadImage;
import static com.pylo.view.pages.teacher.cours.CoursView.orDefault;
import static com.pylo.view.pages.teacher.cours.CoursView.showBanner;
import static com.pylo.view.pages.teacher.cours.CoursView.spacer;
import static com.pylo.view.pages.teacher.cours.CoursView.statusBadge;
import static com.pylo.view.pages.teacher.cours.CoursView.wrap;
import static com.pylo.view.pages.teacher.cours.CoursView.wrapPage;

import com.pylo.domain.learning.Cours;
import com.pylo.domain.learning.Cours.Chapitre;
import com.pylo.domain.learning.Cours.Lecon;
import com.pylo.domain.learning.Cours.Ressource;
import com.pylo.domain.learning.Cours.TypeRessource;
import com.pylo.domain.learning.Exemple;
import com.pylo.view.pages.teacher.common.TeacherUi;
import com.pylo.view.pages.teacher.cours.CoursView.CoursFlow;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.StringConverter;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Studio Éditeur de Leçon pédagogique (Blocs A / B / C + IDE sombre exemple.py + Ressources)
 * ET Aperçu élève unifié (Leçon ou Cours complet avec rendu Markdown). Affiché dans la
 * fenêtre modale centrée (FormDialog) ; l'aperçu remplace l'éditeur dans la même fenêtre.
 */
class LeconStudioView extends VBox {

    private static final String TAKEAWAY_PREFIX = "> **À retenir :** ";
    private static final String TABLE_SNIPPET = "\n| Notion | Exemple |\n| --- | --- |\n| Variable | nom = \"Lamia\" |\n";
    private static final String PRESET_VARS = "nom = \"Lamia\"\nage = 20\nprint(nom)\nprint(age)";
    private static final String PRESET_IF = "age = 18\nif age >= 18:\n    print(\"Accès autorisé\")\nelse:\n    print(\"Accès refusé\")";

    private static final Pattern INLINE = Pattern.compile("\\*\\*(.+?)\\*\\*|\\*(.+?)\\*|`(.+?)`|\\[(.+?)]\\((.+?)\\)");
    private static final Pattern IMAGE_MD = Pattern.compile("^!\\[(.*?)]\\((.+?)\\)$");
    private static final Pattern ORDERED_MD = Pattern.compile("^(\\d+)\\.\\s+(.*)$");
    private static final Pattern BULLET_MD = Pattern.compile("^[-*]\\s+(.*)$");

    private final CoursFlow flow;
    private final Cours course;
    private final Chapitre initialChapter;
    private Lecon lesson;

    /* Liaison avec la fenêtre modale */
    private Runnable dismiss;
    private Consumer<Region> swapper;
    private boolean inDialog;

    private final Label banner = new Label();
    private final TextField titleField = new TextField();
    private final Spinner<Integer> orderSpinner;
    private final Spinner<Integer> durationSpinner;
    private final ComboBox<Chapitre> chapterCombo = new ComboBox<>();
    private final TextField descField = new TextField();
    private final TextArea contentArea = new TextArea();
    private final TextArea codeArea = new TextArea();
    private final TextField takeawayField = new TextField();
    private final TextField imageField = new TextField();
    private final StackPane imagePreview = new StackPane();

    private final List<Exemple> extraExamples = new ArrayList<>();
    private final List<Ressource> extraResources = new ArrayList<>();
    private Exemple primaryExample;
    private Ressource primaryImage;
    private final VBox extraExamplesBox = new VBox(6);
    private final VBox extraResourcesBox = new VBox(6);

    LeconStudioView(CoursFlow flow, Cours course, Chapitre chapter, Lecon lesson) {
        super(0);
        this.flow = flow;
        this.course = course;
        this.initialChapter = chapter;
        this.lesson = lesson;

        // Variables de charte SANS fond de page : la fenêtre modale gère fond, flou et centrage
        getStyleClass().add("cr-vars");
        setStyle("-fx-background-color: transparent;");
        setAlignment(Pos.TOP_CENTER);
        setFillWidth(true);
        setMaxWidth(920);
        attachStyles(this);
        this.dismiss = () -> flow.detail(course);   // secours si aucune fenêtre modale

        int initOrder = lesson == null ? chapter.getLecons().size() + 1 : Math.max(1, lesson.getOrdre());
        int initMinutes = lesson == null ? 15 : Math.max(1, lesson.getDureeMinutes());
        orderSpinner = TeacherUi.spinner(1, 99, initOrder);
        durationSpinner = TeacherUi.spinner(1, 600, initMinutes);

        configureFields();
        loadLessonData();

        VBox studio = buildStudioCard();
        studio.setMaxWidth(920);
        getChildren().add(studio);
    }

    /** Appelé par CoursFlow.lessonEditor : branche la fermeture et le remplacement de contenu. */
    void bind(Runnable dismiss, Consumer<Region> swapper) {
        this.dismiss = dismiss;
        this.swapper = swapper;
        this.inDialog = true;
    }

    /* ===================== CONSTRUCTION DU STUDIO (MODALE C) ===================== */

    private VBox buildStudioCard() {
        StackPane iconBox = new StackPane(new FontIcon("fth-edit-3"));
        iconBox.getStyleClass().add("le-studio-icon");

        HBox badgeLine = new HBox(8,
                lbl("ÉDITEUR DE LEÇON", "cr-badge", "cr-badge-violet-solid"),
                lbl(course.getTitre(), "cr-muted"));
        badgeLine.setAlignment(Pos.CENTER_LEFT);

        Label heading = lbl(lesson == null ? "Ajouter une leçon" : "Modifier la leçon : " + lesson.getTitre(),
                "cr-modal-title", "lv-modal-title");
        VBox headCopy = new VBox(3, badgeLine, heading);
        HBox.setHgrow(headCopy, Priority.ALWAYS);

        Button previewBtn = btn("Aperçu élève", "fth-eye", "btn-yellow", this::openLivePreview);
        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().addAll("cr-del-btn", "lv-close-btn");
        closeBtn.setOnAction(e -> dismiss.run());

        HBox studioHead = new HBox(12, iconBox, headCopy, previewBtn, closeBtn);
        studioHead.setAlignment(Pos.CENTER_LEFT);
        studioHead.getStyleClass().addAll("le-studio-head", "lv-modal-head");

        banner.setWrapText(true);
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.managedProperty().bind(banner.visibleProperty());
        banner.setVisible(false);

        VBox body = new VBox(18, banner, buildBlockA(), buildBlockB(), buildBlockC());
        body.getStyleClass().add("le-studio-body");
        body.setFillWidth(true);

        Label tip = lbl("Astuce : cliquez sur « Aperçu élève » pour vérifier le rendu final avant publication.", "cr-subtle");
        HBox footer = new HBox(10,
                tip,
                spacer(),
                btn("Annuler", null, "btn-secondary", () -> dismiss.run()),
                btn("Enregistrer la leçon", null, "btn-primary", this::save));
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().addAll("le-studio-footer", "lv-modal-footer");

        VBox card = new VBox(0, studioHead, body, footer);
        card.getStyleClass().addAll("le-studio-card", "lv-modal-card");
        card.setFillWidth(true);
        return card;
    }

    private VBox buildBlockA() {
        GridPane row = new GridPane();
        row.setHgap(12);
        double[] widths = {48.0, 14.0, 16.0, 22.0};
        for (double w : widths) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(w);
            cc.setHgrow(Priority.ALWAYS);
            row.getColumnConstraints().add(cc);
        }
        row.add(field("Titre de la leçon", true, titleField), 0, 0);
        row.add(field("Ordre", true, orderSpinner), 1, 0);
        row.add(field("Durée (min)", false, durationSpinner), 2, 0);
        row.add(field("Chapitre", false, chapterCombo), 3, 0);

        return studioBlock("A", "le-step-dark",
                "INFORMATIONS GÉNÉRALES DE LA LEÇON",
                "Les champs marqués * sont obligatoires",
                row,
                field("Objectif pédagogique (Description)", true, descField));
    }

    private VBox buildBlockB() {
        FlowPane textTools = new FlowPane(6, 6,
                toolBtn("+ Titre", false, () -> insertContent("\n## ")),
                toolBtn("+ Liste", false, () -> insertContent("\n- Point clé : ")),
                toolBtn("+ Gras", false, () -> wrapContent("**", "**")),
                toolBtn("+ Remarque", false, () -> insertContent("\nRemarque : ")),
                toolBtn("+ Tableau", false, () -> insertContent(TABLE_SNIPPET)),
                toolBtn("+ Image", false, this::insertMarkdownImage));
        textTools.setAlignment(Pos.CENTER_LEFT);

        HBox contentHead = new HBox(10,
                lbl("1. Définition & Explication du cours", "pylo-field-label"),
                lbl("*", "pylo-required"),
                spacer(),
                textTools);
        contentHead.setAlignment(Pos.CENTER_LEFT);
        VBox contentGroup = new VBox(7, contentHead, contentArea);

        HBox codeTools = new HBox(6,
                toolBtn("Insérer exemple Variables", true, () -> { codeArea.setText(PRESET_VARS); codeArea.requestFocus(); }),
                toolBtn("Exemple if / else", false, () -> { codeArea.setText(PRESET_IF); codeArea.requestFocus(); }),
                toolBtn("Effacer", false, () -> codeArea.clear()));
        codeTools.setAlignment(Pos.CENTER_RIGHT);

        HBox codeHead = new HBox(10, lbl("2. Exemple de code Python", "pylo-field-label"), spacer(), codeTools);
        codeHead.setAlignment(Pos.CENTER_LEFT);

        Region dot = new Region();
        dot.getStyleClass().add("le-ide-dot");
        HBox ideBar = new HBox(8, dot, lbl("exemple.py", "le-ide-file"), spacer(), lbl("Python 3", "le-ide-lang"));
        ideBar.setAlignment(Pos.CENTER_LEFT);
        ideBar.getStyleClass().add("le-ide-bar");

        VBox ideBox = new VBox(0, ideBar, codeArea);
        ideBox.getStyleClass().add("le-ide-box");

        Button addExBtn = btn("+ Autre exemple de code", "fth-code", "btn-secondary", this::addExtraExample);
        addExBtn.getStyleClass().add("btn-sm");
        VBox codeGroup = new VBox(8, codeHead, ideBox, extraExamplesBox, addExBtn);

        return studioBlock("B", "le-step-violet", "CONTENU PÉDAGOGIQUE & CODE PYTHON", null, contentGroup, codeGroup);
    }

    private VBox buildBlockC() {
        VBox takeawayBox = new VBox(6,
                lbl("3. À retenir (Synthèse clé)", "pylo-field-label"),
                wrap(lbl("Message essentiel mis en avant à la fin de la leçon pour l'apprenant.", "cr-subtle")),
                takeawayField);
        takeawayBox.getStyleClass().add("le-takeaway-box");
        takeawayBox.setMaxWidth(Double.MAX_VALUE);

        Button browseImg = btn("Parcourir", null, "btn-secondary", this::chooseLessonImage);
        browseImg.getStyleClass().add("btn-sm");
        HBox.setHgrow(imageField, Priority.ALWAYS);
        HBox imgRow = new HBox(8, imageField, browseImg);
        imgRow.setAlignment(Pos.CENTER_LEFT);

        imagePreview.setMaxHeight(92);
        imagePreview.managedProperty().bind(imagePreview.visibleProperty());
        refreshImagePreview();

        VBox imgBox = new VBox(7,
                lbl("Illustration / Schéma (URL ou fichier)", "pylo-field-label"),
                imgRow,
                imagePreview);
        imgBox.getStyleClass().add("cr-form-box");
        imgBox.setMaxWidth(Double.MAX_VALUE);

        GridPane split = new GridPane();
        split.setHgap(14);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(58.0);
        c1.setHgrow(Priority.ALWAYS);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(42.0);
        c2.setHgrow(Priority.ALWAYS);
        split.getColumnConstraints().addAll(c1, c2);
        split.add(takeawayBox, 0, 0);
        split.add(imgBox, 1, 0);

        Button addResBtn = btn("+ Ajouter une ressource (PDF, vidéo, lien)", "fth-paperclip", "btn-secondary", this::addExtraResource);
        addResBtn.getStyleClass().add("btn-sm");
        VBox resSection = new VBox(8, lbl("Ressources complémentaires", "pylo-field-label"), extraResourcesBox, addResBtn);

        return studioBlock("C", "le-step-yellow", "SYNTHÈSE & SUPPORT VISUEL", null, split, resSection);
    }

    private static VBox studioBlock(String letter, String badgeClass, String title, String hint, Node... body) {
        Label badge = lbl(letter, "le-step-badge", badgeClass);
        HBox head = new HBox(8, badge, lbl(title, "le-block-title"));
        if (hint != null) {
            head.getChildren().addAll(spacer(), lbl(hint, "cr-subtle"));
        }
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("le-block-head");

        VBox block = new VBox(14, head);
        block.getChildren().addAll(body);
        block.getStyleClass().add("le-block");
        block.setFillWidth(true);
        return block;
    }

    private static Button toolBtn(String text, boolean violet, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("le-tool-btn");
        if (violet) {
            b.getStyleClass().add("le-tool-violet");
        }
        b.setOnAction(e -> action.run());
        return b;
    }

    /* ===================== CONFIGURATION & CHARGEMENT ===================== */

    private void configureFields() {
        titleField.getStyleClass().add("pylo-input");
        titleField.setPromptText("Ex: Introduction aux variables");

        styleSpinner(orderSpinner);
        styleSpinner(durationSpinner);

        chapterCombo.getStyleClass().add("pylo-select");
        List<Chapitre> chapters = new ArrayList<>(course.getChapitres());
        chapters.sort(Comparator.comparingInt(Chapitre::getOrdre));
        chapterCombo.getItems().setAll(chapters);
        chapterCombo.setConverter(new StringConverter<>() {
            @Override public String toString(Chapitre c) { return c == null ? "" : c.getTitre(); }
            @Override public Chapitre fromString(String s) { return null; }
        });
        chapterCombo.getSelectionModel().select(initialChapter);
        hookPopup(chapterCombo);

        descField.getStyleClass().add("pylo-input");
        descField.setPromptText("Ex: Comprendre comment stocker et afficher des valeurs en mémoire");

        contentArea.getStyleClass().add("pylo-input");
        contentArea.setPromptText("Une variable est un espace mémoire permettant de stocker une valeur...");
        contentArea.setWrapText(true);
        contentArea.setPrefRowCount(6);

        codeArea.getStyleClass().add("le-code-area");
        codeArea.setPromptText("nom = \"Lamia\"\nage = 20\nprint(nom, age)");
        codeArea.setPrefRowCount(6);

        takeawayField.getStyleClass().add("pylo-input");
        takeawayField.setPromptText("Ex: Une variable possède un nom et une valeur.");

        imageField.getStyleClass().add("pylo-input");
        imageField.setPromptText("https://... ou fichier local");
        imageField.textProperty().addListener((o, a, b) -> refreshImagePreview());
    }

    private void loadLessonData() {
        if (lesson == null) {
            renderExtraExamples();
            renderExtraResources();
            return;
        }
        titleField.setText(orDefault(lesson.getTitre(), ""));
        descField.setText(orDefault(lesson.getDescription(), ""));

        String[] split = splitTakeaway(orDefault(lesson.getContenu(), ""));
        contentArea.setText(split[0]);
        takeawayField.setText(split[1]);

        List<Exemple> allEx = lesson.getExemples();
        if (allEx != null && !allEx.isEmpty()) {
            primaryExample = allEx.get(0);
            codeArea.setText(orDefault(primaryExample.getCodeSource(), ""));
            for (int i = 1; i < allEx.size(); i++) {
                extraExamples.add(allEx.get(i));
            }
        }

        List<Ressource> allRes = lesson.getRessources();
        if (allRes != null) {
            for (Ressource r : allRes) {
                if (primaryImage == null && r.getType() == TypeRessource.IMAGE) {
                    primaryImage = r;
                    imageField.setText(orDefault(r.getEmplacement(), ""));
                } else {
                    extraResources.add(r);
                }
            }
        }
        refreshImagePreview();
        renderExtraExamples();
        renderExtraResources();
    }

    /* ===================== SAUVEGARDE & APERÇU EN DIRECT ===================== */

    private void save() {
        commitSpinner(orderSpinner);
        commitSpinner(durationSpinner);

        String name = titleField.getText() == null ? "" : titleField.getText().trim();
        String summary = blankToNull(descField.getText());
        String bodyText = contentArea.getText() == null ? "" : contentArea.getText().trim();
        int targetOrder = TeacherUi.intValue(orderSpinner);
        int mins = TeacherUi.intValue(durationSpinner);

        if (name.isBlank()) {
            showBanner(banner, "Le titre de la leçon est obligatoire.", true);
            titleField.requestFocus();
            return;
        }
        if (bodyText.isBlank()) {
            showBanner(banner, "Le contenu explicatif de la leçon est obligatoire.", true);
            contentArea.requestFocus();
            return;
        }

        String fullContent = combineTakeaway(bodyText, takeawayField.getText());
        List<Exemple> allExamples = buildExamplesList();
        List<Ressource> allResources = buildResourcesList();
        Chapitre targetChapter = chapterCombo.getValue() == null ? initialChapter : chapterCombo.getValue();

        try {
            if (lesson == null) {
                lesson = new Lecon(Cours.nouvelId(), name, summary, fullContent, targetChapter.getLecons().size() + 1, mins);
                targetChapter.ajouterLecon(lesson);
            } else {
                if (targetChapter != initialChapter) {
                    initialChapter.retirerLecon(lesson);
                    targetChapter.ajouterLecon(lesson);
                }
                lesson.setTitre(name);
                lesson.setDescription(summary);
                lesson.setContenu(fullContent);
                lesson.setDureeMinutes(mins);
            }
            lesson.definirExemples(allExamples);
            lesson.definirRessources(allResources);
            adjustLessonOrder(targetChapter, lesson, targetOrder);

            flow.save(course);
            flow.detail(course, "Leçon « " + name + " » enregistrée.");   // la page se rafraîchit derrière
            if (inDialog) {
                dismiss.run();                                              // la fenêtre se ferme en fondu
            }
        } catch (IllegalArgumentException e) {
            showBanner(banner, e.getMessage(), true);
        }
    }

    private void openLivePreview() {
        String name = orDefault(titleField.getText(), "Aperçu Leçon").trim();
        String fullContent = combineTakeaway(orDefault(contentArea.getText(), ""), takeawayField.getText());
        Lecon draft = new Lecon(0, name, blankToNull(descField.getText()), fullContent,
                TeacherUi.intValue(orderSpinner), TeacherUi.intValue(durationSpinner));
        draft.definirExemples(buildExamplesList());
        draft.definirRessources(buildResourcesList());

        if (swapper == null) {
            flow.show(previewLesson(draft, () -> flow.show(this)));
            return;
        }
        /* L'aperçu remplace l'éditeur dans la même fenêtre ; « Retour » restaure l'éditeur intact */
        swapper.accept(framed(previewLesson(draft, () -> swapper.accept(this))));
    }

    private static VBox framed(Node preview) {
        preview.setStyle("-fx-background-color: transparent;");
        VBox frame = new VBox(preview);
        frame.getStyleClass().add("cr-vars");
        frame.setStyle("-fx-background-color: #F8F8FA; -fx-background-radius: 10;"
                + "-fx-border-color: #D2D5DF; -fx-border-radius: 10;"
                + "-fx-effect: dropshadow(gaussian, rgba(10,12,20,0.35), 32, 0.1, 0, 10);");
        return frame;
    }

    private List<Exemple> buildExamplesList() {
        List<Exemple> list = new ArrayList<>();
        String code = codeArea.getText() == null ? "" : codeArea.getText().trim();
        if (!code.isEmpty()) {
            if (primaryExample != null) {
                list.add(new Exemple(primaryExample.getIdExemple(), primaryExample.getTitre(), code,
                        primaryExample.getDescription(), orDefault(primaryExample.getLangage(), "Python"),
                        primaryExample.getResultatAttendu(), primaryExample.getExplication()));
            } else {
                list.add(new Exemple(Cours.nouvelId(), "Exemple Python", code, null, "Python", null, null));
            }
        }
        list.addAll(extraExamples);
        return list;
    }

    private List<Ressource> buildResourcesList() {
        List<Ressource> list = new ArrayList<>();
        String imgUrl = blankToNull(imageField.getText());
        if (imgUrl != null) {
            int id = primaryImage == null ? Cours.nouvelId() : primaryImage.getIdRessource();
            String t = primaryImage == null ? "Illustration de la leçon" : primaryImage.getTitre();
            list.add(new Ressource(id, t, TypeRessource.IMAGE, imgUrl, null));
        }
        list.addAll(extraResources);
        return list;
    }

    private static void adjustLessonOrder(Chapitre chapter, Lecon target, int desiredOrder) {
        int current = chapter.getLecons().indexOf(target);
        if (current < 0) {
            return;
        }
        int clamped = Math.max(0, Math.min(desiredOrder - 1, chapter.getLecons().size() - 1));
        while (current > clamped) {
            chapter.deplacerLecon(target, -1);
            current--;
        }
        while (current < clamped) {
            chapter.deplacerLecon(target, 1);
            current++;
        }
    }

    /* ===================== OUTILS CONTENU, EXEMPLES & RESSOURCES ===================== */

    private void insertContent(String snippet) {
        contentArea.insertText(contentArea.getCaretPosition(), snippet);
        contentArea.requestFocus();
    }

    private void wrapContent(String before, String after) {
        String sel = contentArea.getSelectedText();
        contentArea.replaceSelection(before + (sel == null || sel.isEmpty() ? "texte" : sel) + after);
        contentArea.requestFocus();
    }

    private void insertMarkdownImage() {
        chooseFile(this, "Choisir une image", "*.png", "*.jpg", "*.jpeg", "*.gif")
                .ifPresent(file -> insertContent("\n![" + file.getName() + "](" + file.getAbsolutePath() + ")\n"));
    }

    private void chooseLessonImage() {
        chooseFile(this, "Choisir un schéma ou une image", "*.png", "*.jpg", "*.jpeg", "*.gif")
                .ifPresent(file -> {
                    imageField.setText(file.getAbsolutePath());
                    refreshImagePreview();
                });
    }

    private void refreshImagePreview() {
        String url = blankToNull(imageField.getText());
        if (url == null) {
            imagePreview.getChildren().clear();
            imagePreview.setVisible(false);
            return;
        }
        imagePreview.getChildren().setAll(cover(url, 86, false));
        imagePreview.setVisible(true);
    }

    private void addExtraExample() {
        askExample(this, null).ifPresent(ex -> {
            extraExamples.add(ex);
            renderExtraExamples();
        });
    }

    private void renderExtraExamples() {
        extraExamplesBox.getChildren().clear();
        for (int i = 0; i < extraExamples.size(); i++) {
            final int idx = i;
            Exemple ex = extraExamples.get(i);
            HBox row = new HBox(8,
                    lbl(orDefault(ex.getLangage(), "Python"), "cr-badge", "cr-badge-pub"),
                    lbl(ex.getTitre(), "cr-chapter-title"),
                    spacer(),
                    iconBtn("fth-edit-2", "Modifier", false, false, () -> askExample(this, ex).ifPresent(updated -> {
                        extraExamples.set(idx, updated);
                        renderExtraExamples();
                    })),
                    iconBtn("fth-trash-2", "Retirer", false, true, () -> {
                        extraExamples.remove(idx);
                        renderExtraExamples();
                    }));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("cr-sub-row");
            extraExamplesBox.getChildren().add(row);
        }
    }

    private void addExtraResource() {
        askResource(this, null).ifPresent(res -> {
            extraResources.add(res);
            renderExtraResources();
        });
    }

    private void renderExtraResources() {
        extraResourcesBox.getChildren().clear();
        if (extraResources.isEmpty()) {
            extraResourcesBox.getChildren().add(lbl("Aucune ressource complémentaire jointe.", "cr-subtle"));
            return;
        }
        for (int i = 0; i < extraResources.size(); i++) {
            final int idx = i;
            Ressource res = extraResources.get(i);
            HBox row = new HBox(8,
                    lbl(res.getType().getLibelle(), "cr-badge", "cr-badge-draft"),
                    new VBox(1, lbl(res.getTitre(), "cr-chapter-title"), lbl(orDefault(res.getEmplacement(), ""), "cr-subtle")),
                    spacer(),
                    iconBtn("fth-edit-2", "Modifier", false, false, () -> askResource(this, res).ifPresent(updated -> {
                        extraResources.set(idx, updated);
                        renderExtraResources();
                    })),
                    iconBtn("fth-trash-2", "Retirer", false, true, () -> {
                        extraResources.remove(idx);
                        renderExtraResources();
                    }));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("cr-sub-row");
            extraResourcesBox.getChildren().add(row);
        }
    }

    /* ===================== DIALOGUES EXEMPLE & RESSOURCE ===================== */

    private static Optional<Exemple> askExample(Node owner, Exemple initial) {
        TextField title = styledInput("Ex: Boucle for sur une liste", initial == null ? "" : initial.getTitre());
        ComboBox<String> lang = new ComboBox<>(FXCollections.observableArrayList("Python", "Java", "C", "SQL", "HTML", "Autre"));
        lang.getStyleClass().add("pylo-select");
        lang.setValue(initial == null ? "Python" : orDefault(initial.getLangage(), "Python"));
        hookPopup(lang);

        TextArea code = new TextArea(initial == null ? "" : orDefault(initial.getCodeSource(), ""));
        code.getStyleClass().add("le-code-area");
        code.setPrefRowCount(6);
        TextArea result = new TextArea(initial == null ? "" : orDefault(initial.getResultatAttendu(), ""));
        result.getStyleClass().add("pylo-input");
        result.setPrefRowCount(2);
        TextArea explain = new TextArea(initial == null ? "" : orDefault(initial.getExplication(), ""));
        explain.getStyleClass().add("pylo-input");
        explain.setWrapText(true);
        explain.setPrefRowCount(2);

        return askDialog(owner, initial == null ? "Ajouter un exemple de code" : "Modifier l'exemple", () -> {
                    if (title.getText() == null || title.getText().isBlank()) {
                        throw new IllegalArgumentException("Le titre de l'exemple est obligatoire.");
                    }
                    if (code.getText() == null || code.getText().isBlank()) {
                        throw new IllegalArgumentException("Le code source est obligatoire.");
                    }
                    return new Exemple(initial == null ? Cours.nouvelId() : initial.getIdExemple(),
                            title.getText().trim(), code.getText(), null, lang.getValue(),
                            blankToNull(result.getText()), blankToNull(explain.getText()));
                }, field("Titre de l'exemple", true, title),
                field("Langage", false, lang),
                field("Code source", true, code),
                field("Résultat attendu", false, result),
                field("Explication", false, explain));
    }

    private static Optional<Ressource> askResource(Node owner, Ressource initial) {
        ComboBox<TypeRessource> type = new ComboBox<>(FXCollections.observableArrayList(TypeRessource.values()));
        type.getStyleClass().add("pylo-select");
        type.setConverter(new StringConverter<>() {
            @Override public String toString(TypeRessource t) { return t == null ? "" : t.getLibelle(); }
            @Override public TypeRessource fromString(String s) { return null; }
        });
        type.setValue(initial == null ? TypeRessource.PDF : initial.getType());
        hookPopup(type);

        TextField title = styledInput("Ex: Aide-mémoire Python", initial == null ? "" : initial.getTitre());
        TextField loc = styledInput("Chemin du fichier ou https://...", initial == null ? "" : initial.getEmplacement());
        HBox.setHgrow(loc, Priority.ALWAYS);

        Button browse = btn("Parcourir", "fth-folder", "btn-secondary", () ->
                chooseFile(loc, "Choisir un fichier", patterns(type.getValue()))
                        .ifPresent(file -> loc.setText(file.getAbsolutePath())));
        browse.setDisable(type.getValue() == TypeRessource.LIEN);
        type.valueProperty().addListener((o, a, t) -> {
            boolean isLink = t == TypeRessource.LIEN;
            browse.setDisable(isLink);
            loc.setPromptText(isLink ? "https://..." : "Chemin du fichier");
        });

        HBox srcRow = new HBox(8, loc, browse);
        srcRow.setAlignment(Pos.CENTER_LEFT);
        TextField desc = styledInput("Description facultative", initial == null ? "" : orDefault(initial.getDescription(), ""));

        return askDialog(owner, initial == null ? "Ajouter une ressource" : "Modifier la ressource", () -> {
            if (title.getText() == null || title.getText().isBlank()) {
                throw new IllegalArgumentException("Le titre de la ressource est obligatoire.");
            }
            if (loc.getText() == null || loc.getText().isBlank()) {
                throw new IllegalArgumentException("Le fichier ou lien est obligatoire.");
            }
            return new Ressource(initial == null ? Cours.nouvelId() : initial.getIdRessource(),
                    title.getText().trim(), type.getValue(), loc.getText().trim(), blankToNull(desc.getText()));
        }, field("Type", true, type), field("Titre", true, title), field("Fichier ou lien", true, srcRow), field("Description", false, desc));
    }

    private static <T> Optional<T> askDialog(Node owner, String title, Supplier<T> supplier, Node... fields) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        if (owner.getScene() != null) {
            dialog.initOwner(owner.getScene().getWindow());
        }
        DialogPane pane = dialog.getDialogPane();
        attachStyles(pane);

        Label err = new Label();
        err.getStyleClass().add("cr-error-banner");
        err.setVisible(false);
        err.setManaged(false);

        VBox content = new VBox(12);
        content.setPrefWidth(520);
        content.getChildren().addAll(fields);
        content.getChildren().add(err);
        pane.setContent(content);

        ButtonType ok = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(ok, ButtonType.CANCEL);

        AtomicReference<T> result = new AtomicReference<>();
        pane.lookupButton(ok).addEventFilter(ActionEvent.ACTION, e -> {
            try {
                result.set(supplier.get());
            } catch (IllegalArgumentException ex) {
                err.setText(ex.getMessage());
                err.setVisible(true);
                err.setManaged(true);
                e.consume();
            }
        });
        dialog.showAndWait();
        return Optional.ofNullable(result.get());
    }

    /* ===================== APERÇU ÉLÈVE UNIFIÉ (COURS OU LEÇON) ===================== */

    static Node previewCourse(Cours course, Runnable back) {
        HBox top = new HBox(12,
                new VBox(4,
                        lbl("VUE ÉTUDIANT EN DIRECT", "cr-badge", "cr-badge-yellow-solid"),
                        lbl(course.getTitre(), "cr-title", "lv-title"),
                        wrap(lbl(orDefault(course.getDescription(), "Aperçu complet du cours côté apprenant."),
                                "cr-subtitle", "lv-subtitle"))),
                spacer(),
                statusBadge(course.getStatut(), true),
                btn("Fermer l'aperçu", null, "btn-dark", back));
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().addAll("cr-header", "lv-header");

        VBox body = new VBox(16);
        List<Chapitre> chapters = new ArrayList<>(course.getChapitres());
        chapters.sort(Comparator.comparingInt(Chapitre::getOrdre));
        int count = 0;
        for (Chapitre ch : chapters) {
            List<Lecon> lessons = new ArrayList<>(ch.getLecons());
            lessons.sort(Comparator.comparingInt(Lecon::getOrdre));
            for (Lecon ls : lessons) {
                count++;
                body.getChildren().add(lessonPreviewCard(ls, count));
            }
        }
        if (count == 0) {
            VBox empty = new VBox(8, lbl("Aucune leçon publiée dans ce cours pour le moment.", "cr-muted"));
            empty.setAlignment(Pos.CENTER);
            empty.setPadding(new Insets(36));
            empty.getStyleClass().add("pylo-card");
            body.getChildren().add(empty);
        }

        return wrapPage(new VBox(18, top, body));
    }

    static Node previewLesson(Lecon lesson, Runnable back) {
        FontIcon eye = new FontIcon("fth-eye");
        eye.getStyleClass().add("pv-banner-icon");
        HBox pvBanner = new HBox(12, eye,
                new VBox(2, lbl("VUE ÉTUDIANT EN DIRECT", "cr-section-kicker"),
                        lbl("Voici exactement ce que vos apprenants verront sur PYLO.", "cr-muted")),
                spacer(),
                btn("Retour", "fth-arrow-left", "btn-secondary", back));
        pvBanner.setAlignment(Pos.CENTER_LEFT);
        pvBanner.getStyleClass().add("pv-banner");

        return wrapPage(new VBox(18, pvBanner, lessonPreviewCard(lesson, Math.max(1, lesson.getOrdre()))));
    }

    private static VBox lessonPreviewCard(Lecon lesson, int num) {
        HBox meta = new HBox(10,
                lbl("Leçon interactive #" + num, "cr-badge", "cr-badge-pub"),
                spacer(),
                lbl("Durée estimée : " + duration(lesson.getDureeMinutes()), "cr-lesson-meta"));
        meta.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(14, meta, wrap(lbl(lesson.getTitre(), "cr-detail-title")));
        if (lesson.getDescription() != null && !lesson.getDescription().isBlank()) {
            card.getChildren().add(wrap(lbl("Objectif : " + lesson.getDescription(), "cr-muted")));
        }

        /* Illustration principale (première ressource IMAGE) */
        for (Ressource r : lesson.getRessources()) {
            if (r.getType() == TypeRessource.IMAGE) {
                Image img = loadImage(r.getEmplacement());
                if (img != null) {
                    ImageView iv = new ImageView(img);
                    iv.setPreserveRatio(true);
                    iv.setFitWidth(620);
                    card.getChildren().add(iv);
                }
                break;
            }
        }

        /* Contenu théorique Markdown (+ encart jaune À retenir) */
        card.getChildren().add(renderMarkdown(lesson.getContenu()));

        /* Exemples de code Python */
        for (Exemple ex : lesson.getExemples()) {
            card.getChildren().add(examplePreviewBlock(ex));
        }

        /* Autres ressources */
        List<Ressource> others = new ArrayList<>();
        boolean skippedFirstImg = false;
        for (Ressource r : lesson.getRessources()) {
            if (!skippedFirstImg && r.getType() == TypeRessource.IMAGE) {
                skippedFirstImg = true;
                continue;
            }
            others.add(r);
        }
        if (!others.isEmpty()) {
            VBox resBox = new VBox(6, lbl("RESSOURCES JOINTES", "cr-section-kicker"));
            for (Ressource r : others) {
                HBox row = new HBox(8,
                        lbl(r.getType().getLibelle(), "cr-badge", "cr-badge-draft"),
                        lbl(r.getTitre(), "cr-chapter-title"),
                        spacer(),
                        lbl(orDefault(r.getDescription(), r.getEmplacement()), "cr-subtle"));
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("cr-sub-row");
                resBox.getChildren().add(row);
            }
            card.getChildren().add(resBox);
        }

        card.getStyleClass().addAll("pylo-card", "pv-card");
        card.setFillWidth(true);
        return card;
    }

    private static VBox examplePreviewBlock(Exemple ex) {
        Region dot = new Region();
        dot.getStyleClass().add("le-ide-dot");
        HBox bar = new HBox(8, dot, lbl(orDefault(ex.getTitre(), "Exemple Python"), "le-ide-file"),
                spacer(), lbl(orDefault(ex.getLangage(), "Python"), "le-ide-lang"));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("le-ide-bar");

        TextArea code = new TextArea(orDefault(ex.getCodeSource(), ""));
        code.setEditable(false);
        code.setPrefRowCount(Math.max(2, Math.min(14, (int) code.getText().lines().count() + 1)));
        code.getStyleClass().add("le-code-area");

        VBox box = new VBox(0, bar, code);
        box.getStyleClass().add("le-ide-box");

        VBox wrap = new VBox(6, box);
        if (ex.getResultatAttendu() != null && !ex.getResultatAttendu().isBlank()) {
            wrap.getChildren().add(lbl("Résultat attendu : " + ex.getResultatAttendu(), "cr-sub-row"));
        }
        if (ex.getExplication() != null && !ex.getExplication().isBlank()) {
            wrap.getChildren().add(wrap(lbl(ex.getExplication(), "cr-muted")));
        }
        return wrap;
    }

    private static VBox renderMarkdown(String markdown) {
        VBox box = new VBox(10);
        if (markdown == null || markdown.isBlank()) {
            box.getChildren().add(lbl("Aucun contenu rédigé.", "cr-subtle"));
            return box;
        }
        List<String> lines = new ArrayList<>();
        markdown.lines().forEach(l -> lines.add(l.strip()));

        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i);
            if (line.isEmpty()) {
                i++;
            } else if (line.startsWith(TAKEAWAY_PREFIX)) {
                HBox tk = new HBox(wrap(lbl("À retenir : " + line.substring(TAKEAWAY_PREFIX.length()).trim(), "pv-takeaway-text")));
                tk.getStyleClass().add("pv-takeaway");
                box.getChildren().add(tk);
                i++;
            } else if (line.startsWith("|")) {
                int end = i;
                while (end < lines.size() && lines.get(end).startsWith("|")) {
                    end++;
                }
                box.getChildren().add(renderTable(lines.subList(i, end)));
                i = end;
            } else if (line.startsWith("#")) {
                int lvl = 0;
                while (lvl < line.length() && line.charAt(lvl) == '#') {
                    lvl++;
                }
                box.getChildren().add(inlineFlow(line.substring(lvl).strip(), "pv-h" + Math.min(3, lvl)));
                i++;
            } else if (IMAGE_MD.matcher(line).matches()) {
                Matcher m = IMAGE_MD.matcher(line);
                m.matches();
                Image img = loadImage(m.group(2));
                if (img != null) {
                    ImageView iv = new ImageView(img);
                    iv.setPreserveRatio(true);
                    iv.setFitWidth(580);
                    box.getChildren().add(iv);
                }
                i++;
            } else if (ORDERED_MD.matcher(line).matches() || BULLET_MD.matcher(line).matches()) {
                Matcher ord = ORDERED_MD.matcher(line);
                Matcher bul = BULLET_MD.matcher(line);
                String marker = ord.matches() ? ord.group(1) + "." : "•";
                String text = ord.matches() ? ord.group(2) : bul.matches() ? bul.group(1) : line;
                Text mark = new Text(marker);
                mark.getStyleClass().add("pv-bullet");
                TextFlow flow = inlineFlow(text, "pv-text");
                HBox.setHgrow(flow, Priority.ALWAYS);
                HBox item = new HBox(8, mark, flow);
                item.setAlignment(Pos.TOP_LEFT);
                box.getChildren().add(item);
                i++;
            } else {
                box.getChildren().add(inlineFlow(line, "pv-text"));
                i++;
            }
        }
        return box;
    }

    private static GridPane renderTable(List<String> rows) {
        GridPane grid = new GridPane();
        int rIdx = 0;
        int cols = 0;
        for (String r : rows) {
            String s = r.strip();
            if (s.startsWith("|")) { s = s.substring(1); }
            if (s.endsWith("|")) { s = s.substring(0, s.length() - 1); }
            String[] parts = s.split("\\|", -1);
            boolean sep = true;
            for (String p : parts) {
                if (!p.strip().matches(":?-{2,}:?")) {
                    sep = false;
                    break;
                }
            }
            if (sep) {
                continue;
            }
            cols = Math.max(cols, parts.length);
            for (int c = 0; c < parts.length; c++) {
                VBox cell = new VBox(inlineFlow(parts[c].strip(), rIdx == 0 ? "pv-h3" : "pv-text"));
                cell.getStyleClass().add(rIdx == 0 ? "pv-th" : "pv-td");
                grid.add(cell, c, rIdx);
            }
            rIdx++;
        }
        for (int c = 0; c < cols; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / cols);
            grid.getColumnConstraints().add(cc);
        }
        return grid;
    }

    private static TextFlow inlineFlow(String text, String baseClass) {
        TextFlow tf = new TextFlow();
        Matcher m = INLINE.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) {
                tf.getChildren().add(textNode(text.substring(last, m.start()), baseClass, null));
            }
            if (m.group(1) != null) {
                tf.getChildren().add(textNode(m.group(1), baseClass, "pv-bold"));
            } else if (m.group(2) != null) {
                tf.getChildren().add(textNode(m.group(2), baseClass, "pv-italic"));
            } else if (m.group(3) != null) {
                tf.getChildren().add(textNode(m.group(3), baseClass, "pv-code-inline"));
            } else {
                tf.getChildren().add(textNode(m.group(4), baseClass, "pv-link"));
            }
            last = m.end();
        }
        if (last < text.length()) {
            tf.getChildren().add(textNode(text.substring(last), baseClass, null));
        }
        return tf;
    }

    private static Text textNode(String s, String base, String mod) {
        Text t = new Text(s);
        t.getStyleClass().add(base);
        if (mod != null) {
            t.getStyleClass().add(mod);
        }
        return t;
    }

    /* ===================== UTILITAIRES INTERNES ===================== */

    private static String[] splitTakeaway(String content) {
        StringBuilder main = new StringBuilder();
        String takeaway = "";
        for (String line : content.split("\\R", -1)) {
            if (line.strip().startsWith(TAKEAWAY_PREFIX)) {
                takeaway = line.strip().substring(TAKEAWAY_PREFIX.length()).trim();
            } else {
                if (main.length() > 0) {
                    main.append('\n');
                }
                main.append(line);
            }
        }
        return new String[]{main.toString().trim(), takeaway};
    }

    private static String combineTakeaway(String body, String takeaway) {
        String cleanBody = body == null ? "" : body.trim();
        String cleanTk = takeaway == null ? "" : takeaway.trim();
        if (cleanTk.isEmpty()) {
            return cleanBody;
        }
        return cleanBody.isEmpty() ? TAKEAWAY_PREFIX + cleanTk : cleanBody + "\n\n" + TAKEAWAY_PREFIX + cleanTk;
    }

    private static TextField styledInput(String prompt, String value) {
        TextField tf = new TextField(value == null ? "" : value);
        tf.getStyleClass().add("pylo-input");
        tf.setPromptText(prompt);
        return tf;
    }

    private static String[] patterns(TypeRessource type) {
        if (type == TypeRessource.PDF) { return new String[]{"*.pdf"}; }
        if (type == TypeRessource.IMAGE) { return new String[]{"*.png", "*.jpg", "*.jpeg", "*.gif"}; }
        if (type == TypeRessource.VIDEO) { return new String[]{"*.mp4", "*.mkv", "*.avi", "*.mov"}; }
        return new String[0];
    }
}