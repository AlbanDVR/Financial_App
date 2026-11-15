package com.finance.api.repository;

import com.finance.api.model.BilanMois;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Interface permettant l'accès aux données des {@link BilanMois}'
 *
 * @see BilanMois
 */
public interface BilanMoisRepository extends JpaRepository<BilanMois, Long> {

    /**
     * Cherche le bilan d'un mois d'un utilisateur
     * @param utilisateurId Long
     * @param annee Integer
     * @param mois Integer
     * @return Optional<BilanMois>
     */
    Optional<BilanMois> findByUtilisateurIdAndAnneeAndMois(Long utilisateurId, Integer annee, Integer mois);

    /**
     * Cherche tous les bilans d'un utilisateur, les plus récents d'abord
     * @param utilisateurId Long
     * @return List<BilanMois>
     */
    List<BilanMois> findByUtilisateurIdOrderByAnneeDescMoisDesc(Long utilisateurId);

    /**
     * Supprime tous les bilans d'un utilisateur
     * @param utilisateurId Long
     */
    @Modifying
    @Query("DELETE FROM BilanMois b WHERE b.utilisateur.id = :utilisateurId")
    void supprimerDeUtilisateur(@Param("utilisateurId") Long utilisateurId);
}
