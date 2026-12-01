package com.pylo.domain.learning;

import com.pylo.domain.enums.Difficulte;
import com.pylo.domain.enums.TypeExercice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Exercice de cours contenant ses questions et réponses. */
public class Exercice {

    private final int idExercice;
    private String titre;
    private String enonce;
    private String difficulte;
    private TypeExercice type;
    private int dureeMinutes;
    private double bareme;
    private boolean publie;
    private Cours cours;
    private Niveau niveau;
    private final List<QuestionExercice> questions = new ArrayList<>();

    public Exercice(int idExercice, String titre, String enonce, String difficulte, double bareme) {
        this(idExercice, titre, enonce, difficulte, TypeExercice.QCM, 15, bareme);
    }

    public Exercice(int idExercice, String titre, String enonce, String difficulte,
                    TypeExercice type, int dureeMinutes, double bareme) {
        this.idExercice = idExercice;
        setTitre(titre);
        setEnonce(enonce);
        setDifficulte(difficulte);
        setType(type);
        setDureeMinutes(dureeMinutes);
        setBareme(bareme);
    }

    public int getIdExercice() { return idExercice; }
    public String getTitre() { return titre; }
    public String getEnonce() { return enonce; }
    public String getDifficulte() { return difficulte; }
    public TypeExercice getType() { return type; }
    public int getDureeMinutes() { return dureeMinutes; }
    public double getBareme() { return bareme; }
    public boolean isPublie() { return publie; }
    public Cours getCours() { return cours; }
    public Niveau getNiveau() { return cours == null ? niveau : cours.getNiveau(); }
    public List<QuestionExercice> getQuestions() { return Collections.unmodifiableList(questions); }

    public void setTitre(String titre) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre de l'exercice est obligatoire.");
        }
        this.titre = titre.trim();
    }

    public void setEnonce(String enonce) {
        if (enonce == null || enonce.isBlank()) {
            throw new IllegalArgumentException("La description et la consigne de l'exercice sont obligatoires.");
        }
        this.enonce = enonce.trim();
    }

    public void setDifficulte(String difficulte) {
        if (difficulte == null || difficulte.isBlank()) {
            throw new IllegalArgumentException("Choisissez la difficulté de l'exercice.");
        }
        this.difficulte = difficulte;
    }

    public void setType(TypeExercice type) {
        this.type = Objects.requireNonNull(type, "Choisissez le type de l'exercice.");
    }

    public void setDureeMinutes(int dureeMinutes) {
        if (dureeMinutes <= 0) {
            throw new IllegalArgumentException("La durée doit être strictement positive.");
        }
        this.dureeMinutes = dureeMinutes;
    }

    public void setBareme(double bareme) {
        if (!Double.isFinite(bareme) || bareme <= 0) {
            throw new IllegalArgumentException("La note maximale doit être strictement positive.");
        }
        this.bareme = bareme;
    }

    public void ajouterQuestion(QuestionExercice question) {
        Objects.requireNonNull(question, "La question est obligatoire.");
        if (question.getExercice() != null && question.getExercice() != this) {
            throw new IllegalArgumentException("Cette question appartient déjà à un autre exercice.");
        }
        if (!questions.contains(question)) {
            questions.add(question);
            question.setExercice(this);
        }
    }

    public void retirerQuestion(QuestionExercice question) {
        if (questions.remove(question)) {
            question.setExercice(null);
        }
    }

    public void remplacerQuestions(List<QuestionExercice> nouvellesQuestions) {
        Objects.requireNonNull(nouvellesQuestions, "La liste des questions est obligatoire.");
        for (QuestionExercice question : List.copyOf(questions)) {
            retirerQuestion(question);
        }
        nouvellesQuestions.forEach(this::ajouterQuestion);
    }

    public List<String> verifierPublication() {
        return verifierPublication(cours);
    }

    public List<String> verifierPublication(Cours coursParent) {
        List<String> errors = new ArrayList<>();
        if (coursParent == null) {
            errors.add("L'exercice doit appartenir à un cours.");
        }
        if (questions.isEmpty()) {
            errors.add("L'exercice doit contenir au moins une question.");
        }
        for (int i = 0; i < questions.size(); i++) {
            for (String error : questions.get(i).verifier()) {
                errors.add("Question " + (i + 1) + " : " + error);
            }
        }
        return errors;
    }

    public void publier() {
        List<String> errors = verifierPublication();
        if (!errors.isEmpty()) {
            throw new IllegalStateException("Publication impossible : " + errors.get(0));
        }
        publie = true;
    }

    public void repasserEnBrouillon() {
        publie = false;
    }

    void setCours(Cours cours) {
        this.cours = cours;
        if (cours != null) {
            this.niveau = null;
        }
    }

    void setNiveau(Niveau niveau) {
        this.niveau = niveau;
        if (niveau != null) {
            this.cours = null;
        }
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Exercice e && e.idExercice == idExercice);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idExercice);
    }

    @Override
    public String toString() {
        return "Exercice[" + idExercice + ", " + titre + "]";
    }
}
