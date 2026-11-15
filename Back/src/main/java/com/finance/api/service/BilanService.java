package com.finance.api.service;

import com.finance.api.dto.BilanDto;
import com.finance.api.dto.EnregistrementBilan;
import com.finance.api.model.BilanMois;
import com.finance.api.repository.BilanMoisRepository;
import com.finance.api.security.UtilisateurCourant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * Logique métier autour des bilans mensuels (un texte libre par mois)
 */
@Service
@RequiredArgsConstructor
public class BilanService {

    private static final int LONGUEUR_MAX = 4000;

    private final BilanMoisRepository bilanMoisRepository;
    private final DashboardService dashboardService;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Permet d'avoir le bilan d'un mois (texte null s'il n'y en a pas encore)
     * @param annee int
     * @param mois int
     * @return BilanDto
     */
    @Transactional(readOnly = true)
    public BilanDto get(int annee, int mois) {
        YearMonth yearMonth = verifierMois(annee, mois);
        return bilanMoisRepository.findByUtilisateurIdAndAnneeAndMois(utilisateurCourant.id(), annee, mois)
                .map(this::versDto)
                .orElseGet(() -> {
                    double[] totaux = dashboardService.recettesDepenses(yearMonth);
                    return new BilanDto(annee, mois, null, null, totaux[0], totaux[1]);
                });
    }

    /**
     * Permet d'avoir tous les bilans écrits, les plus récents d'abord
     * @return List<BilanDto>
     */
    @Transactional(readOnly = true)
    public List<BilanDto> getAll() {
        return bilanMoisRepository.findByUtilisateurIdOrderByAnneeDescMoisDesc(utilisateurCourant.id()).stream()
                .map(this::versDto)
                .toList();
    }

    /**
     * Permet d'écrire ou de modifier le bilan d'un mois (texte vide = suppression)
     * @param enregistrement EnregistrementBilan
     * @return BilanDto
     */
    @Transactional
    public BilanDto enregistrer(EnregistrementBilan enregistrement) {
        verifierMois(enregistrement.annee(), enregistrement.mois());
        String texte = enregistrement.texte() == null ? "" : enregistrement.texte().trim();
        if (texte.length() > LONGUEUR_MAX) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le bilan ne peut pas dépasser " + LONGUEUR_MAX + " caractères");
        }
        Long utilisateurId = utilisateurCourant.id();
        var existant = bilanMoisRepository.findByUtilisateurIdAndAnneeAndMois(
                utilisateurId, enregistrement.annee(), enregistrement.mois());

        if (texte.isEmpty()) {
            existant.ifPresent(bilanMoisRepository::delete);
            return get(enregistrement.annee(), enregistrement.mois());
        }

        BilanMois bilan = existant.orElseGet(() -> {
            BilanMois nouveau = new BilanMois();
            nouveau.setUtilisateur(utilisateurCourant.entite());
            nouveau.setAnnee(enregistrement.annee());
            nouveau.setMois(enregistrement.mois());
            return nouveau;
        });
        bilan.setTexte(texte);
        bilan.setDateModification(LocalDateTime.now());
        return versDto(bilanMoisRepository.save(bilan));
    }

    private BilanDto versDto(BilanMois bilan) {
        double[] totaux = dashboardService.recettesDepenses(YearMonth.of(bilan.getAnnee(), bilan.getMois()));
        return new BilanDto(bilan.getAnnee(), bilan.getMois(), bilan.getTexte(), bilan.getDateModification(),
                totaux[0], totaux[1]);
    }

    private static YearMonth verifierMois(int annee, int mois) {
        if (mois < 1 || mois > 12 || annee < 1900 || annee > 2999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mois invalide");
        }
        return YearMonth.of(annee, mois);
    }
}
