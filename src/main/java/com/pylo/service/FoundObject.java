package com.pylo.service;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Erreur commise en exercice ou en test, suivie dans la page « Objets trouvés ».
 * Aucune bonne réponse n'est stockée ici, en particulier pour les tests.
 */
public record FoundObject(
        Type type,
        String stationNumber,
        String stationName,
        String courseTitle,
        String prompt,
        LocalDateTime occurredAt,
        Status status
) {

    public enum Type {
        EXERCISE("Exercice"),
        TEST("Test — Portillon");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum Status {
        TO_RECOVER("À récupérer"),
        RECOVERED("Récupéré");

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

    public FoundObject withStatus(Status nextStatus) {
        return new FoundObject(type, stationNumber, stationName, courseTitle, prompt, occurredAt, nextStatus);
    }

    public boolean isSameError(FoundObject other) {
        if (other == null) {
            return false;
        }
        return type == other.type
                && Objects.equals(stationNumber, other.stationNumber)
                && Objects.equals(courseTitle, other.courseTitle)
                && Objects.equals(prompt, other.prompt);
    }
}
