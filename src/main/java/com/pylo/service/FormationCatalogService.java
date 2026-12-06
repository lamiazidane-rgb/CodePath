package com.pylo.service;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

public final class FormationCatalogService {

    private static final FormationCatalogService INSTANCE = new FormationCatalogService();

    private final ObservableList<Formation> formations = FXCollections.observableArrayList();
    private final ObjectProperty<Formation> currentFormation = new SimpleObjectProperty<>();
    private final IntegerProperty currentProgress = new SimpleIntegerProperty(45);

    private FormationCatalogService() {
        seed();
    }

    public static FormationCatalogService getInstance() {
        return INSTANCE;
    }

    public ObservableList<Formation> getFormations() {
        return formations;
    }

    public Formation getCurrentFormation() {
        return currentFormation.get();
    }

    public ObjectProperty<Formation> currentFormationProperty() {
        return currentFormation;
    }

    public int getCurrentProgress() {
        return currentProgress.get();
    }

    public IntegerProperty currentProgressProperty() {
        return currentProgress;
    }

    public boolean isCurrent(Formation formation) {
        Formation current = currentFormation.get();
        return current != null && formation != null && current.id().equals(formation.id());
    }

    public boolean canEnroll(Formation formation) {
        return formation != null && !isCurrent(formation) && currentProgress.get() >= 100;
    }

    public boolean enroll(Formation formation) {
        if (!canEnroll(formation)) {
            return false;
        }
        currentFormation.set(formation);
        currentProgress.set(0);
        return true;
    }

    public String enrollmentBlockMessage() {
        return "Inscription impossible pour le moment : tu es déjà inscrit(e) à une formation en cours. "
                + "Valide tous les niveaux de ta formation actuelle pour débloquer une nouvelle inscription.";
    }

    private void seed() {
        Formation python = new Formation(
                "python-fondamental",
                "Python Fondamental",
                "Mme Nadia Benali",
                "Enseignante en algorithmique, 8 ans d'expérience en initiation à la programmation.",
                "Débutant",
                "6 semaines",
                12,
                4.8,
                "Apprends les bases de Python pas à pas : variables, conditions, boucles et fonctions, avec des exercices pratiques et un portillon par niveau.",
                List.of("Aucun prérequis", "Savoir utiliser un ordinateur"),
                List.of("Comprendre la logique de programmation", "Écrire des scripts Python simples", "Résoudre des problèmes avec des fonctions"),
                List.of("Variables", "Conditions", "Boucles", "Fonctions"),
                List.of(
                        new Formation.FormationLevel("Niveau 1 · Premiers pas", "Seuil : 12/20"),
                        new Formation.FormationLevel("Niveau 2 · Conditions", "Seuil : 14/20"),
                        new Formation.FormationLevel("Niveau 3 · Boucles", "Seuil : 14/20"),
                        new Formation.FormationLevel("Terminus · Projet final", "Validation du projet"))
        );

        Formation web = new Formation(
                "web-creative",
                "Web Créatif : HTML, CSS & JavaScript",
                "M. Yassine Trabelsi",
                "Développeur front-end et formateur, spécialiste des interfaces pédagogiques.",
                "Débutant",
                "8 semaines",
                15,
                4.6,
                "Crée tes premières pages web interactives. Tu construis un mini-site complet tout en apprenant les fondations du web.",
                List.of("Aucun prérequis en code", "Curiosité et motivation"),
                List.of("Structurer une page HTML", "Styliser avec CSS", "Ajouter des interactions en JavaScript"),
                List.of("HTML", "CSS", "JavaScript", "Responsive"),
                List.of(
                        new Formation.FormationLevel("Niveau 1 · Structure HTML", "Seuil : 12/20"),
                        new Formation.FormationLevel("Niveau 2 · Style CSS", "Seuil : 14/20"),
                        new Formation.FormationLevel("Niveau 3 · JavaScript", "Seuil : 14/20"),
                        new Formation.FormationLevel("Terminus · Mini-site", "Validation du mini-site"))
        );

        Formation algo = new Formation(
                "algorithmique-aventure",
                "Algorithmique Aventure",
                "Mme Ines Kacem",
                "Ingénieure logiciel et coach en résolution de problèmes.",
                "Intermédiaire",
                "5 semaines",
                10,
                4.7,
                "Une formation orientée logique : décompose des problèmes, écris des algorithmes clairs et améliore ton raisonnement avant le code avancé.",
                List.of("Bases de programmation", "Connaître les variables et conditions"),
                List.of("Analyser un problème", "Écrire un algorithme fiable", "Optimiser une solution"),
                List.of("Logique", "Pseudocode", "Complexité", "Débogage"),
                List.of(
                        new Formation.FormationLevel("Niveau 1 · Logique", "Seuil : 14/20"),
                        new Formation.FormationLevel("Niveau 2 · Algorithmes", "Seuil : 15/20"),
                        new Formation.FormationLevel("Terminus · Défi", "Validation du défi"))
        );

        Formation java = new Formation(
                "java-objets",
                "Java & Programmation Objet",
                "M. Sami Gharbi",
                "Enseignant universitaire en génie logiciel, passionné par Java.",
                "Intermédiaire",
                "7 semaines",
                14,
                4.5,
                "Passe au niveau supérieur avec Java : classes, objets, héritage et bonnes pratiques pour construire des applications solides.",
                List.of("Bases de Python ou d'un autre langage", "Comprendre les boucles et fonctions"),
                List.of("Modéliser avec des classes", "Comprendre l'héritage", "Écrire du code Java propre"),
                List.of("Classes", "Objets", "Héritage", "Java"),
                List.of(
                        new Formation.FormationLevel("Niveau 1 · Syntaxe Java", "Seuil : 14/20"),
                        new Formation.FormationLevel("Niveau 2 · Classes & objets", "Seuil : 15/20"),
                        new Formation.FormationLevel("Niveau 3 · Héritage", "Seuil : 15/20"),
                        new Formation.FormationLevel("Terminus · Application", "Validation de l'application"))
        );

        formations.setAll(python, web, algo, java);
        currentFormation.set(python);
    }
}
