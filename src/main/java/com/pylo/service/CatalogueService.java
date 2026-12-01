package com.pylo.service;

import com.pylo.domain.assessment.Question;
import com.pylo.domain.assessment.Test;
import com.pylo.domain.enums.Difficulte;
import com.pylo.domain.enums.StatutCours;
import com.pylo.domain.enums.TypeExercice;
import com.pylo.domain.learning.Cours;
import com.pylo.domain.learning.Exercice;
import com.pylo.domain.learning.Niveau;
import com.pylo.domain.learning.PropositionReponse;
import com.pylo.domain.learning.QuestionExercice;
import com.pylo.domain.user.Enseignant;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Stockage en mémoire du contenu pédagogique : niveaux, cours, exercices, tests et questions.
 * Toutes les règles métier (validation, relations) restent dans le package {@code domain} :
 * ce service ne fait que créer, retrouver, modifier et supprimer les objets du domaine.
 * Chaque modification est d'abord validée sur un objet temporaire, pour ne jamais laisser
 * une entité à moitié modifiée quand une valeur est refusée (IllegalArgumentException).
 */
public final class CatalogueService {

    private static final CatalogueService INSTANCE = new CatalogueService();

    private final List<Niveau> niveaux = new ArrayList<>();
    private int prochainIdNiveau = 1;
    private int prochainIdCours = 1;
    private int prochainIdExercice = 1;
    private int prochainIdTest = 1;
    private int prochainIdQuestion = 1;

    private CatalogueService() { }

    public static CatalogueService getInstance() { return INSTANCE; }

    /* ---------- Lecture (limitée aux niveaux organisés par l'enseignant) ---------- */

    public List<Niveau> findNiveaux(Enseignant enseignant) {
        return niveaux.stream()
                .filter(n -> enseignant.equals(n.getEnseignant()))
                .sorted(Comparator.comparingInt(Niveau::getOrdre))
                .toList();
    }

    /** Cours de tous les niveaux de l'enseignant, dans l'ordre du parcours. */
    public List<Cours> findCours(Enseignant enseignant) {
        return findNiveaux(enseignant).stream()
                .flatMap(n -> n.getCours().stream().sorted(Comparator.comparingInt(Cours::getOrdre)))
                .toList();
    }

    public List<Exercice> findExercices(Enseignant enseignant) {
        return findNiveaux(enseignant).stream()
                .flatMap(n -> n.getExercices().stream())
                .distinct()
                .toList();
    }

    public List<Exercice> findExercices(Cours cours) {
        return cours == null ? List.of() : cours.getExercices();
    }

    public List<Test> findTests(Enseignant enseignant) {
        return findNiveaux(enseignant).stream().map(Niveau::getTest).filter(Objects::nonNull).toList();
    }

    /* ---------- Niveaux ---------- */

    public Niveau creerNiveau(Enseignant enseignant, String nom, String description, int ordre,
                              LocalDate dateDebut, LocalDate dateFin, double seuilReussite, int duree) {
        Niveau niveau = new Niveau(prochainIdNiveau, nom, description, ordre, dateDebut, dateFin, seuilReussite, duree);
        prochainIdNiveau++;
        niveaux.add(niveau);
        enseignant.organiserNiveau(niveau);
        return niveau;
    }

    public void modifierNiveau(Niveau niveau, String nom, String description, int ordre,
                               LocalDate dateDebut, LocalDate dateFin, double seuilReussite, int duree) {
        new Niveau(niveau.getIdNiveau(), nom, description, ordre, dateDebut, dateFin, seuilReussite, duree);
        niveau.setNom(nom);
        niveau.setDescription(description);
        niveau.setOrdre(ordre);
        niveau.setPeriode(dateDebut, dateFin);
        niveau.setSeuilReussite(seuilReussite);
        niveau.setDuree(duree);
    }

    /** Supprime le niveau et, par composition, ses cours, ses exercices et son test. */
    public void supprimerNiveau(Niveau niveau) {
        if (niveau.getEnseignant() != null) {
            niveau.getEnseignant().retirerNiveau(niveau);
        }
        niveaux.remove(niveau);
    }

    /* ---------- Cours ---------- */

    public Cours creerCours(Niveau niveau, String titre, String description, String contenu, int ordre) {
        Cours cours = new Cours(prochainIdCours, titre, description, contenu, ordre);
        prochainIdCours++;
        niveau.ajouterCours(cours);
        return cours;
    }

    public void modifierCours(Cours cours, Niveau niveau, String titre, String description, String contenu, int ordre) {
        new Cours(cours.getIdCours(), titre, description, contenu, ordre);
        cours.setTitre(titre);
        cours.setDescription(description);
        cours.setContenu(contenu);
        cours.setOrdre(ordre);
        if (!niveau.equals(cours.getNiveau())) {
            cours.getNiveau().retirerCours(cours);
            niveau.ajouterCours(cours);
        }
        niveau.trierCoursParOrdre();
    }

    public void supprimerCours(Cours cours) {
        cours.getNiveau().retirerCours(cours);
    }

    /** Prochain numéro d'ordre libre dans le niveau. */
    public int prochainOrdreCours(Niveau niveau) {
        return niveau.getCours().stream().mapToInt(Cours::getOrdre).max().orElse(0) + 1;
    }

