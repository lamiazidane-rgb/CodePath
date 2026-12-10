package com.pylo.view.pages.admin;

import java.util.List;

/**
 * Gestion des comptes utilisateurs : tous les comptes de la plateforme et leur rôle.
 */
public class AdminUsersPage extends AdminAccountsPage {

    public AdminUsersPage() {
        super("Utilisateurs",
                "Gérer les comptes et attribuer les rôles (Admin, Enseignant, Apprenant)",
                "Rechercher par nom ou email...",
                true,
                "Créer un compte utilisateur",
                "", // plus de bouton "Modifier rôle"
                "/css/pages/users.css",
                new String[]{"NOM", "EMAIL", "RÔLE", "STATUT", "ACTIONS"},
                "Apprenant",
                new String[]{"Admin", "Enseignant", "Apprenant"},
                accounts(),
                true);   // bouton « Supprimer » dans Actions
    }

    private static List<Account> accounts() {
        return List.of(
                new Account("Alex Moreau", "admin@pylo.dev", "Admin",
                        "admin-role-admin", "admin-avatar-admin", true),
                new Account("Yasmine Haddad", "yasmine.haddad@pylo.dev", "Admin",
                        "admin-role-admin", "admin-avatar-admin", true),
                new Account("Karim Benali", "karim.benali@pylo.dev", "Enseignant",
                        "admin-role-teacher", "admin-avatar-teacher", true),
                new Account("Salma Khelifi", "salma.khelifi@pylo.dev", "Enseignant",
                        "admin-role-teacher", "admin-avatar-teacher", true),
                new Account("Nadia Cherif", "nadia.cherif@pylo.dev", "Enseignant",
                        "admin-role-teacher", "admin-avatar-teacher", false),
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