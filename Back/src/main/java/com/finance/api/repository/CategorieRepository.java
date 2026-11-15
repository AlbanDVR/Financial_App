package com.finance.api.repository;

import com.finance.api.model.Categorie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Interface permettant l'accès aux données des {@link Categorie}'
 *
 * @see Categorie
 */
public interface CategorieRepository extends JpaRepository<Categorie, Long> {

    /**
     * Cherche toutes les catégories d'un utilisateur
     * @param utilisateurId Long
     * @return List<Categorie>
     */
    List<Categorie> findByUtilisateurId(Long utilisateurId);

    /**
     * Cherche une catégorie si elle appartient à l'utilisateur
     * @param id Long
     * @param utilisateurId Long
     * @return Optional<Categorie>
     */
    Optional<Categorie> findByIdAndUtilisateurId(Long id, Long utilisateurId);

    /**
     * Supprime toutes les catégories d'un utilisateur
     * @param utilisateurId Long
     */
    @Modifying
    @Query("DELETE FROM Categorie c WHERE c.utilisateur.id = :utilisateurId")
    void supprimerDeUtilisateur(@Param("utilisateurId") Long utilisateurId);

    /**
     * Rattache les catégories sans propriétaire à un utilisateur
     * @param utilisateurId Long
     * @return int nombre de catégories rattachées
     */
    @Modifying
    @Query(value = "UPDATE categories SET utilisateur_id = :utilisateurId WHERE utilisateur_id IS NULL", nativeQuery = true)
    int rattacherOrphelines(@Param("utilisateurId") Long utilisateurId);
}