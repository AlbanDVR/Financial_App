package com.finance.api.service;

import com.finance.api.model.Categorie;
import com.finance.api.model.TypeCategorie;
import com.finance.api.repository.CategorieRepository;
import com.finance.api.repository.TransactionRepository;
import com.finance.api.security.UtilisateurCourant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Logique métier autour des catégories
 */
@Service
@RequiredArgsConstructor
public class CategorieService {

    /**
     * Ordre d'affichage : position choisie, puis date de création pour les anciennes catégories
     */
    private static final Comparator<Categorie> ORDRE = Comparator
            .comparing(Categorie::getOrdre, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Categorie::getId);

    private final CategorieRepository categorieRepository;
    private final TransactionRepository transactionRepository;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Permet d'avoir toutes les catégories de l'utilisateur connecté, dans l'ordre choisi
     * @return List<Categorie>
     */
    public List<Categorie> getAllCategories() {
        return categorieRepository.findByUtilisateurId(utilisateurCourant.id()).stream().sorted(ORDRE).toList();
    }

    /**
     * Permet de créer une catégorie (dépense par défaut, une recette n'a pas de budget),
     * placée à la fin de la liste
     * @param categorie Categorie
     * @return Categorie
     */
    public Categorie createCategorie(Categorie categorie) {
        if (categorie.getNom() == null || categorie.getNom().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom est obligatoire");
        }
        categorie.setNom(categorie.getNom().trim());
        categorie.setType(categorie.getType());
        if (categorie.getType() == TypeCategorie.RECETTE) {
            categorie.setBudgetMensuel(null);
        }
        categorie.setOrdre(numeroterEtCompter());
        categorie.setUtilisateur(utilisateurCourant.entite());
        return categorieRepository.save(categorie);
    }

    /**
     * Permet de renommer une catégorie
     * @param id Long
     * @param nom String
     * @return Categorie
     */
    public Categorie renommer(Long id, String nom) {
        if (nom == null || nom.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom est obligatoire");
        }
        Categorie categorie = trouver(id);
        categorie.setNom(nom.trim());
        return categorieRepository.save(categorie);
    }

    /**
     * Permet de modifier le budget mensuel d'une catégorie de dépenses
     * @param id Long
     * @param budgetMensuel Double (null pour retirer le budget)
     * @return Categorie
     */
    public Categorie updateBudget(Long id, Double budgetMensuel) {
        Categorie categorie = trouver(id);
        if (categorie.getType() == TypeCategorie.RECETTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Une catégorie de recettes n'a pas de budget");
        }
        categorie.setBudgetMensuel(budgetMensuel);
        return categorieRepository.save(categorie);
    }

    /**
     * Permet de changer l'ordre d'affichage des catégories
     * (les catégories absentes de la liste sont placées après, dans leur ordre actuel)
     * @param ids List<Long> les identifiants dans le nouvel ordre
     */
    @Transactional
    public void reordonner(List<Long> ids) {
        Map<Long, Categorie> parId = getAllCategories().stream()
                .collect(Collectors.toMap(Categorie::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));

        List<Categorie> nouvelOrdre = new ArrayList<>();
        for (Long id : ids) {
            Categorie categorie = parId.remove(id);
            if (categorie != null) {
                nouvelOrdre.add(categorie);
            }
        }
        nouvelOrdre.addAll(parId.values());

        for (int i = 0; i < nouvelOrdre.size(); i++) {
            nouvelOrdre.get(i).setOrdre(i);
        }
        categorieRepository.saveAll(nouvelOrdre);
    }

    /**
     * Permet d'avoir la somme des transactions de chaque catégorie sur un mois
     * (négative pour les dépenses, positive pour les recettes)
     * @param year int
     * @param month int
     * @return Map<Long, Double> categorieId → somme
     */
    public Map<Long, Double> getTotauxDuMois(int year, int month) {
        YearMonth yearMonth = YearMonth.of(year, month);
        Map<Long, Double> totaux = new HashMap<>();
        for (Object[] ligne : transactionRepository.sommeParCategorie(utilisateurCourant.id(), yearMonth.atDay(1), yearMonth.atEndOfMonth())) {
            totaux.put((Long) ligne[0], ((Number) ligne[1]).doubleValue());
        }
        return totaux;
    }

    /**
     * Permet de supprimer une catégorie, ses transactions redeviennent non rangées
     * @param id Long
     */
    @Transactional
    public void deleteCategorie(Long id) {
        trouver(id);
        transactionRepository.retirerCategorie(id);
        categorieRepository.deleteById(id);
    }

    private Categorie trouver(Long id) {
        return categorieRepository.findByIdAndUtilisateurId(id, utilisateurCourant.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Catégorie introuvable"));
    }

    /**
     * Donne une position à chaque catégorie existante (les anciennes n'en ont pas)
     * @return int la position suivante, pour une nouvelle catégorie
     */
    private int numeroterEtCompter() {
        List<Categorie> categories = getAllCategories();
        for (int i = 0; i < categories.size(); i++) {
            categories.get(i).setOrdre(i);
        }
        categorieRepository.saveAll(categories);
        return categories.size();
    }
}