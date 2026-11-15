package com.finance.api.dto;

import java.time.LocalDate;

/**
 * Transaction ajoutée à la main. Montant signé (négatif = dépense).
 * compteId null = compte « Espèces » de l'utilisateur (créé au besoin), categorieId et note facultatifs.
 */
public record NouvelleTransaction(LocalDate date, String libelle, Double montant, Long compteId,
                                  Long categorieId, Boolean black, String note) {
}
