package com.finance.api.service;

import com.finance.api.dto.NouvelleTransaction;
import com.finance.api.model.Categorie;
import com.finance.api.model.Compte;
import com.finance.api.model.Transaction;
import com.finance.api.repository.CategorieRepository;
import com.finance.api.repository.CompteRepository;
import com.finance.api.repository.TransactionRepository;
import com.finance.api.security.UtilisateurCourant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

/**
 * Logique métier autour des transactions
 */
@Service
@RequiredArgsConstructor
public class TransactionService {

    /** Banque et nom du compte des transactions en espèces (hors banque) */
    public static final String ESPECES = "Espèces";

    private final TransactionRepository transactionRepository;
    private final CompteRepository compteRepository;
    private final CategorieRepository categorieRepository;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Permet d'avoir toutes les transactions
     * @return List<Transaction>
     */
    public List<Transaction> getAllTransactions() {
        return transactionRepository.findByCompteUtilisateurId(utilisateurCourant.id());
    }

    /**
     * Permet d'avoir toutes les transactions par rapport à une date
     * @param date LocalDate
     * @return List<Transaction>
     */
    public List<Transaction> getAllTransactionsByDate(LocalDate date) {
        return transactionRepository.findByCompteUtilisateurIdAndDateBetween(utilisateurCourant.id(), date, date);
    }

