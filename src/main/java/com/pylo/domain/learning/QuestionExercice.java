package com.pylo.domain.learning;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Question à choix multiple appartenant à un exercice. */
public final class QuestionExercice {

    private final int id;
    private String enonce;
    private String correction;
    private final List<PropositionReponse> propositions = new ArrayList<>();
    private Exercice exercice;

    public QuestionExercice(int id, String enonce, String correction, List<PropositionReponse> propositions) {
        this.id = id;
        setEnonce(enonce);
        setCorrection(correction);
        setPropositions(propositions);
    }

    public int getId() {
        return id;
    }

    public String getEnonce() {
        return enonce;
    }

    public String getCorrection() {
        return correction;
    }

    public List<PropositionReponse> getPropositions() {
        return Collections.unmodifiableList(propositions);
    }

    public Exercice getExercice() {
        return exercice;
    }

    public void setEnonce(String enonce) {
        if (enonce == null || enonce.isBlank()) {
            throw new IllegalArgumentException("La consigne de la question est obligatoire.");
        }
        this.enonce = enonce.trim();
    }

    public void setCorrection(String correction) {
        if (correction == null || correction.isBlank()) {
            throw new IllegalArgumentException("La correction de la question est obligatoire.");
        }
        this.correction = correction.trim();
    }

    public void setPropositions(List<PropositionReponse> answers) {
        Objects.requireNonNull(answers, "Les propositions sont obligatoires.");
        propositions.clear();
        propositions.addAll(answers);
    }

    void setExercice(Exercice exercice) {
        this.exercice = exercice;
    }

    public List<String> verifier() {
        List<String> errors = new ArrayList<>();
        if (enonce == null || enonce.isBlank()) {
            errors.add("La consigne de la question est obligatoire.");
        }
        if (correction == null || correction.isBlank()) {
            errors.add("La correction de la question est obligatoire.");
        }
        if (propositions.size() < 2) {
            errors.add("Un QCM doit contenir au moins deux propositions.");
        }
        if (propositions.stream().noneMatch(PropositionReponse::bonneReponse)) {
            errors.add("Chaque QCM doit avoir au moins une bonne réponse.");
        }
        return errors;
    }
}
