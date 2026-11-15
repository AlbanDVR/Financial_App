package com.finance.api.dto;

import java.time.LocalDateTime;

/**
 * Bilan d'un mois, avec les recettes et dépenses du mois (virements entre ses comptes exclus)
 * texte null = pas encore de bilan pour ce mois
 */
public record BilanDto(int annee, int mois, String texte, LocalDateTime dateModification,
                       double recettes, double depenses) {
}
