package com.pylo.data;

import java.util.EnumMap;
import java.util.Map;

import com.pylo.domain.user.Administrateur;
import com.pylo.domain.user.Apprenant;
import com.pylo.domain.user.Enseignant;
import com.pylo.domain.user.Utilisateur;
import com.pylo.navigation.Role;
import com.pylo.service.UserService;

/** Fournit les trois comptes locaux de démonstration. */
public final class DemoUserService implements UserService {

    private final Map<Role, Utilisateur> accounts = createAccounts();

    @Override
    public Utilisateur findByRole(Role role) {
        return accounts.get(role);
    }

    private static Map<Role, Utilisateur> createAccounts() {
        Map<Role, Utilisateur> users = new EnumMap<>(Role.class);
        users.put(Role.LEARNER, new Apprenant(
                1, "Dupont", "Lina", "learner@pylo.dev", "PyloLearner123"));
        users.put(Role.TEACHER, new Enseignant(
                2, "Martin", "Sophie", "sophie@gmail.com", "123456"));
        users.put(Role.ADMIN, new Administrateur(
                3, "Durand", "Alex", "admin@pylo.dev", "PyloAdmin123"));
        return users;
    }
}
