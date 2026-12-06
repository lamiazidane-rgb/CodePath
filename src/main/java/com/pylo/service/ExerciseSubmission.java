package com.pylo.service;

import java.time.LocalDateTime;

/**
 * Soumission d'exercice affichée dans la page Mes résultats.
 */
public record ExerciseSubmission(
        String stationNumber,
        String stationName,
        String courseTitle,
        String exerciseTitle,
        CorrectionType correctionType,
        Status status,
        String teacherComment,
        LocalDateTime submittedAt
) {

    public enum CorrectionType {
        AUTOMATIC("Automatique"),
        TEACHER("Corrigé par l'enseignant");

        private final String label;

        CorrectionType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum Status {
        SUCCESS("Réussi"),
        TO_REVIEW("À revoir"),
        PENDING("En attente");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }
}
