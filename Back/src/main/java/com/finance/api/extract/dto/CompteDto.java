package com.finance.api.extract.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Représente un compte d'un fichier, avec un nom, une banque, un solde, et une liste de {@link TransactionDto}
 * @see TransactionDto
 */
@Data
@NoArgsConstructor
public class CompteDto {

    private String nom;
    private String banque;
    private Double solde;
    private final List<TransactionDto> transactions = new ArrayList<>();
}