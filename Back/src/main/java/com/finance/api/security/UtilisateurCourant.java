package com.finance.api.security;

import com.finance.api.model.Utilisateur;
import com.finance.api.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Donne accès à l'utilisateur connecté, pour filtrer les données par propriétaire
 */
@Component
@RequiredArgsConstructor
public class UtilisateurCourant {

    private final UtilisateurRepository utilisateurRepository;

    /**
     * Identifiant de l'utilisateur connecté
     * @return Long
     */
    public Long id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UtilisateurConnecte utilisateur)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Non connecté");
        }
        return utilisateur.getId();
    }

    /**
     * Référence JPA vers l'utilisateur connecté, pour le rattacher à une donnée créée
     * @return Utilisateur
     */
    public Utilisateur entite() {
        return utilisateurRepository.getReferenceById(id());
    }
}