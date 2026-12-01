package com.pylo.service;

import com.pylo.domain.user.Utilisateur;
import com.pylo.navigation.Role;

/** Contrat d'accès aux utilisateurs du domaine. */
public interface UserService {
    Utilisateur findByRole(Role role);
}