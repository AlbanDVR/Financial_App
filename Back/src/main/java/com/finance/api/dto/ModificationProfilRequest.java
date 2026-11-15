package com.finance.api.dto;

/**
 * Modification de son propre profil (null ou vide = inchangé),
 * le mot de passe actuel est toujours demandé
 */
public record ModificationProfilRequest(String username, String motDePasseActuel, String nouveauMotDePasse) {
}
