package com.finance.api.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Données du dashboard pour un mois, de l'utilisateur connecté.
 * Les montants de dépenses sont positifs. Les virements entre ses propres comptes sont exclus.
 */
public record ResumeDashboard(
        int annee,
        int mois,
        double recettes,
        double depenses,
        double recettesMoisPrecedent,
        double depensesMoisPrecedent,
        int nbVirementsInternes,
        double soldeTotal,
        long nbARanger,
        List<CompteResume> comptes,
        List<MoisResume> evolution,
        List<CategorieResume> depensesParCategorie,
        double depensesNonRangees,
        List<OperationResume> dernieresOperations
) {

    public record CompteResume(Long id, String nom, String banque, double solde) {
    }

    public record MoisResume(int annee, int mois, double recettes, double depenses) {
    }

    public record CategorieResume(Long id, String nom, double montant, Double budget) {
    }

    public record OperationResume(Long id, LocalDate date, String libelle, double montant,
                                  String compte, String categorie) {
    }
}
