package com.finance.api.repository;

import com.finance.api.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Interface permettant l'accès aux données des {@link Transaction}'
 *
 * @see Transaction
 */
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Cherche s'il existe une transaction avec ces paramètres
     * @param compteId Long
     * @param date LocalDate
     * @param libelle String
     * @param montant Double
     * @return boolean
     */
    boolean existsByCompteIdAndDateAndLibelleAndMontant(Long compteId, LocalDate date, String libelle, Double montant);

    /**
     * Cherche toutes les transactions d'un utilisateur
     * @param utilisateurId Long
     * @return List<Transaction>
     */
    List<Transaction> findByCompteUtilisateurId(Long utilisateurId);

    /**
     * Cherche une transaction si elle appartient à l'utilisateur
     * @param id Long
     * @param utilisateurId Long
     * @return Optional<Transaction>
     */
    Optional<Transaction> findByIdAndCompteUtilisateurId(Long id, Long utilisateurId);

    /**
     * Cherche une/des transaction(s) d'un utilisateur en filtrant par date de début et de fin
     * @param utilisateurId Long
     * @param start LocalDate
     * @param end LocalDate
     * @return List<Transaction>
     */
    List<Transaction> findByCompteUtilisateurIdAndDateBetween(Long utilisateurId, LocalDate start, LocalDate end);

    /**
     * Cherche toutes les dates des transactions d'un utilisateur
     * @param utilisateurId Long
     * @return List<LocalDate>
     */
    @Query("SELECT t.date FROM Transaction t WHERE t.compte.utilisateur.id = :utilisateurId")
    List<LocalDate> findAllDates(@Param("utilisateurId") Long utilisateurId);

    /**
     * Cherche toutes les transactions sans catégorie d'un utilisateur
     * @param utilisateurId Long
     * @return List<Transaction>
     */
    List<Transaction> findByCompteUtilisateurIdAndCategorieIsNull(Long utilisateurId);

    /**
     * Cherche toutes les transactions d'un utilisateur rangées dans une catégorie
     * @param utilisateurId Long
     * @return List<Transaction>
     */
    List<Transaction> findByCompteUtilisateurIdAndCategorieIsNotNull(Long utilisateurId);

    /**
     * Retire la catégorie de toutes les transactions qui y sont rangées
     * @param categorieId Long
     */
    @Modifying
    @Query("UPDATE Transaction t SET t.categorie = null WHERE t.categorie.id = :categorieId")
    void retirerCategorie(@Param("categorieId") Long categorieId);

    /**
     * Cherche les transactions d'une catégorie d'un utilisateur, les plus récentes d'abord
     * @param utilisateurId Long
     * @param categorieId Long
     * @return List<Transaction>
     */
    List<Transaction> findByCompteUtilisateurIdAndCategorieIdOrderByDateDesc(Long utilisateurId, Long categorieId);

    /**
     * Cherche les transactions d'une catégorie d'un utilisateur sur une période, les plus récentes d'abord
     * @param utilisateurId Long
     * @param categorieId Long
     * @param start LocalDate
     * @param end LocalDate
     * @return List<Transaction>
     */
    List<Transaction> findByCompteUtilisateurIdAndCategorieIdAndDateBetweenOrderByDateDesc(
            Long utilisateurId, Long categorieId, LocalDate start, LocalDate end);

    /**
     * Somme des montants par catégorie d'un utilisateur sur une période
     * @param utilisateurId Long
     * @param start LocalDate
     * @param end LocalDate
     * @return List<Object[]> lignes [categorieId (Long), somme (Double)]
     */
    @Query("SELECT t.categorie.id, SUM(t.montant) FROM Transaction t "
            + "WHERE t.compte.utilisateur.id = :utilisateurId AND t.categorie IS NOT NULL "
            + "AND t.date BETWEEN :start AND :end GROUP BY t.categorie.id")
    List<Object[]> sommeParCategorie(@Param("utilisateurId") Long utilisateurId,
                                     @Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * Compte les transactions sans catégorie d'un utilisateur
     * @param utilisateurId Long
     * @return long
     */
    long countByCompteUtilisateurIdAndCategorieIsNull(Long utilisateurId);

    /**
     * Cherche les 6 dernières transactions d'un utilisateur jusqu'à une date
     * @param utilisateurId Long
     * @param fin LocalDate
     * @return List<Transaction>
     */
    List<Transaction> findTop6ByCompteUtilisateurIdAndDateLessThanEqualOrderByDateDescIdDesc(Long utilisateurId, LocalDate fin);

    /**
     * Supprime toutes les transactions des comptes d'un utilisateur
     * @param utilisateurId Long
     */
    @Modifying
    @Query("DELETE FROM Transaction t WHERE t.compte.id IN "
            + "(SELECT c.id FROM Compte c WHERE c.utilisateur.id = :utilisateurId)")
    void supprimerDeUtilisateur(@Param("utilisateurId") Long utilisateurId);
}