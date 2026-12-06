package com.pylo.service;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.LocalDateTime;

public final class LearnerResultsState {

    private static final LearnerResultsState INSTANCE = new LearnerResultsState();

    private final ObservableList<ExerciseSubmission> exerciseSubmissions =
            FXCollections.observableArrayList();
    private LearnerAssessmentService.AttemptResult selectedTestResult;

    private LearnerResultsState() {
        seedExerciseSubmissions();
    }

    public static LearnerResultsState getInstance() {
        return INSTANCE;
    }

    public LearnerAssessmentService.AttemptResult getSelectedTestResult() {
        return selectedTestResult;
    }

    public void setSelectedTestResult(LearnerAssessmentService.AttemptResult result) {
        this.selectedTestResult = result;
    }

    public ObservableList<ExerciseSubmission> getExerciseSubmissions() {
        return exerciseSubmissions;
    }

    public void addExerciseSubmission(ExerciseSubmission submission) {
        if (submission != null) {
            exerciseSubmissions.add(0, submission);
        }
    }

    public long correctedExerciseCount() {
        return exerciseSubmissions.stream()
                .filter(s -> s.status() != ExerciseSubmission.Status.PENDING)
                .count();
    }

    public int exerciseSuccessRate() {
        long corrected = correctedExerciseCount();
        if (corrected == 0) {
            return 0;
        }
        long success = exerciseSubmissions.stream()
                .filter(s -> s.status() == ExerciseSubmission.Status.SUCCESS)
                .count();
        return (int) Math.round(success * 100.0 / corrected);
    }

    private void seedExerciseSubmissions() {
        LocalDateTime now = LocalDateTime.now();
        exerciseSubmissions.setAll(
                new ExerciseSubmission("03", "Boucles", "La boucle for", "Nombre d'itérations",
                        ExerciseSubmission.CorrectionType.AUTOMATIC, ExerciseSubmission.Status.TO_REVIEW,
                        null, now.minusDays(2)),
                new ExerciseSubmission("03", "Boucles", "Boucles imbriquées & while", "Dessiner un escalier",
                        ExerciseSubmission.CorrectionType.TEACHER, ExerciseSubmission.Status.PENDING,
                        null, now.minusDays(1)),
                new ExerciseSubmission("02", "Conditions", "Conditions multiples", "Opérateur ET",
                        ExerciseSubmission.CorrectionType.AUTOMATIC, ExerciseSubmission.Status.SUCCESS,
                        "Bonne logique de conditions.", now.minusDays(6))
        );
    }
}
