package com.finance.api.repository;

import com.finance.api.model.Role;
import com.finance.api.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Interface permettant l'accès aux données des {@link Utilisateur}'
 *
 * @see Utilisateur
 */
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /**
     * Cherche un utilisateur par son identifiant de connexion
     * @param username String
     * @return Optional<Utilisateur>
     */
    Optional<Utilisateur> findByUsername(String username);

    /**
     * Cherche s'il existe déjà un utilisateur avec cet identifiant
     * @param username String
     * @return boolean
     */
    boolean existsByUsername(String username);

    /**
     * Compte les utilisateurs d'un rôle
     * @param role Role
     * @return long
     */
    long countByRole(Role role);
}