package com.pylo.service;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class LearnerStationService {

    private static final LearnerStationService INSTANCE = new LearnerStationService();

    private final List<LearnerStation> stations;
    private final ObjectProperty<LearnerStation> selectedStation = new SimpleObjectProperty<>();
    private final ObjectProperty<LearnerStation.Course> selectedCourse = new SimpleObjectProperty<>();
    private int selectedExerciseIndex = -1;

    private LearnerStationService() {
        stations = new ArrayList<>(buildStations());
    }

    public static LearnerStationService getInstance() {
        return INSTANCE;
    }

    public List<LearnerStation> getStations() {
        return List.copyOf(stations);
    }

    public LearnerStation getCurrentStation() {
        return stations.stream()
                .filter(station -> station.status() == LearnerStation.Status.CURRENT)
                .findFirst()
                .orElse(stations.get(0));
    }

    public LearnerStation getSelectedStation() {
        return selectedStation.get() != null ? selectedStation.get() : getCurrentStation();
    }

    public void openStation(LearnerStation station) {
        selectedStation.set(station);
        selectedExerciseIndex = -1;
        if (selectedCourse.get() != null && !station.courses().contains(selectedCourse.get())) {
            selectedCourse.set(null);
        }
    }

    public LearnerStation.Course getSelectedCourse() {
        LearnerStation station = getSelectedStation();
        if (selectedCourse.get() != null) {
            return selectedCourse.get();
        }
        return station.courses().isEmpty() ? null : station.courses().get(0);
    }

    public void openCourse(LearnerStation.Course course) {
        selectedCourse.set(course);
        selectedExerciseIndex = -1;
    }

    public void openExercise(LearnerStation station, LearnerStation.Course course, int exerciseIndex) {
        openStation(station);
        openCourse(course);
        selectedExerciseIndex = exerciseIndex;
    }

    public int consumeSelectedExerciseIndex() {
        int index = selectedExerciseIndex;
        selectedExerciseIndex = -1;
        return index;
    }

    public LearnerStation getNextStation(LearnerStation station) {
        int index = indexOf(station);
        if (index >= 0 && index + 1 < stations.size()) {
            return stations.get(index + 1);
        }
        return null;
    }

    public void markStationValidated(LearnerStation station) {
        int index = indexOf(station);
        if (index < 0) {
            return;
        }
        replaceStation(index, withState(stations.get(index), LearnerStation.Status.VALIDATED, LearnerStation.GateStatus.PASSED));

        int nextIndex = index + 1;
        if (nextIndex < stations.size()) {
            LearnerStation next = stations.get(nextIndex);
            if (next.status() == LearnerStation.Status.LOCKED) {
                replaceStation(nextIndex, withState(next, LearnerStation.Status.CURRENT, LearnerStation.GateStatus.CLOSED));
            }
        }
    }

    public void markStationWaiting(LearnerStation station) {
        int index = indexOf(station);
        if (index >= 0) {
            replaceStation(index, withState(stations.get(index), LearnerStation.Status.CURRENT, LearnerStation.GateStatus.WAITING));
        }
    }

    public void markStationFailed(LearnerStation station) {
        int index = indexOf(station);
        if (index >= 0) {
            replaceStation(index, withState(stations.get(index), LearnerStation.Status.CURRENT, LearnerStation.GateStatus.OPEN));
        }
    }

    private int indexOf(LearnerStation station) {
        for (int i = 0; i < stations.size(); i++) {
            if (stations.get(i).number().equals(station.number())) {
                return i;
            }
        }
        return -1;
    }

    private void replaceStation(int index, LearnerStation updated) {
        stations.set(index, updated);
        if (selectedStation.get() != null && selectedStation.get().number().equals(updated.number())) {
            selectedStation.set(updated);
        }
    }

    private LearnerStation withState(LearnerStation station, LearnerStation.Status status, LearnerStation.GateStatus gate) {
        return new LearnerStation(
                station.number(), station.name(), station.icon(), status,
                station.coursesDone(), station.coursesTotal(), station.difficulty(),
                station.description(), station.skills(), station.startDate(), station.endDate(),
                station.courses(), station.exercises(), gate
        );
    }

    public int validationThreshold(LearnerStation station) {
        return "03".equals(station.number()) ? 14 : 14;
    }

    public int validationMaxScore(LearnerStation station) {
        return "03".equals(station.number()) ? 20 : 20;
    }

    public String testStatusLabel(LearnerStation station) {
        if (station.status() == LearnerStation.Status.VALIDATED || station.gate() == LearnerStation.GateStatus.PASSED) {
            return "Validée";
        }
        return switch (station.gate()) {
            case OPEN -> "A passer";
            case WAITING -> "En attente de correction";
            case CLOSED -> "Verrouillé";
            case PASSED -> "Validé";
        };
    }

    public String remainingSummary(LearnerStation station) {
        if (station.status() == LearnerStation.Status.VALIDATED || station.gate() == LearnerStation.GateStatus.PASSED) {
            return "Niveau validé. Tu peux revoir le contenu A tout moment.";
        }
        if (station.status() == LearnerStation.Status.LOCKED) {
            return "Valide d'abord le niveau précédent pour débloquer cette station.";
        }

        int coursesLeft = Math.max(0, station.coursesTotal() - station.coursesDone());
        int exercisesLeft = Math.max(0, station.exercisesTotalCount() - station.exercisesDoneCount());
        boolean testDone = station.gate() == LearnerStation.GateStatus.PASSED;
        boolean testWaiting = station.gate() == LearnerStation.GateStatus.WAITING;

        List<String> parts = new ArrayList<>();
        if (coursesLeft > 0) {
            parts.add(coursesLeft + " cours A lire");
        }
        if (exercisesLeft > 0) {
            parts.add(exercisesLeft + " exercice" + (exercisesLeft > 1 ? "s" : "") + " A réussir");
        }
        if (testWaiting) {
            parts.add("la correction du test en attente");
        } else if (!testDone) {
            parts.add("le test (seuil " + validationThreshold(station) + "/" + validationMaxScore(station) + ")");
        }

        if (parts.isEmpty()) {
            return "Tu peux passer le test pour valider ce niveau.";
        }
        if (parts.size() == 1) {
            return "Il te reste " + parts.get(0) + " pour débloquer le niveau suivant.";
        }
        if (parts.size() == 2) {
            return "Il te reste " + parts.get(0) + " et " + parts.get(1) + " pour débloquer le niveau suivant.";
        }
        return "Il te reste " + parts.get(0) + ", " + parts.get(1) + " et " + parts.get(2) + " pour débloquer le niveau suivant.";
    }

    private static List<LearnerStation> buildStations() {
        LocalDate today = LocalDate.now();

        List<LearnerStation.Course> variables = List.of(
                new LearnerStation.Course("Variables et types", "Comprendre comment stocker une information.",
                        "Une variable est une boite nommee dans laquelle ton programme range une valeur. "
                                + "Tu vas apprendre a declarer des nombres, du texte et des booleens, puis a les afficher.",
                        4, 4, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("Operateurs et expressions", "Calculer et comparer des valeurs.",
                        "Les operateurs permettent d'additionner, de comparer ou de combiner des valeurs. "
                                + "Tu construiras tes premieres expressions utiles.",
                        3, 3, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("Lire et afficher des donnees", "Faire dialoguer le programme avec l'utilisateur.",
                        "Afficher un resultat, demander une saisie et verifier ce que l'utilisateur a tape : "
                                + "le premier pas vers un programme interactif.",
                        4, 4, LearnerStation.CourseStatus.DONE)
        );

        List<LearnerStation.Course> conditions = List.of(
                new LearnerStation.Course("Les conditions if / else", "Prendre une decision dans le code.",
                        "Une condition permet d'executer un bloc seulement si une situation est vraie. "
                                + "Tu apprendras a ecrire des choix simples et lisibles.",
                        4, 4, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("Conditions multiples", "Combiner plusieurs cas.",
                        "else if et les operateurs logiques permettent de traiter plusieurs possibilites "
                                + "sans empiler des conditions inutiles.",
                        3, 3, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("Pieges et bonnes pratiques", "Eviter les erreurs classiques.",
                        "Ordre des tests, comparaisons et cas oublies : tu vas securiser tes decisions "
                                + "avec des reflexes simples.",
                        4, 4, LearnerStation.CourseStatus.DONE)
        );

        List<LearnerStation.Course> loops = List.of(
                new LearnerStation.Course("Les bases des boucles", "Repeter une action sans se fatiguer.",
                        "Une boucle repete une instruction tant qu'une condition est vraie. "
                                + "Tu vas decouvrir le rythme et la logique d'une repetition controlee.",
                        4, 4, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("La boucle for", "Parcourir une serie de valeurs.",
                        "La boucle for est ideale quand tu connais le nombre de repetitions. "
                                + "Tu vas afficher des suites, des tables et des motifs.",
                        2, 3, LearnerStation.CourseStatus.IN_PROGRESS),
                new LearnerStation.Course("Boucles imbriquees & while", "Aller plus loin dans les repetitions.",
                        "Combiner plusieurs boucles ou repeter jusqu'a une condition : "
                                + "tu vas construire des motifs et des parcours plus riches.",
                        0, 5, LearnerStation.CourseStatus.TODO)
        );

        List<LearnerStation.Course> functions = List.of(
                new LearnerStation.Course("Creer sa premiere fonction", "Donner un nom a un bloc de code.",
                        "Une fonction regroupe des instructions reutilisables. Tu apprendras a la declarer, "
                                + "a l'appeler et a organiser ton programme.",
                        0, 4, LearnerStation.CourseStatus.TODO),
                new LearnerStation.Course("Parametres et valeurs de retour", "Faire circuler des informations.",
                        "Les parametres entrent dans la fonction et la valeur de retour en sort. "
                                + "Tu vas construire des fonctions vraiment utiles.",
                        0, 4, LearnerStation.CourseStatus.TODO),
                new LearnerStation.Course("Portee et reutilisation", "Ecrire du code propre.",
                        "Comprendre ou vivent les variables et comment reutiliser une fonction "
                                + "sans creer de conflits.",
                        0, 3, LearnerStation.CourseStatus.TODO)
        );

        List<LearnerStation.Course> project = List.of(
                new LearnerStation.Course("Cadrer le projet", "Transformer une idee en plan clair.",
                        "Decouper le projet en petites etapes, choisir les fonctionnalites essentielles "
                                + "et preparer un plan realisable.",
                        0, 3, LearnerStation.CourseStatus.TODO),
                new LearnerStation.Course("Construire et tester", "Passer du plan au programme.",
                        "Tu assembleras les briques du projet et testeras chaque partie au fur et a mesure.",
                        0, 5, LearnerStation.CourseStatus.TODO),
                new LearnerStation.Course("Livrer et presenter", "Finaliser et partager.",
                        "Derniers reglages, verifications et presentation : ton projet est pret a etre montre.",
                        0, 2, LearnerStation.CourseStatus.TODO)
        );
        return List.of(
                new LearnerStation("01", "Variables & Types", "fth-code", LearnerStation.Status.VALIDATED,
                        3, 3, "Débutant",
                        "Les fondations : stocker, calculer et afficher les premières informations.",
                        List.of("Déclarer une variable", "Types primitifs", "Opérateurs"),
                        today.minusDays(42), today.minusDays(28),
                        variables, List.of(), LearnerStation.GateStatus.PASSED),

                new LearnerStation("02", "Conditions", "fth-shuffle", LearnerStation.Status.VALIDATED,
                        3, 3, "Débutant +",
                        "Faire des choix dans le programme et réagir aux différentes situations.",
                        List.of("if / else", "Opérateurs logiques", "Cas multiples"),
                        today.minusDays(27), today.minusDays(13),
                        conditions, List.of(), LearnerStation.GateStatus.PASSED),

                new LearnerStation("03", "Boucles", "fth-repeat", LearnerStation.Status.CURRENT,
                        2, 3, "Intermédiaire",
                        "Répéter des actions et donner du rythme A tes programmes.",
                        List.of("Boucles for", "Boucles while", "Répétitions imbriquées"),
                        today.minusDays(6), today.plusDays(15),
                        loops,
                        List.of(
                                new LearnerStation.Exercise("Défi : table de multiplication", "Intermédiaire", 20),
                                new LearnerStation.Exercise("Défi : motif en escalier", "Avancé", 30)
                        ),
                        LearnerStation.GateStatus.OPEN),

                new LearnerStation("04", "Fonctions", "fth-layers", LearnerStation.Status.LOCKED,
                        0, 3, "Intermédiaire +",
                        "Regrouper, nommer et réutiliser des blocs de code pour structurer tes programmes.",
                        List.of("Créer une fonction", "Paramètres & retours", "Portée des variables"),
                        today.plusDays(16), today.plusDays(30),
                        functions, List.of(), LearnerStation.GateStatus.CLOSED),

                new LearnerStation("05", "Projet final", "fth-award", LearnerStation.Status.LOCKED,
                        0, 3, "Avancé",
                        "Mobiliser tout le parcours pour construire et présenter un projet complet.",
                        List.of("Structurer un projet", "Déboguer", "Livrer une solution"),
                        today.plusDays(31), today.plusDays(45),
                        project, List.of(), LearnerStation.GateStatus.CLOSED)
        );
    }
}

