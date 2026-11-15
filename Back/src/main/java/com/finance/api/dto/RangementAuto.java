package com.finance.api.dto;

import com.finance.api.model.Transaction;

/**
 * Transaction rangée automatiquement, à faire vérifier,
 * avec le rappel de la note d'une transaction similaire (null si aucune)
 */
public record RangementAuto(Transaction transaction, double confiance, String rappel) {
}