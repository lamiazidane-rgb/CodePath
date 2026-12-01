package com.pylo.view.pages.teacher.exercice;

import com.pylo.domain.learning.Cours;
import com.pylo.domain.learning.Exercice;
import com.pylo.service.CatalogueService;
import com.pylo.view.pages.teacher.common.DataTable;
import com.pylo.view.pages.teacher.common.DataTable.Column;
import com.pylo.view.pages.teacher.common.FormDialog;
import com.pylo.view.pages.teacher.common.TeacherPage;
import com.pylo.view.pages.teacher.common.TeacherUi;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.net.URL;
import java.util.List;

/** Catalogue enseignant des exercices, filtrable par cours. */
public class ExerciceView extends TeacherPage {

    private static final String CSS_PATH = "/css/pages/teacher-exercises.css";
    private static final String LEVEL_CSS_PATH = "/css/pages/teacher-level-edit.css";
    private static final String FORM_CSS_PATH = "/css/pages/teacher-exercise-form.css";
    private final CatalogueService catalogue = CatalogueService.getInstance();
    private Cours selectedCourse;

    public ExerciceView() {
        addStylesheet(this, CSS_PATH);
        addStylesheet(this, LEVEL_CSS_PATH);
        getStyleClass().addAll("ex-management-page", "lv-root");
        showList();
    }

    private static void addStylesheet(Node node, String path) {
        URL css = ExerciceView.class.getResource(path);
        if (css != null) {
            String url = css.toExternalForm();
            if (node instanceof javafx.scene.layout.Region region
                    && !region.getStylesheets().contains(url)) {
                region.getStylesheets().add(url);
            }
        }
    }

