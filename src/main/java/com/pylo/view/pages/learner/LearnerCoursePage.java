package com.pylo.view.pages.learner;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;
import com.pylo.service.ActivityType;
import com.pylo.service.DashboardState;
import com.pylo.service.ExerciseSubmission;
import com.pylo.service.FoundObject;
import com.pylo.service.LearnerCourseContent;
import com.pylo.service.LearnerResultsState;
import com.pylo.service.LearnerStation;
import com.pylo.service.LearnerStationService;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LearnerCoursePage extends VBox {

    private static final Pattern CODE_TOKEN = Pattern.compile(
            "(//[^\\n]*|/\\*.*?\\*/|\"(?:\\\\.|[^\"\\\\])*\""
                    + "|\\b(?:public|private|static|void|int|double|boolean|String|if|else|for|while|return|new|class|final|true|false|null|import|package|System|Scanner)\\b"
                    + "|\\b\\d+(?:\\.\\d+)?\\b)",
            Pattern.DOTALL);

    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();
    private final DashboardState dashboardState = DashboardState.getInstance();
    private final LearnerResultsState resultsState = LearnerResultsState.getInstance();
    private final LearnerStation station;
    private final LearnerStation.Course course;
    private final LearnerCourseContent content;
    private final List<LearnerCourseContent.Quiz> quizzes;

    private final VBox practiceHost = new VBox(10);
    private final Label practiceProgress = new Label();
    private VBox practiceCard;
    private int exerciseIndex;
    private int targetExercise = -1;

    public LearnerCoursePage() {
        super(16);
        getStyleClass().add("page");
        setMinWidth(0);
        URL stylesheet = getClass().getResource("/css/pages/learner-station.css");
        if (stylesheet == null) {
            throw new IllegalStateException("Feuille de style introuvable : /css/pages/learner-station.css");
        }
        getStylesheets().add(stylesheet.toExternalForm());

        station = stationService.getSelectedStation();
        course = stationService.getSelectedCourse();
        content = course == null ? null : LearnerCourseContent.forCourse(course);
        quizzes = content == null ? List.of() : content.exercises();
        targetExercise = stationService.consumeSelectedExerciseIndex();

        getChildren().add(buildBreadcrumb());
        if (course == null || content == null) {
            Label empty = new Label("Aucun cours sélectionné.");
            empty.getStyleClass().add("station-section-subtitle");
            getChildren().add(empty);
            return;
        }
        getChildren().add(LearnerPageChrome.backRow());
        getChildren().addAll(
                buildHeader(),
                buildObjectiveCard(),
                buildLessonCard(),
                buildExamplesCard(),
                buildResourcesCard(),
                buildPracticeCard(),
                buildFooter());
    }

    private HBox buildBreadcrumb() {
        FontIcon backIcon = new FontIcon("fth-arrow-left");
        backIcon.getStyleClass().add("station-back-icon");
        Label back = new Label("Ma Ligne");
        back.getStyleClass().add("station-back-text");
        HBox backBox = new HBox(6, backIcon, back);
        backBox.getStyleClass().add("station-back-link");
        backBox.setAlignment(Pos.CENTER_LEFT);
        backBox.setCursor(Cursor.HAND);
        backBox.setOnMouseClicked(e -> navigation.navigateTo(Route.DASHBOARD));

        Label sep1 = new Label("›");
        sep1.getStyleClass().add("station-breadcrumb-sep");
        Label stationLink = new Label(station.label());
        stationLink.getStyleClass().add("station-breadcrumb-link");
        stationLink.setCursor(Cursor.HAND);
        stationLink.setOnMouseClicked(e -> {
            stationService.openStation(station);
            navigation.navigateTo(Route.STATION_DETAIL);
        });
        Label sep2 = new Label("›");
        sep2.getStyleClass().add("station-breadcrumb-sep");
        Label current = new Label(course != null ? course.title() : "Cours");
        current.getStyleClass().add("station-breadcrumb-current");
        current.setWrapText(true);
        current.setMaxWidth(360);

        HBox row = new HBox(8, backBox, sep1, stationLink, sep2, current);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox buildHeader() {
        int index = station.courses().indexOf(course) + 1;
        Label kicker = new Label("COURS " + String.format("%02d", index) + " · STATION " + station.number());
        kicker.getStyleClass().add("station-kicker");

        Label title = new Label(course.title());
        title.getStyleClass().add("station-title");
        title.setWrapText(true);
        title.setMaxWidth(Double.MAX_VALUE);

        Label status = new Label(course.status().getLabel());
        status.getStyleClass().addAll("station-course-status", courseStatusTone(course.status()));
        Label exercises = new Label(course.exercisesDone() + "/" + course.exercisesTotal() + " exercices réussis");
        exercises.getStyleClass().add("station-meta-pill");
        HBox meta = new HBox(8, status, exercises);
        meta.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label(course.description());
        description.getStyleClass().add("station-description");
        description.setWrapText(true);
        description.setMaxWidth(Double.MAX_VALUE);

        Label skillsLabel = new Label("Compétences travaillées");
        skillsLabel.getStyleClass().add("station-field-label");
        FlowPane skills = new FlowPane(8, 8);
        for (String skill : station.skills()) {
            Label chip = new Label(skill);
            chip.getStyleClass().add("station-skill-chip");
            skills.getChildren().add(chip);
        }
        VBox skillsBlock = new VBox(6, skillsLabel, skills);

        VBox copy = new VBox(8, kicker, title, meta, description, skillsBlock);
        copy.setMinWidth(0);
        copy.setMaxWidth(580);
        HBox.setHgrow(copy, Priority.ALWAYS);

        FontIcon icon = new FontIcon("fth-book-open");
        icon.getStyleClass().add("course-visual-icon");
        StackPane visual = new StackPane(icon);
        visual.getStyleClass().add("course-visual");
        fixSize(visual, 108);

        HBox card = new HBox(20, copy, visual);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().addAll("card", "station-header", "course-header");
        return card;
    }

    private VBox buildObjectiveCard() {
        VBox list = new VBox(8);
        for (String objective : content.objectives()) {
            FontIcon icon = new FontIcon("fth-check-circle");
            icon.getStyleClass().add("course-objective-icon");
            Label text = new Label(objective);
            text.getStyleClass().add("course-objective-text");
            text.setWrapText(true);
            text.setMaxWidth(Double.MAX_VALUE);
            HBox row = new HBox(10, icon, text);
            row.setAlignment(Pos.TOP_LEFT);
            row.getStyleClass().add("course-objective-row");
            list.getChildren().add(row);
        }
        VBox card = new VBox(12,
                sectionHeader("fth-target", "Objectif", "À la fin de ce cours, tu sauras…"),
                list);
        card.getStyleClass().addAll("card", "station-section", "course-objective-card");
        return card;
    }

    private VBox buildLessonCard() {
        VBox parts = new VBox(16);
        for (LearnerCourseContent.LessonPart part : content.lesson()) {
            Label title = new Label(part.title());
            title.getStyleClass().add("course-lesson-title");
            Label text = new Label(part.text());
            text.getStyleClass().add("course-lesson-text");
            text.setWrapText(true);
            text.setMaxWidth(Double.MAX_VALUE);
            VBox block = new VBox(6, title, text);
            if (part.diagram() != null) {
                block.getChildren().add(buildDiagram(part.diagram()));
            }
            block.getStyleClass().add("course-lesson-part");
            parts.getChildren().add(block);
        }
        VBox card = new VBox(14,
                sectionHeader("fth-book-open", "Leçon", "Contenu structuré du cours"),
                parts);
        card.getStyleClass().addAll("card", "station-section", "course-card");
        return card;
    }

    private HBox buildDiagram(LearnerCourseContent.Diagram diagram) {
        Label title = new Label(diagram.title());
        title.getStyleClass().add("course-diagram-title");

        FlowPane flow = new FlowPane(8, 8);
        List<String> steps = diagram.steps();
        for (int i = 0; i < steps.size(); i++) {
            Label step = new Label(steps.get(i));
            step.getStyleClass().add("course-diagram-step");
            flow.getChildren().add(step);
            if (i < steps.size() - 1) {
                FontIcon arrow = new FontIcon("fth-arrow-right");
                arrow.getStyleClass().add("course-diagram-arrow");
                flow.getChildren().add(arrow);
            }
        }

        VBox box = new VBox(8, title, flow);
        box.getStyleClass().add("course-diagram");
        HBox wrapper = new HBox(box);
        wrapper.setAlignment(Pos.CENTER_LEFT);
        return wrapper;
    }

    private VBox buildExamplesCard() {
        VBox examples = new VBox(14);
        for (LearnerCourseContent.CodeExample example : content.examples()) {
            examples.getChildren().add(buildExample(example));
        }
        VBox card = new VBox(14,
                sectionHeader("fth-code", "Exemples de code",
                        content.examples().size() + " exemple(s) expliqué(s)"),
                examples);
        card.getStyleClass().addAll("card", "station-section", "course-card");
        return card;
    }

    private VBox buildExample(LearnerCourseContent.CodeExample example) {
        Label title = new Label(example.title());
        title.getStyleClass().add("course-example-title");
        title.setWrapText(true);
        Label language = new Label(example.language());
        language.getStyleClass().add("course-example-lang");
        HBox head = new HBox(10, title, spacer(), language);
        head.setAlignment(Pos.CENTER_LEFT);

        Button copy = new Button("Copier");
        copy.getStyleClass().add("course-code-copy");
        copy.setGraphic(new FontIcon("fth-copy"));
        copy.setContentDisplay(javafx.scene.control.ContentDisplay.LEFT);
        copy.setGraphicTextGap(6);
        copy.setOnAction(e -> {
            ClipboardContent clipboardContent = new ClipboardContent();
            clipboardContent.putString(example.code());
            Clipboard.getSystemClipboard().setContent(clipboardContent);
            copy.setText("Copié !");
            PauseTransition pause = new PauseTransition(Duration.seconds(1.4));
            pause.setOnFinished(event -> copy.setText("Copier"));
            pause.play();
        });

        Label codeLanguage = new Label(example.language());
        codeLanguage.getStyleClass().add("course-code-lang");
        HBox codeHeader = new HBox(8, codeLanguage, spacer(), copy);
        codeHeader.setAlignment(Pos.CENTER_LEFT);
        codeHeader.getStyleClass().add("course-code-header");

        TextFlow code = highlightedCode(example.code());
        code.getStyleClass().add("course-code-flow");

        VBox codeBlock = new VBox(codeHeader, code);
        codeBlock.getStyleClass().add("course-code-block");

        Label explainTitle = new Label("EXPLICATION");
        explainTitle.getStyleClass().add("course-sub-label");
        Label explainText = new Label(example.explanation());
        explainText.getStyleClass().add("course-explain-text");
        explainText.setWrapText(true);
        explainText.setMaxWidth(Double.MAX_VALUE);
        VBox explain = new VBox(4, explainTitle, explainText);
        explain.getStyleClass().add("course-explain");

        VBox block = new VBox(10, head, codeBlock, explain);
        block.getStyleClass().add("course-example");
        return block;
    }

    private TextFlow highlightedCode(String source) {
        TextFlow flow = new TextFlow();
        Matcher matcher = CODE_TOKEN.matcher(source);
        int last = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                addCodeText(flow, source.substring(last, matcher.start()), "course-code-plain");
            }
            String token = matcher.group();
            String tone;
            if (token.startsWith("//") || token.startsWith("/*")) {
                tone = "course-code-comment";
            } else if (token.startsWith("\"")) {
                tone = "course-code-string";
            } else if (token.matches("\\d+(?:\\.\\d+)?")) {
                tone = "course-code-number";
            } else {
                tone = "course-code-keyword";
            }
            addCodeText(flow, token, tone);
            last = matcher.end();
        }
        if (last < source.length()) {
            addCodeText(flow, source.substring(last), "course-code-plain");
        }
        return flow;
    }

    private void addCodeText(TextFlow flow, String text, String tone) {
        Text node = new Text(text);
        node.getStyleClass().add(tone);
        flow.getChildren().add(node);
    }

    private VBox buildResourcesCard() {
        VBox rows = new VBox(10);
        for (LearnerCourseContent.Resource resource : content.resources()) {
            rows.getChildren().add(buildResourceRow(resource));
        }
        VBox card = new VBox(14,
                sectionHeader("fth-paperclip", "Ressources",
                        "Ajoutées par l'enseignant pour aller plus loin"),
                rows);
        card.getStyleClass().addAll("card", "station-section", "course-card");
        return card;
    }

    private HBox buildResourceRow(LearnerCourseContent.Resource resource) {
        String iconLiteral = switch (resource.type()) {
            case PDF -> "fth-file-text";
            case VIDEO -> "fth-video";
            case LINK -> "fth-link";
            case FILE -> "fth-file";
        };
        String tone = switch (resource.type()) {
            case PDF -> "course-tone-rose";
            case VIDEO -> "course-tone-orange";
            case LINK -> "course-tone-blue";
            case FILE -> "course-tone-violet";
        };
        FontIcon icon = new FontIcon(iconLiteral);
        icon.getStyleClass().add("course-resource-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().addAll("course-resource-icon-box", tone);
        fixSize(iconBox, 42);

        Label title = new Label(resource.title());
        title.getStyleClass().add("course-resource-title");
        title.setWrapText(true);
        Label detail = new Label(resource.detail());
        detail.getStyleClass().add("course-resource-detail");
        detail.setWrapText(true);
        VBox copy = new VBox(2, title, detail);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Label type = new Label(resourceTypeLabel(resource.type()));
        type.getStyleClass().add("course-resource-type");

        HBox row = new HBox(14, iconBox, copy, type);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("course-resource-row");
        return row;
    }

    private VBox buildPracticeCard() {
        practiceHost.setMinWidth(0);
        practiceProgress.getStyleClass().add("course-exercise-progress");
        practiceCard = new VBox(12,
                sectionHeader("fth-play-circle", "À toi de jouer",
                        "Un exercice à la fois, avec une vérification immédiate"),
                practiceProgress,
                practiceHost);
        practiceCard.getStyleClass().addAll("card", "station-section", "course-practice-card");
        if (quizzes.isEmpty()) {
            practiceProgress.setText("Aucun exercice pour ce cours.");
        } else {
            int start = targetExercise >= 0 && targetExercise < quizzes.size() ? targetExercise : 0;
            showExercise(start);
            if (targetExercise >= 0) {
                scrollToPractice();
            }
        }
        return practiceCard;
    }

    private void scrollToPractice() {
        Platform.runLater(() -> Platform.runLater(() -> {
            if (practiceCard == null) {
                return;
            }
            Parent parent = practiceCard.getParent();
            while (parent != null && !(parent instanceof ScrollPane)) {
                parent = parent.getParent();
            }
            if (!(parent instanceof ScrollPane scroll) || !(scroll.getContent() instanceof Parent contentNode)) {
                return;
            }
            contentNode.applyCss();
            contentNode.layout();
            Bounds targetBounds = practiceCard.localToScene(practiceCard.getBoundsInLocal());
            Bounds contentBounds = contentNode.localToScene(contentNode.getBoundsInLocal());
            double offset = targetBounds.getMinY() - contentBounds.getMinY() - 24;
            double scrollable = contentNode.getBoundsInLocal().getHeight()
                    - scroll.getViewportBounds().getHeight();
            if (scrollable > 0) {
                scroll.setVvalue(Math.max(0, Math.min(1, offset / scrollable)));
            }
        }));
    }

    private void showExercise(int index) {
        exerciseIndex = index;
        practiceHost.getChildren().clear();
        practiceProgress.setText("Exercice " + (index + 1) + " sur " + quizzes.size());
        LearnerCourseContent.Quiz quiz = quizzes.get(index);
        VBox exerciseCard = quiz.teacherReview()
                ? buildTeacherExercise(quiz)
                : buildQuizExercise(quiz);
        if (index == targetExercise) {
            Label target = new Label("Exercice sélectionné");
            target.getStyleClass().add("course-exercise-target-chip");
            exerciseCard.getChildren().add(0, target);
            exerciseCard.getStyleClass().add("course-exercise-target");
        }
        practiceHost.getChildren().add(exerciseCard);
    }

    private VBox buildQuizExercise(LearnerCourseContent.Quiz quiz) {
        Label title = new Label(quiz.title());
        title.getStyleClass().add("course-exercise-title");
        Label prompt = new Label(quiz.prompt());
        prompt.getStyleClass().add("course-exercise-prompt");
        prompt.setWrapText(true);
        prompt.setMaxWidth(Double.MAX_VALUE);

        ToggleGroup group = new ToggleGroup();
        VBox choices = new VBox(8);
        List<RadioButton> buttons = new ArrayList<>();
        for (int i = 0; i < quiz.choices().size(); i++) {
            RadioButton choice = new RadioButton(quiz.choices().get(i));
            choice.setToggleGroup(group);
            choice.setUserData(i);
            choice.setWrapText(true);
            choice.setMaxWidth(Double.MAX_VALUE);
            choice.getStyleClass().add("course-choice");
            buttons.add(choice);
            choices.getChildren().add(choice);
        }

        Label feedback = new Label();
        feedback.setWrapText(true);
        feedback.setMaxWidth(Double.MAX_VALUE);
        hideFeedback(feedback);

        Button check = new Button("Vérifier");
        check.getStyleClass().add("station-primary-button");
        Button retry = new Button("Réessayer");
        retry.getStyleClass().add("station-secondary-button");
        retry.setVisible(false);
        retry.setManaged(false);
        Button next = new Button(exerciseIndex + 1 < quizzes.size() ? "Exercice suivant" : "Terminer les exercices");
        next.getStyleClass().add("station-secondary-button");
        next.setVisible(false);
        next.setManaged(false);

        check.setOnAction(e -> {
            Toggle selected = group.getSelectedToggle();
            if (selected == null) {
                showFeedback(feedback, "Choisis une réponse avant de vérifier.", "course-feedback-info");
                return;
            }
            int answer = (int) selected.getUserData();
            if (answer == quiz.correctIndex()) {
                buttons.forEach(button -> button.setDisable(true));
                check.setVisible(false);
                check.setManaged(false);
                showFeedback(feedback, "Bonne réponse ! " + quiz.explanation(), "course-feedback-success");
                next.setVisible(true);
                next.setManaged(true);
                dashboardState.addActivity("Exercice réussi — " + quiz.title(), ActivityType.EXERCISE);
                dashboardState.markFoundObjectRecovered(
                        FoundObject.Type.EXERCISE, station.number(), course.title(), quiz.prompt());
                resultsState.addExerciseSubmission(new ExerciseSubmission(
                        station.number(), station.name(), course.title(), quiz.title(),
                        ExerciseSubmission.CorrectionType.AUTOMATIC, ExerciseSubmission.Status.SUCCESS,
                        null, LocalDateTime.now()));
            } else {
                check.setVisible(false);
                check.setManaged(false);
                retry.setVisible(true);
                retry.setManaged(true);
                boolean added = dashboardState.addFoundObject(new FoundObject(
                        FoundObject.Type.EXERCISE,
                        station.number(),
                        station.name(),
                        course.title(),
                        quiz.prompt(),
                        LocalDateTime.now(),
                        FoundObject.Status.TO_RECOVER));
                if (added) {
                    resultsState.addExerciseSubmission(new ExerciseSubmission(
                            station.number(), station.name(), course.title(), quiz.title(),
                            ExerciseSubmission.CorrectionType.AUTOMATIC, ExerciseSubmission.Status.TO_REVIEW,
                            null, LocalDateTime.now()));
                }
                String message = "Ce n'est pas la bonne réponse. Réessaie !"
                        + (added ? " Un objet a été ajouté à tes Objets trouvés." : "");
                showFeedback(feedback, message, "course-feedback-error");
            }
        });

        retry.setOnAction(e -> {
            group.selectToggle(null);
            retry.setVisible(false);
            retry.setManaged(false);
            check.setVisible(true);
            check.setManaged(true);
            hideFeedback(feedback);
        });

        next.setOnAction(e -> {
            if (exerciseIndex + 1 < quizzes.size()) {
                showExercise(exerciseIndex + 1);
            } else {
                showPracticeComplete();
            }
        });

        HBox actions = new HBox(10, check, retry, next);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, title, prompt, choices, actions, feedback);
        card.getStyleClass().add("course-exercise");
        return card;
    }

    private VBox buildTeacherExercise(LearnerCourseContent.Quiz quiz) {
        Label title = new Label(quiz.title());
        title.getStyleClass().add("course-exercise-title");
        Label prompt = new Label(quiz.prompt());
        prompt.getStyleClass().add("course-exercise-prompt");
        prompt.setWrapText(true);
        prompt.setMaxWidth(Double.MAX_VALUE);

        TextArea answer = new TextArea();
        answer.setPromptText("Écris ta réponse ici…");
        answer.setPrefRowCount(4);
        answer.getStyleClass().add("course-answer-area");

        Label feedback = new Label();
        feedback.setWrapText(true);
        feedback.setMaxWidth(Double.MAX_VALUE);
        hideFeedback(feedback);

        Button send = new Button("Envoyer pour correction");
        send.getStyleClass().add("station-primary-button");
        Button next = new Button(exerciseIndex + 1 < quizzes.size() ? "Exercice suivant" : "Terminer les exercices");
        next.getStyleClass().add("station-secondary-button");
        next.setVisible(false);
        next.setManaged(false);

        send.setOnAction(e -> {
            if (answer.getText() == null || answer.getText().isBlank()) {
                showFeedback(feedback, "Écris une réponse avant de l'envoyer.", "course-feedback-info");
                return;
            }
            answer.setDisable(true);
            send.setVisible(false);
            send.setManaged(false);
            showFeedback(feedback, "En attente de correction.", "course-feedback-waiting");
            next.setVisible(true);
            next.setManaged(true);
            resultsState.addExerciseSubmission(new ExerciseSubmission(
                    station.number(), station.name(), course.title(), quiz.title(),
                    ExerciseSubmission.CorrectionType.TEACHER, ExerciseSubmission.Status.PENDING,
                    null, LocalDateTime.now()));
            dashboardState.addActivity("Exercice envoyé — " + quiz.title(), ActivityType.EXERCISE);
        });

        next.setOnAction(e -> {
            if (exerciseIndex + 1 < quizzes.size()) {
                showExercise(exerciseIndex + 1);
            } else {
                showPracticeComplete();
            }
        });

        HBox actions = new HBox(10, send, next);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, title, prompt, answer, actions, feedback);
        card.getStyleClass().add("course-exercise");
        return card;
    }

    private void showPracticeComplete() {
        practiceProgress.setText("Exercices terminés");
        practiceHost.getChildren().clear();
        FontIcon icon = new FontIcon("fth-check-circle");
        icon.getStyleClass().add("course-complete-icon");
        Label title = new Label("Tous les exercices sont terminés.");
        title.getStyleClass().add("course-complete-title");
        Label text = new Label("Tu peux maintenant valider le cours avec le bouton J'ai terminé.");
        text.getStyleClass().add("course-complete-text");
        text.setWrapText(true);
        text.setMaxWidth(Double.MAX_VALUE);
        HBox row = new HBox(12, icon, new VBox(3, title, text));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("course-complete");
        practiceHost.getChildren().add(row);
    }

    private VBox buildFooter() {
        int index = station.courses().indexOf(course);
        Label title = new Label("Terminer ce cours");
        title.getStyleClass().add("course-footer-title");
        Label text = new Label("Valide ta progression, puis continue ton parcours.");
        text.getStyleClass().add("course-footer-text");
        text.setWrapText(true);

        Button done = new Button("J'ai terminé");
        done.getStyleClass().add("station-primary-button");
        Button previous = new Button("Cours précédent");
        previous.getStyleClass().add("station-secondary-button");
        previous.setDisable(index <= 0);
        previous.setOnAction(e -> {
            if (index > 0) {
                openCourse(station.courses().get(index - 1));
            }
        });

        Button next = new Button("Cours suivant");
        next.getStyleClass().add("station-secondary-button");
        if (index >= 0 && index < station.courses().size() - 1) {
            next.setOnAction(e -> openCourse(station.courses().get(index + 1)));
        } else {
            next.setText("Passer le Portillon");
            next.setGraphic(new FontIcon("fth-log-in"));
            next.setOnAction(e -> {
                stationService.openStation(station);
                navigation.navigateTo(Route.STATION_DETAIL);
            });
        }

        Label doneFeedback = new Label();
        doneFeedback.getStyleClass().add("course-footer-feedback");
        doneFeedback.setVisible(false);
        doneFeedback.setManaged(false);

        done.setOnAction(e -> {
            dashboardState.addActivity("Cours terminé — " + course.title(), ActivityType.COURSE);
            done.setText("Cours terminé");
            done.setDisable(true);
            doneFeedback.setText("Cours terminé. Bien joué !");
            doneFeedback.setVisible(true);
            doneFeedback.setManaged(true);
        });

        HBox actions = new HBox(10, done, previous, next);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(12, new VBox(2, title, text), actions, doneFeedback);
        card.getStyleClass().addAll("card", "station-section", "course-footer");
        return card;
    }

    private HBox sectionHeader(String iconLiteral, String title, String subtitle) {
        FontIcon icon = new FontIcon(iconLiteral);
        icon.getStyleClass().add("course-section-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("course-section-icon-box");
        fixSize(iconBox, 36);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("course-section-title");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("course-section-subtitle");
        subtitleLabel.setWrapText(true);
        VBox copy = new VBox(2, titleLabel, subtitleLabel);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox header = new HBox(12, iconBox, copy);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private void showFeedback(Label feedback, String message, String tone) {
        feedback.setText(message);
        feedback.getStyleClass().setAll("course-feedback", tone);
        feedback.setVisible(true);
        feedback.setManaged(true);
    }

    private void hideFeedback(Label feedback) {
        feedback.setText("");
        feedback.setVisible(false);
        feedback.setManaged(false);
    }

    private void openCourse(LearnerStation.Course target) {
        stationService.openStation(station);
        stationService.openCourse(target);
        navigation.refresh();
    }

    private String courseStatusTone(LearnerStation.CourseStatus status) {
        return switch (status) {
            case DONE -> "course-status-done";
            case IN_PROGRESS -> "course-status-progress";
            case TODO -> "course-status-todo";
        };
    }

    private String resourceTypeLabel(LearnerCourseContent.ResourceType type) {
        return switch (type) {
            case PDF -> "PDF";
            case VIDEO -> "Vidéo";
            case LINK -> "Lien";
            case FILE -> "Fichier";
        };
    }

    private Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void fixSize(Region region, double size) {
        region.setMinSize(size, size);
        region.setPrefSize(size, size);
        region.setMaxSize(size, size);
    }
}

