package com.pylo.service;

public record LearnerExercise(
        String stationNumber,
        String stationName,
        String stationIcon,
        String courseTitle,
        String title,
        String prompt,
        Type type,
        Status status,
        int exerciseIndex,
        boolean locked
) {

    public enum Type {
        QCM("QCM", "fth-check-square"),
        PYTHON("Code Python", "fth-code"),
        OPEN("Question ouverte", "fth-edit-3");

        private final String label;
        private final String icon;

        Type(String label, String icon) {
            this.label = label;
            this.icon = icon;
        }

        public String getLabel() {
            return label;
        }

        public String getIcon() {
            return icon;
        }
    }

    public enum Status {
        TODO("À faire"),
        SUCCESS("Réussi"),
        TO_REVIEW("Échoué"),
        PENDING("En attente de correction");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public String stationLabel() {
        return "Station " + stationNumber + " · " + stationName;
    }
}
