package com.finance.api.dto;

import java.time.LocalDate;

/**
 * Transaction à ranger, avec la catégorie suggérée (null si aucune idée), la confiance (0 à 1)
 * et le rappel de la note d'une transaction similaire déjà rangée (null si aucune)
 */
public record TransactionARanger(Long id, LocalDate date, String libelle, Double montant,
                                 Long suggestionId, double confiance, String rappel) {
}