    @Override
    protected Node buildList(Label message) {
        List<Cours> courses = catalogue.findCours(TeacherUi.currentTeacher());
        List<Exercice> exercises = catalogue.findExercices(TeacherUi.currentTeacher()).stream()
                .filter(exercise -> exercise.getCours() != null)
                .toList();
        long publishedCount = exercises.stream().filter(Exercice::isPublie).count();
        long draftCount = exercises.size() - publishedCount;

        ComboBox<CourseOption> courseFilter = new ComboBox<>();
        courseFilter.getStyleClass().addAll("t-input", "pylo-select");
        courseFilter.setMaxWidth(Double.MAX_VALUE);
        courseFilter.getItems().add(new CourseOption(null, "Tous les cours"));
        courses.stream().map(course -> new CourseOption(course, course.getTitre()))
                .forEach(courseFilter.getItems()::add);
        courseFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(CourseOption option) {
                return option == null ? "" : option.label();
            }

            @Override
            public CourseOption fromString(String value) {
                return null;
            }
        });
        courseFilter.getSelectionModel().select(findSelectedOption(courseFilter));

        DataTable table = new DataTable(
                Column.grow("Exercice"),
                Column.flex("Cours", 180),
                Column.flex("Informations", 220),
                Column.fixed("Statut", 100),
                Column.fixed("Actions", 150));
        table.getStyleClass().add("ex-exercises-table");

        Runnable refresh = () -> {
            CourseOption option = courseFilter.getValue();
            Cours filter = option == null ? null : option.course();
            List<Exercice> visible = exercises.stream()
                    .filter(exercise -> filter == null || filter.equals(exercise.getCours()))
                    .toList();
            table.setItems(visible, exercise -> new Node[]{
                    DataTable.twoLines(exercise.getTitre(), exercise.getEnonce()),
                    DataTable.text(exercise.getCours().getTitre()),
                    details(exercise),
                    TeacherUi.chip(exercise.isPublie() ? "Publié" : "Brouillon",
                            exercise.isPublie() ? "ok" : "neutral"),
                    actions(exercise)
            }, courses.isEmpty()
                    ? "Créez d'abord un cours dans « Gestion des cours »."
                    : "Aucun exercice pour ce cours. Ouvrez un cours et ajoutez-y son premier exercice.");
        };
        courseFilter.valueProperty().addListener((obs, oldValue, newValue) -> {
            selectedCourse = newValue == null ? null : newValue.course();
            refresh.run();
        });
        refresh.run();

        HBox filters = new HBox(12,
                TeacherUi.label("Cours", "t-label"),
                courseFilter);
        filters.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(courseFilter, Priority.ALWAYS);

        VBox filterCard = TeacherUi.card(
                TeacherUi.label("Filtrer le catalogue", "ex-section-title"),
                TeacherUi.label("Affichez les exercices d’un cours en particulier.", "ex-section-hint"),
                filters);
        filterCard.getStyleClass().add("ex-filter-card");

        VBox tableCard = TeacherUi.card(table);
        tableCard.getStyleClass().add("ex-table-card");

        HBox metrics = new HBox(14,
                metricCard("Tous les exercices", String.valueOf(exercises.size()), "Dans vos cours", "ex-stat-total"),
                metricCard("Publiés", String.valueOf(publishedCount), "Visibles aux apprenants", "ex-stat-published"),
                metricCard("Brouillons", String.valueOf(draftCount), "Encore modifiables", "ex-stat-draft"));

        Label title = TeacherUi.label("Gestion des exercices", "page-title");
        title.getStyleClass().add("lv-title");
        Label subtitle = TeacherUi.label(
                "Retrouvez, modifiez et publiez les exercices associés à vos cours.",
                "card-text");
        subtitle.getStyleClass().add("lv-subtitle");
        subtitle.setWrapText(true);
        VBox headerCopy = new VBox(5, title, subtitle);
        HBox.setHgrow(headerCopy, Priority.ALWAYS);
        HBox header = new HBox(16, headerCopy,
                TeacherUi.primaryButton("Nouvel exercice", "fth-plus", () -> chooseCourse(courses)));
        header.setAlignment(Pos.BOTTOM_LEFT);
        header.getStyleClass().addAll("ex-management-header", "lv-header");

        VBox container = new VBox(18,
                header,
                message,
                metrics,
                filterCard,
                tableCard);
        container.getStyleClass().add("lv-container");
        return container;
    }

    private CourseOption findSelectedOption(ComboBox<CourseOption> filter) {
        for (CourseOption option : filter.getItems()) {
            if (selectedCourse == null ? option.course() == null : selectedCourse.equals(option.course())) {
                return option;
            }
        }
        return filter.getItems().get(0);
    }

    private Node details(Exercice exercise) {
        int answerCount = exercise.getQuestions().stream()
                .mapToInt(question -> question.getPropositions().size())
                .sum();
        Label classification = TeacherUi.label(
                exercise.getDifficulte() + "  ·  " + exercise.getType().getLibelle(),
                "ex-exercise-classification");
        Label summary = TeacherUi.label(
                exercise.getDureeMinutes() + " min  ·  " + TeacherUi.number(exercise.getBareme()) + " pts"
                        + "  ·  " + exercise.getQuestions().size() + " question(s), "
                        + answerCount + " réponse(s)",
                "ex-exercise-summary");
        summary.setWrapText(true);
        return new VBox(4, classification, summary);
    }

    private VBox metricCard(String title, String value, String note, String tone) {
        VBox card = new VBox(5,
                TeacherUi.label(title, "ex-stat-title"),
                TeacherUi.label(value, "ex-stat-value"),
                TeacherUi.label(note, "ex-stat-note"));
        card.getStyleClass().addAll("ex-stat-card", tone);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private HBox actions(Exercice exercise) {
        HBox buttons = new HBox(5);
        buttons.getChildren().addAll(
                iconButton("fth-edit-2", "Modifier", () -> openForm(exercise.getCours(), exercise, null)),
                iconButton(exercise.isPublie() ? "fth-eye-off" : "fth-upload-cloud",
                        exercise.isPublie() ? "Repasser en brouillon" : "Publier",
                        () -> changePublication(exercise)),
                iconButton("fth-trash-2", "Supprimer", () -> delete(exercise)));
        return buttons;
    }

    private Node iconButton(String icon, String tooltip, Runnable action) {
        return TeacherUi.iconButton(icon, tooltip, "Supprimer".equals(tooltip), action);
    }

    /* ===================== FENÊTRES MODALES CENTRÉES ===================== */

    private boolean canUseDialog() {
        return getScene() != null && getScene().getWindow() != null;
    }

    private void chooseCourse(List<Cours> courses) {
        if (courses.isEmpty()) {
            showList("Créez d'abord un cours : un exercice doit toujours être rattaché à un cours.", true);
            return;
        }
        ComboBox<Cours> course = new ComboBox<>();
        course.getStyleClass().addAll("t-input", "pylo-select");
        course.setMaxWidth(Double.MAX_VALUE);
        course.getItems().setAll(courses);
        course.setConverter(new StringConverter<>() {
            @Override
            public String toString(Cours value) {
                return value == null ? "" : value.getTitre();
            }

            @Override
            public Cours fromString(String value) {
                return null;
            }
        });
        course.getSelectionModel().selectFirst();
        Label error = TeacherUi.messageLabel();
        error.getStyleClass().add("ex-picker-error");
        Label selection = TeacherUi.label(courseSummary(course.getValue()), "ex-picker-summary");
        course.valueProperty().addListener((obs, oldCourse, newCourse) -> {
            selection.setText(courseSummary(newCourse));
            TeacherUi.show(error, null, false);
        });
        VBox selectionCard = TeacherUi.card(
                TeacherUi.label("Cours sélectionné", "ex-picker-card-title"),
                selection);
        selectionCard.getStyleClass().add("ex-picker-card");

        FormDialog[] ref = new FormDialog[1];
        VBox form = new VBox(14,
                TeacherUi.label("Où ajouter cet exercice ?", "ex-picker-title"),
                TeacherUi.label("Choisissez le cours auquel cet exercice sera rattaché.", "ex-picker-hint"),
                TeacherUi.field("Cours *", course),
                selectionCard,
                error,
                pickerActions(course, error, ref));
        form.getStyleClass().addAll("ex-course-picker", "lv-vars", "lv-modal-card");
        for (String path : new String[]{CSS_PATH, LEVEL_CSS_PATH, FORM_CSS_PATH}) {
            URL css = ExerciceView.class.getResource(path);
            if (css != null) {
                form.getStylesheets().add(css.toExternalForm());
            }
        }
        form.setPrefWidth(460);

        if (canUseDialog()) {
            ref[0] = FormDialog.show(this, form, 460);
        } else {
            showModal(form);
        }
    }

    private HBox pickerActions(ComboBox<Cours> course, Label error, FormDialog[] ref) {
        Button cancel = new Button("Annuler");
        cancel.getStyleClass().add("t-btn-secondary");
        cancel.setOnAction(event -> {
            if (ref[0] != null) {
                ref[0].close();
            } else {
                closeModal();
            }
        });

        Button continueButton = TeacherUi.primaryButton("Continuer", "fth-arrow-right", () -> {
            if (course.getValue() == null) {
                TeacherUi.show(error, "Choisissez un cours.", true);
                course.requestFocus();
                return;
            }
            // Même fenêtre : le sélecteur devient le formulaire
            openForm(course.getValue(), null, ref[0]);
        });
        HBox actions = new HBox(8, cancel, continueButton);
        actions.setAlignment(Pos.CENTER_RIGHT);
        return actions;
    }

    private String courseSummary(Cours course) {
        if (course == null) {
            return "Aucun cours sélectionné.";
        }
        String level = course.getNiveau() == null
                ? "Niveau non associé" : TeacherUi.levelLabel(course.getNiveau());
        return course.getTitre() + " · " + level
                + " · " + catalogue.findExercices(course).size() + " exercice(s) déjà associé(s)";
    }

    private void openForm(Cours course, Exercice exercise, FormDialog reuse) {
        FormDialog[] ref = {reuse};
        Runnable close = () -> {
            if (ref[0] != null) {
                ref[0].close();
            } else {
                showList();
            }
        };
        ExerciceFormView form = new ExerciceFormView(course, exercise, close, message -> {
            showList(message, false);      // la liste se rafraîchit derrière…
            if (ref[0] != null) {
                ref[0].close();            // …pendant que la fenêtre disparaît en fondu
            }
        });
        if (ref[0] != null) {
            ref[0].swap(form, 720);
        } else if (canUseDialog()) {
            ref[0] = FormDialog.show(this, form, 720);
        } else {
            showModal(form);
        }
    }

    private void changePublication(Exercice exercise) {
        try {
            catalogue.changerStatutExercice(exercise, !exercise.isPublie());
            showList(exercise.isPublie()
                    ? "L'exercice « " + exercise.getTitre() + " » est publié."
                    : "L'exercice « " + exercise.getTitre() + " » est repassé en brouillon.", false);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showList(exception.getMessage(), true);
        }
    }

    private void delete(Exercice exercise) {
        if (TeacherUi.confirm(this, "Supprimer l'exercice",
                "Supprimer « " + exercise.getTitre() + " » du cours « "
                        + exercise.getCours().getTitre() + " » ?", "Supprimer")) {
            catalogue.supprimerExercice(exercise);
            showList("Exercice « " + exercise.getTitre() + " » supprimé.", false);
        }
    }

    private record CourseOption(Cours course, String label) {}
}