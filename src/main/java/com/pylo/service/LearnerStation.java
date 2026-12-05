package com.pylo.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public record LearnerStation(
        String number,
        String name,
        String icon,
        Status status,
        int coursesDone,
        int coursesTotal,
        String difficulty,
        String description,
        List<String> skills,
        LocalDate startDate,
        LocalDate endDate,
        List<Course> courses,
        List<Exercise> exercises,
        GateStatus gate
) {

    public enum Status { VALIDATED, CURRENT, LOCKED }

    public enum CourseStatus {
        TODO("À faire"),
        IN_PROGRESS("En cours"),
        DONE("Terminé");

        private final String label;

        CourseStatus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum GateStatus { CLOSED, OPEN, WAITING, PASSED }

    public record Course(String title, String description, String content, int exercisesDone, int exercisesTotal, CourseStatus status) {
    }

    public int exercisesDoneCount() {
        int done = courses.stream().mapToInt(Course::exercisesDone).sum();
        if (status == Status.VALIDATED) {
            done += (int) exercises.stream().count();
        }
        return done;
    }

    public int exercisesTotalCount() {
        return courses.stream().mapToInt(Course::exercisesTotal).sum() + exercises.size();
    }

    public record Exercise(String title, String difficulty, int points) {
    }

    public String label() {
        return "Station " + number + " : " + name;
    }

    public boolean periodEnded() {
        return LocalDate.now().isAfter(endDate);
    }

    public boolean periodUpcoming() {
        return LocalDate.now().isBefore(startDate);
    }

    public long daysRemaining() {
        return ChronoUnit.DAYS.between(LocalDate.now(), endDate);
    }

    public long daysUntilStart() {
        return ChronoUnit.DAYS.between(LocalDate.now(), startDate);
    }
}
