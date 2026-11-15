package com.finance.api.dto;

import com.finance.api.model.TypeCategorie;

import java.util.List;

/**
 * Transactions non rangées d'un même sens (dépense/recette) partageant le même libellé normalisé
 */
public record GroupeNonRange(String motif, TypeCategorie type, List<TransactionARanger> transactions) {
}