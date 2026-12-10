package com.pylo.view.pages.admin;

import java.util.List;

/**
 * Gestion des apprenants : consulter, modifier ou supprimer les comptes.
 */
public class AdminLearnersPage extends AdminAccountsPage {

    public AdminLearnersPage() {
        super("Apprenants",
                "Liste des comptes apprenants : consulter, modifier ou supprimer un compte",
                "Rechercher un apprenant...",
                false,
                "Créer un compte apprenant",
                "Modifier",
                "/css/pages/learners.css",
                new String[]{"NOM", "EMAIL", "STATUT", "ACTIONS"},   // 4 colonnes : plus de « Station / niveau »
                "Apprenant",
                new String[]{"Apprenant"},
                accounts());
    }

    private static List<Account> accounts() {
        return List.of(
                new Account("Amine Bouzid", "amine.bouzid@pylo.dev", "Apprenant",
                        "admin-role-learner", "admin-avatar-learner", true),
                new Account("Nour Mansouri", "nour.mansouri@pylo.dev", "Apprenant",
                        "admin-role-learner", "admin-avatar-learner", true),
                new Account("Youssef El Amrani", "youssef.elamrani@pylo.dev", "Apprenant",
                        "admin-role-learner", "admin-avatar-learner", true),
                new Account("Salsabil Trabelsi", "salsabil.trabelsi@pylo.dev", "Apprenant",
                        "admin-role-learner", "admin-avatar-learner", false),
                new Account("Mehdi Cherif", "mehdi.cherif@pylo.dev", "Apprenant",
                        "admin-role-learner", "admin-avatar-learner", true),
                new Account("Inès Zaidi", "ines.zaidi@pylo.dev", "Apprenant",
                        "admin-role-learner", "admin-avatar-learner", true),
                new Account("Rayan Belkacem", "rayan.belkacem@pylo.dev", "Apprenant",
                        "admin-role-learner", "admin-avatar-learner", true));
    }
}