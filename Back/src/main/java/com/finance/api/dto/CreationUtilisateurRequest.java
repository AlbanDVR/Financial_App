package com.finance.api.dto;

import com.finance.api.model.Role;

/**
 * Demande de création d'un utilisateur par un admin (role null = USER)
 */
public record CreationUtilisateurRequest(String username, String password, Role role) {
}