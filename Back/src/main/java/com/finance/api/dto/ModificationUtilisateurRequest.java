package com.finance.api.dto;

import com.finance.api.model.Role;

/**
 * Modification d'un utilisateur par un admin (null = inchangé)
 */
public record ModificationUtilisateurRequest(String username, String password, Role role) {
}