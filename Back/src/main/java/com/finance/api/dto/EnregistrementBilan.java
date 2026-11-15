package com.finance.api.dto;

/**
 * Enregistrement du bilan d'un mois (texte vide = suppression du bilan)
 */
public record EnregistrementBilan(int annee, int mois, String texte) {
}
