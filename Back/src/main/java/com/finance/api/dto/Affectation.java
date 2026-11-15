package com.finance.api.dto;

/**
 * Range une transaction dans une catégorie (categorieId null = la remettre dans les non rangées)
 * et modifie sa note si elle est fournie (null = inchangée, vide = effacée)
 */
public record Affectation(Long transactionId, Long categorieId, String note) {
}