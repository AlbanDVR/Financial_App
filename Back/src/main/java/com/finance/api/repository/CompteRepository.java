package com.finance.api.repository;

import com.finance.api.model.Compte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Interface permettant l'accès aux données des {@link Compte}'
 *
 * @see Compte
 */
public interface CompteRepository extends JpaRepository<Compte, Long> {

    /**
     * Cherche tous les comptes d'un utilisateur
     * @param utilisateurId Long
     * @return List<Compte>
     */
    List<Compte> findByUtilisateurId(Long utilisateurId);

    /**
     * Cherche un compte si il appartient à l'utilisateur
     * @param id Long
     * @param utilisateurId Long
     * @return Optional<Compte>
     */
    Optional<Compte> findByIdAndUtilisateurId(Long id, Long utilisateurId);

    /**
     * Cherche un compte de l'utilisateur avec le même nom dans la même banque
     * @param nom String
     * @param banque String
     * @param utilisateurId Long
     * @return Optional<Compte>
     */
    Optional<Compte> findByNomAndBanqueAndUtilisateurId(String nom, String banque, Long utilisateurId);

    /**
     * Supprime tous les comptes d'un utilisateur
     * @param utilisateurId Long
     */
    @Modifying
    @Query("DELETE FROM Compte c WHERE c.utilisateur.id = :utilisateurId")
    void supprimerDeUtilisateur(@Param("utilisateurId") Long utilisateurId);

    /**
     * Rattache les comptes sans propriétaire à un utilisateur
     * @param utilisateurId Long
     * @return int nombre de comptes rattachés
     */
    @Modifying
    @Query(value = "UPDATE comptes SET utilisateur_id = :utilisateurId WHERE utilisateur_id IS NULL", nativeQuery = true)
    int rattacherOrphelins(@Param("utilisateurId") Long utilisateurId);
}