package com.finance.api.dto;

import com.finance.api.model.Role;
import com.finance.api.model.Utilisateur;

/**
 * Utilisateur renvoyé au front (sans le mot de passe)
 */
public record UtilisateurDto(Long id, String username, Role role) {

    public static UtilisateurDto from(Utilisateur utilisateur) {
        return new UtilisateurDto(utilisateur.getId(), utilisateur.getUsername(), utilisateur.getRole());
    }
}