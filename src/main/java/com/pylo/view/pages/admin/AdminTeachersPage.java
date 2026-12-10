package com.pylo.view.pages.admin;

import java.util.List;

/**
 * Gestion des enseignants : suivi des comptes, modification et suppression.
 */
public class AdminTeachersPage extends AdminAccountsPage {

    public AdminTeachersPage() {
        super("Enseignants",
                "Suivi des comptes enseignants : consulter, modifier ou supprimer un compte",
                "Rechercher un enseignant...",
                false,
                "Créer un compte enseignant",
                "Modifier",
                "/css/pages/teachers.css",
                new String[]{"NOM", "EMAIL", "STATUT", "ACTIONS"},   // 4 colonnes : plus de « Niveaux / cours »
                "Enseignant",
                new String[]{"Enseignant"},
                accounts());
    }

    private static List<Account> accounts() {
        return List.of(
                new Account("Karim Benali", "karim.benali@pylo.dev", "Enseignant",
                        "admin-chip-neutral", "admin-avatar-teacher", true),
                new Account("Salma Khelifi", "salma.khelifi@pylo.dev", "Enseignant",
                        "admin-chip-neutral", "admin-avatar-teacher", true),
                new Account("Nadia Cherif", "nadia.cherif@pylo.dev", "Enseignant",
                        "admin-chip-neutral", "admin-avatar-teacher", false));
    }
}