    /* ---------- Exercices ---------- */

    public Exercice creerExercice(Cours cours, String titre, String enonce, Difficulte difficulte,
                                  TypeExercice type, int dureeMinutes, double bareme,
                                  List<QuestionExercice> questions, boolean publier) {
        Objects.requireNonNull(cours, "Choisissez un cours pour cet exercice.");
        Exercice exercise = new Exercice(prochainIdExercice, titre, enonce,
                Objects.requireNonNull(difficulte, "Choisissez une difficulté.").getLibelle(),
                type, dureeMinutes, bareme);
        exercise.remplacerQuestions(copierQuestions(
                Objects.requireNonNull(questions, "La liste des questions est obligatoire.")));
        cours.ajouterExercice(exercise);
        try {
            if (publier) {
                exercise.publier();
            } else {
                validateExercise(exercise);
            }
            prochainIdExercice++;
            return exercise;
        } catch (RuntimeException exception) {
            cours.retirerExercice(exercise);
            throw exception;
        }
    }

    public void modifierExercice(Exercice exercise, String titre, String enonce, Difficulte difficulte,
                                 TypeExercice type, int dureeMinutes, double bareme,
                                 List<QuestionExercice> questions, boolean publier) {
        Cours course = Objects.requireNonNull(exercise.getCours(), "L'exercice doit appartenir à un cours.");
        Exercice candidate = new Exercice(exercise.getIdExercice(), titre, enonce,
                Objects.requireNonNull(difficulte, "Choisissez une difficulté.").getLibelle(),
                type, dureeMinutes, bareme);
        Objects.requireNonNull(questions, "La liste des questions est obligatoire.");
        for (QuestionExercice question : questions) {
            if (question.getExercice() != null && question.getExercice() != exercise) {
                throw new IllegalArgumentException("Une question appartient déjà à un autre exercice.");
            }
        }
        candidate.remplacerQuestions(copierQuestions(questions));
        validateExercise(candidate, course);

        exercise.setTitre(titre);
        exercise.setEnonce(enonce);
        exercise.setDifficulte(difficulte.getLibelle());
        exercise.setType(type);
        exercise.setDureeMinutes(dureeMinutes);
        exercise.setBareme(bareme);
        exercise.remplacerQuestions(questions);
        exercise.repasserEnBrouillon();
        if (publier) {
            exercise.publier();
        }
    }

    public void supprimerExercice(Exercice exercice) {
        if (exercice.getCours() != null) {
            exercice.getCours().retirerExercice(exercice);
        } else if (exercice.getNiveau() != null) {
            exercice.getNiveau().retirerExercice(exercice);
        }
    }

    public void changerStatutExercice(Exercice exercise, boolean publish) {
        if (publish) {
            exercise.publier();
        } else {
            exercise.repasserEnBrouillon();
        }
    }

    private void validateExercise(Exercice exercise) {
        validateExercise(exercise, exercise.getCours());
    }

    private void validateExercise(Exercice exercise, Cours course) {
        List<String> problems = exercise.verifierPublication(course);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(problems.get(0));
        }
    }

    private List<QuestionExercice> copierQuestions(List<QuestionExercice> questions) {
        return questions.stream().map(question -> new QuestionExercice(
                question.getId(),
                question.getEnonce(),
                question.getCorrection(),
                question.getPropositions().stream()
                        .map(answer -> new PropositionReponse(answer.id(), answer.texte(), answer.bonneReponse()))
                        .toList()))
                .toList();
    }

    /* ---------- Tests et questions ---------- */

    /** Un niveau possède exactement un test : cette méthode définit (ou remplace) celui du niveau. */
    public Test definirTest(Niveau niveau, String titre, String description, int duree,
                            double noteMaximale, double seuilReussite, int tentatives) {
        Test test = new Test(prochainIdTest, titre, description, duree, noteMaximale, seuilReussite, tentatives);
        prochainIdTest++;
        niveau.definirTest(test);
        return test;
    }

    public void modifierTest(Test test, String titre, String description, int duree,
                             double noteMaximale, double seuilReussite, int tentatives) {
        new Test(test.getIdTest(), titre, description, duree, noteMaximale, seuilReussite, tentatives);
        test.setTitre(titre);
        test.setDescription(description);
        test.setDuree(duree);
        test.setNoteMaximale(noteMaximale);
        test.setSeuilReussite(seuilReussite);
        test.setNombreTentativesAutorisees(tentatives);
    }

    public Question ajouterQuestion(Test test, String enonce, String type, double bareme) {
        Question question = new Question(prochainIdQuestion, enonce, type, bareme);
        prochainIdQuestion++;
        test.ajouterQuestion(question);
        return question;
    }

    public void modifierQuestion(Question question, String enonce, String type, double bareme) {
        new Question(question.getIdQuestion(), enonce, type, bareme);
        question.setEnonce(enonce);
        question.setTypeQuestion(type);
        question.setBareme(bareme);
    }

    public void supprimerQuestion(Question question) {
        question.getTest().retirerQuestion(question);
    }

    public void changerStatutCours(Cours course, StatutCours target) {
    }

    public void enregistrerCours(Cours course) {
        
    }
}
