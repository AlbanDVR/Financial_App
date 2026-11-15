package com.finance.api.extract.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Représente une transaction d'un fichier, avec une date, un libellé et un montant
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDto {

    private LocalDate date;
    private String libelle;
    private Double montant;
}