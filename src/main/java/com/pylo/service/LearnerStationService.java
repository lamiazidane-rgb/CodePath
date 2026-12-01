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

    private static List<LearnerStation> buildStations() {
        LocalDate today = LocalDate.now();

        List<LearnerStation.Course> variables = List.of(
                new LearnerStation.Course("Variables et types", "Comprendre comment stocker une information.",
                        "Une variable est une boîte nommée dans laquelle ton programme range une valeur. "
                                + "Tu vas apprendre à déclarer des nombres, du texte et des booléens, puis à les afficher.",
                        4, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("Opérateurs et expressions", "Calculer et comparer des valeurs.",
                        "Les opérateurs permettent d'additionner, de comparer ou de combiner des valeurs. "
                                + "Tu construiras tes premières expressions utiles.",
                        3, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("Lire et afficher des données", "Faire dialoguer le programme avec l'utilisateur.",
                        "Afficher un résultat, demander une saisie et vérifier ce que l'utilisateur a tapé : "
                                + "le premier pas vers un programme interactif.",
                        4, LearnerStation.CourseStatus.DONE)
        );

        List<LearnerStation.Course> conditions = List.of(
                new LearnerStation.Course("Les conditions if / else", "Prendre une décision dans le code.",
                        "Une condition permet d'exécuter un bloc seulement si une situation est vraie. "
                                + "Tu apprendras à écrire des choix simples et lisibles.",
                        4, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("Conditions multiples", "Combiner plusieurs cas.",
                        "else if et les opérateurs logiques permettent de traiter plusieurs possibilités "
                                + "sans empiler des conditions inutiles.",
                        3, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("Pièges et bonnes pratiques", "Éviter les erreurs classiques.",
                        "Ordre des tests, comparaisons et cas oubliés : tu vas sécuriser tes décisions "
                                + "avec des réflexes simples.",
                        4, LearnerStation.CourseStatus.DONE)
        );

        List<LearnerStation.Course> loops = List.of(
                new LearnerStation.Course("Les bases des boucles", "Répéter une action sans se fatiguer.",
                        "Une boucle répète une instruction tant qu'une condition est vraie. "
                                + "Tu vas découvrir le rythme et la logique d'une répétition contrôlée.",
                        4, LearnerStation.CourseStatus.DONE),
                new LearnerStation.Course("La boucle for", "Parcourir une série de valeurs.",
                        "La boucle for est idéale quand tu connais le nombre de répétitions. "
                                + "Tu vas afficher des suites, des tables et des motifs.",
                        3, LearnerStation.CourseStatus.IN_PROGRESS),
                new LearnerStation.Course("Boucles imbriquées & while", "Aller plus loin dans les répétitions.",
                        "Combiner plusieurs boucles ou répéter jusqu'à une condition : "
                                + "tu vas construire des motifs et des parcours plus riches.",
                        5, LearnerStation.CourseStatus.TODO)
        );

        List<LearnerStation.Course> functions = List.of(
                new LearnerStation.Course("Créer sa première fonction", "Donner un nom à un bloc de code.",
                        "Une fonction regroupe des instructions réutilisables. Tu apprendras à la déclarer, "
                                + "à l'appeler et à organiser ton programme.",
                        4, LearnerStation.CourseStatus.TODO),
                new LearnerStation.Course("Paramètres et valeurs de retour", "Faire circuler des informations.",
                        "Les paramètres entrent dans la fonction et la valeur de retour en sort. "
                                + "Tu vas construire des fonctions vraiment utiles.",
                        4, LearnerStation.CourseStatus.TODO),
                new LearnerStation.Course("Portée et réutilisation", "Écrire du code propre.",
                        "Comprendre où vivent les variables et comment réutiliser une fonction "
                                + "sans créer de conflits.",
                        3, LearnerStation.CourseStatus.TODO)
        );

        List<LearnerStation.Course> project = List.of(
                new LearnerStation.Course("Cadrer le projet", "Transformer une idée en plan clair.",
                        "Découper le projet en petites étapes, choisir les fonctionnalités essentielles "
                                + "et préparer un plan réalisable.",
                        3, LearnerStation.CourseStatus.TODO),
                new LearnerStation.Course("Construire et tester", "Passer du plan au programme.",
                        "Tu assembleras les briques du projet et testeras chaque partie au fur et à mesure.",
                        5, LearnerStation.CourseStatus.TODO),
                new LearnerStation.Course("Livrer et présenter", "Finaliser et partager.",
                        "Derniers réglages, vérifications et présentation : ton projet est prêt à être montré.",
                        2, LearnerStation.CourseStatus.TODO)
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
                        "Répéter des actions et donner du rythme à tes programmes.",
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
