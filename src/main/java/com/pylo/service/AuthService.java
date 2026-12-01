package com.pylo.service;

import com.pylo.domain.user.Administrateur;
import com.pylo.domain.user.Apprenant;
import com.pylo.domain.user.Enseignant;
import com.pylo.domain.user.Utilisateur;
import com.pylo.data.DemoUserService;
import com.pylo.navigation.Role;

/**
 * Authentification de la plateforme.
 *
 * <p>Le fournisseur d'utilisateurs reste {@link UserService} : aucune base ni aucun
 * mécanisme existant n'est remplacé. Le service se contente de vérifier les
 * identifiants, de créer le compte inscrit puis de renseigner la session courante.
 * Les redirections restent gérées par {@code MainLayout} et {@code PageRegistry}.</p>
 */
public final class AuthService {

    private static final AuthService INSTANCE = new AuthService(new DemoUserService());

    private final UserService users;
    private final SessionService session;

    private AuthService(UserService users) {
        this.users = users;
        this.session = SessionService.getInstance();
    }

    public static AuthService getInstance() {
        return INSTANCE;
    }

    /**
     * @return {@code null} si la connexion réussit, sinon un message lisible par l'utilisateur.
     */
    public String login(String email, String password) {
        String mail = email == null ? "" : email.trim();
        for (Role role : Role.values()) {
            Utilisateur candidate = users.findByRole(role);
            if (candidate != null && candidate.getEmail().equalsIgnoreCase(mail)) {
                if (!candidate.verifierMotDePasse(password)) {
                    return "Mot de passe incorrect. Réessaie.";
                }
                session.signIn(candidate);
                return null;
            }
        }
        return "Aucun compte ne correspond à cette adresse e-mail.";
    }

    /**
     * @param roleCode {@code APPRENANT} ou {@code ENSEIGNANT} (tel que renvoyé par le formulaire).
     * @return {@code null} si l'inscription réussit, sinon un message lisible par l'utilisateur.
     */
    public String register(String name, String email, String password, String roleCode) {
        String mail = email == null ? "" : email.trim();
        for (Role role : Role.values()) {
            Utilisateur existing = users.findByRole(role);
            if (existing != null && existing.getEmail().equalsIgnoreCase(mail)) {
                return "Cette adresse e-mail est déjà utilisée. Connecte-toi plutôt.";
            }
        }

        Role role = parseRole(roleCode);
        session.signIn(createUser(nextId(), name, mail, password, role));
        return null;
    }

    private Role parseRole(String roleCode) {
        if (roleCode != null) {
            for (Role role : Role.values()) {
                if (role.name().equalsIgnoreCase(roleCode)) {
                    return role;
                }
            }
        }
        return Role.LEARNER;
    }

    private int nextId() {
        int max = 0;
        for (Role role : Role.values()) {
            Utilisateur user = users.findByRole(role);
            if (user != null) {
                max = Math.max(max, user.getIdUtilisateur());
            }
        }
        return max + 1;
    }

    private Utilisateur createUser(int id, String name, String email, String password, Role role) {
        String[] parts = name.trim().split("\\s+", 2);
        String prenom = parts[0];
        String nom = parts.length > 1 ? parts[1] : parts[0];
        return switch (role) {
            case ADMIN -> new Administrateur(id, nom, prenom, email, password);
            case TEACHER -> new Enseignant(id, nom, prenom, email, password);
            case LEARNER -> new Apprenant(id, nom, prenom, email, password);
        };
    }
}
