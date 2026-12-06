package com.pylo.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Construit la liste des exercices de l'apprenant à partir du contenu des cours.
 * Le statut combine les soumissions corrigées et les objets trouvés encore à récupérer.
 */
public final class LearnerExerciseService {

    private static final LearnerExerciseService INSTANCE = new LearnerExerciseService();

    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final LearnerResultsState resultsState = LearnerResultsState.getInstance();
    private final DashboardState dashboardState = DashboardState.getInstance();

    private LearnerExerciseService() {}

    public static LearnerExerciseService getInstance() {
        return INSTANCE;
    }

    public List<LearnerExercise> getExercises() {
        List<LearnerExercise> exercises = new ArrayList<>();
        for (LearnerStation station : stationService.getStations()) {
            boolean locked = station.status() == LearnerStation.Status.LOCKED;
            for (LearnerStation.Course course : station.courses()) {
                LearnerCourseContent content = LearnerCourseContent.forCourse(course);
                List<LearnerCourseContent.Quiz> quizzes = content.exercises();
                for (int i = 0; i < quizzes.size(); i++) {
                    LearnerCourseContent.Quiz quiz = quizzes.get(i);
                    exercises.add(new LearnerExercise(
                            station.number(),
                            station.name(),
                            station.icon(),
                            course.title(),
                            quiz.title(),
                            quiz.prompt(),
                            typeOf(quiz),
                            statusOf(station, course, quiz),
                            i,
                            locked
                    ));
                }
            }
        }
        return List.copyOf(exercises);
    }

    private LearnerExercise.Type typeOf(LearnerCourseContent.Quiz quiz) {
        if (!quiz.teacherReview()) {
            return LearnerExercise.Type.QCM;
        }
        String text = (quiz.title() + " " + quiz.prompt()).toLowerCase(Locale.ROOT);
        if (text.contains("écris") || text.contains("ecris")
                || text.contains("crée") || text.contains("cree")
                || text.contains("code") || text.contains("programme")
                || text.contains("boucle") || text.contains("fonction")
                || text.contains("corrige") || text.contains("refactor")
                || text.contains("implémente") || text.contains("implemente")
                || text.contains("calcul")) {
            return LearnerExercise.Type.PYTHON;
        }
        return LearnerExercise.Type.OPEN;
    }

    private LearnerExercise.Status statusOf(LearnerStation station, LearnerStation.Course course,
                                            LearnerCourseContent.Quiz quiz) {
        LocalDateTime latest = null;
        LearnerExercise.Status status = LearnerExercise.Status.TODO;

        for (ExerciseSubmission submission : resultsState.getExerciseSubmissions()) {
            if (matches(submission, station, course, quiz) && submission.submittedAt() != null
                    && (latest == null || !submission.submittedAt().isBefore(latest))) {
                latest = submission.submittedAt();
                status = submissionStatus(submission.status());
            }
        }

        for (FoundObject object : dashboardState.getFoundObjects()) {
            if (matches(object, station, course, quiz)
                    && (latest == null || object.occurredAt().isAfter(latest))) {
                latest = object.occurredAt();
                status = object.status() == FoundObject.Status.TO_RECOVER
                        ? LearnerExercise.Status.TO_REVIEW
                        : LearnerExercise.Status.SUCCESS;
            }
        }

        return status;
    }

    private boolean matches(ExerciseSubmission submission, LearnerStation station,
                            LearnerStation.Course course, LearnerCourseContent.Quiz quiz) {
        return submission.stationNumber().equals(station.number())
                && submission.courseTitle().equals(course.title())
                && submission.exerciseTitle().equals(quiz.title());
    }

    private boolean matches(FoundObject object, LearnerStation station,
                            LearnerStation.Course course, LearnerCourseContent.Quiz quiz) {
        return object.type() == FoundObject.Type.EXERCISE
                && object.stationNumber().equals(station.number())
                && object.courseTitle() != null
                && object.courseTitle().equals(course.title())
                && object.prompt() != null
                && object.prompt().equals(quiz.prompt());
    }

    private LearnerExercise.Status submissionStatus(ExerciseSubmission.Status status) {
        return switch (status) {
            case SUCCESS -> LearnerExercise.Status.SUCCESS;
            case TO_REVIEW -> LearnerExercise.Status.TO_REVIEW;
            case PENDING -> LearnerExercise.Status.PENDING;
        };
    }
}
