package com.finance.api.service;

import com.finance.api.model.Compte;
import com.finance.api.repository.CompteRepository;
import com.finance.api.security.UtilisateurCourant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Logique métier autour des comptes
 */
@Service
@RequiredArgsConstructor
public class CompteService {

    private final CompteRepository compteRepository;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Permet d'avoir tous les comptes de l'utilisateur connecté
     * @return List<Compte>
     */
    public List<Compte> getAllComptes() {
        return compteRepository.findByUtilisateurId(utilisateurCourant.id());
    }
}