    /**
     * Permet d'avoir toutes les transactions d'une année
     * @param year int
     * @return List<Transaction>
     */
    public List<Transaction> getAllTransactionsByYear(int year) {
        return transactionRepository.findByCompteUtilisateurIdAndDateBetween(utilisateurCourant.id(), LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    /**
     * Permet d'avoir toutes les transactions d'une année et d'un mois
     * @param year int
     * @param month int
     * @return List<Transaction>
     */
    public List<Transaction> getAllTransactionsByYearAndMonth(int year, int month) {
        YearMonth yearMonth = YearMonth.of(year, month);
        return transactionRepository.findByCompteUtilisateurIdAndDateBetween(utilisateurCourant.id(), yearMonth.atDay(1), yearMonth.atEndOfMonth());
    }

    /**
     * Permet d'avoir toutes les années disponibles dans les transactions
     * @return List<Integer>
     */
    public List<Integer> getAvailableYears() {
        return transactionRepository.findAllDates(utilisateurCourant.id()).stream()
                .map(LocalDate::getYear)
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    /**
     * Permet d'avoir tous les mois d'une année disponible dans les transactions
     * @param year int
     * @return List<Integer>
     */
    public List<Integer> getAvailableMonths(int year) {
        return transactionRepository.findAllDates(utilisateurCourant.id()).stream()
                .filter(date -> date.getYear() == year)
                .map(LocalDate::getMonthValue)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Permet d'avoir tous les jours d'un mois et d'une année disponible des transactions
     * @param year int
     * @param month int
     * @return List<Integer>
     */
    public List<Integer> getAvailableDays(int year, int month) {
        return transactionRepository.findAllDates(utilisateurCourant.id()).stream()
                .filter(date -> date.getYear() == year && date.getMonthValue() == month)
                .map(LocalDate::getDayOfMonth)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Permet d'avoir les transactions d'une catégorie, sur un mois, une année ou toute la période
     * @param categorieId Long
     * @param year Integer (null = toute la période)
     * @param month Integer (null = toute l'année)
     * @return List<Transaction>
     */
    public List<Transaction> getTransactionsByCategorie(Long categorieId, Integer year, Integer month) {
        if (year == null) {
            return transactionRepository.findByCompteUtilisateurIdAndCategorieIdOrderByDateDesc(utilisateurCourant.id(), categorieId);
        }
        if (month == null) {
            return transactionRepository.findByCompteUtilisateurIdAndCategorieIdAndDateBetweenOrderByDateDesc(
                    utilisateurCourant.id(), categorieId, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        }
        YearMonth yearMonth = YearMonth.of(year, month);
        return transactionRepository.findByCompteUtilisateurIdAndCategorieIdAndDateBetweenOrderByDateDesc(
                utilisateurCourant.id(), categorieId, yearMonth.atDay(1), yearMonth.atEndOfMonth());
    }

    /**
     * Permet d'ajouter une transaction à la main (ex : paiement en espèces).
     * Sans compte, elle va sur le compte « Espèces » de l'utilisateur, dont le solde suit ses transactions.
     * @param nouvelle NouvelleTransaction
     * @return Transaction
     */
    @Transactional
    public Transaction creer(NouvelleTransaction nouvelle) {
        if (nouvelle.date() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date est obligatoire");
        }
        if (nouvelle.libelle() == null || nouvelle.libelle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le libellé est obligatoire");
        }
        if (nouvelle.montant() == null || nouvelle.montant() == 0 || nouvelle.montant().isNaN() || nouvelle.montant().isInfinite()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant doit être différent de 0");
        }
        Long utilisateurId = utilisateurCourant.id();
        double montant = Math.round(nouvelle.montant() * 100) / 100.0;

        Compte compte = nouvelle.compteId() == null
                ? compteEspeces(utilisateurId)
                : compteRepository.findByIdAndUtilisateurId(nouvelle.compteId(), utilisateurId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable"));

        Categorie categorie = null;
        if (nouvelle.categorieId() != null) {
            categorie = categorieRepository.findByIdAndUtilisateurId(nouvelle.categorieId(), utilisateurId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Catégorie introuvable"));
            if (RangementService.typeDe(montant) != categorie.getType()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Une dépense ne peut pas être rangée dans une catégorie de recettes, et inversement");
            }
        }

        if (estEspeces(compte)) {
            compte.setSolde(Math.round((compte.getSolde() + montant) * 100) / 100.0);
            compteRepository.save(compte);
        }

        Transaction transaction = new Transaction();
        transaction.setCompte(compte);
        transaction.setCategorie(categorie);
        transaction.setDate(nouvelle.date());
        transaction.setLibelle(nouvelle.libelle().trim());
        transaction.setMontant(montant);
        transaction.setNote(nouvelle.note() == null || nouvelle.note().isBlank() ? null : nouvelle.note().trim());
        transaction.setBlack(Boolean.TRUE.equals(nouvelle.black()));
        transaction.setManuelle(true);
        return transactionRepository.save(transaction);
    }

    /**
     * Permet de cocher / décocher « black » sur une transaction
     * @param id Long
     * @param black boolean
     * @return Transaction
     */
    @Transactional
    public Transaction modifierBlack(Long id, boolean black) {
        Transaction transaction = trouver(id);
        transaction.setBlack(black);
        return transactionRepository.save(transaction);
    }

    /**
     * Permet de supprimer une transaction ajoutée à la main (celles des imports reviendraient au prochain import)
     * @param id Long
     */
    @Transactional
    public void supprimer(Long id) {
        Transaction transaction = trouver(id);
        if (!transaction.getManuelle()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Seules les transactions ajoutées à la main peuvent être supprimées");
        }
        Compte compte = transaction.getCompte();
        if (estEspeces(compte)) {
            compte.setSolde(Math.round((compte.getSolde() - transaction.getMontant()) * 100) / 100.0);
            compteRepository.save(compte);
        }
        transactionRepository.delete(transaction);
    }

    private Transaction trouver(Long id) {
        return transactionRepository.findByIdAndCompteUtilisateurId(id, utilisateurCourant.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction introuvable"));
    }

    private Compte compteEspeces(Long utilisateurId) {
        return compteRepository.findByNomAndBanqueAndUtilisateurId(ESPECES, ESPECES, utilisateurId).orElseGet(() -> {
            Compte compte = new Compte();
            compte.setBanque(ESPECES);
            compte.setNom(ESPECES);
            compte.setSolde(0.0);
            compte.setUtilisateur(utilisateurCourant.entite());
            return compteRepository.save(compte);
        });
    }

    private static boolean estEspeces(Compte compte) {
        return ESPECES.equals(compte.getBanque()) && ESPECES.equals(compte.getNom());
    }
}
