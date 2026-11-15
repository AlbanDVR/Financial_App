package com.finance.api.controller;

import com.finance.api.model.Categorie;
import com.finance.api.service.CategorieService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * API REST des catégories
 * {@code /api/categorie}
 */
@RestController
@RequestMapping("/api/categorie")
@RequiredArgsConstructor
public class CategorieController {

    private final CategorieService categorieService;

    /**
     * Liste toutes les catégories, dans l'ordre choisi
     * {@code GET /api/categorie/getAll}
     * @return List<Categorie>
     */
    @GetMapping("/getAll")
    public List<Categorie> allCategories() {
        return categorieService.getAllCategories();
    }

    /**
     * Créer une nouvelle catégorie
     * {@code POST /api/categorie}
     * @param categorie Categorie
     * @return Categorie
     */
    @PostMapping
    public Categorie createCategorie(@RequestBody Categorie categorie) {
        return categorieService.createCategorie(categorie);
    }

    /**
     * Renomme une catégorie
     * {@code PUT /api/categorie/{id}/nom}
     * @param id Long
     * @param categorie Categorie (seul nom est pris en compte)
     * @return Categorie
     */
    @PutMapping("/{id}/nom")
    public Categorie renommer(@PathVariable Long id, @RequestBody Categorie categorie) {
        return categorieService.renommer(id, categorie.getNom());
    }

    /**
     * Modifie le budget mensuel d'une catégorie
     * {@code PUT /api/categorie/{id}/budget}
     * @param id Long
     * @param categorie Categorie (seul budgetMensuel est pris en compte, null pour retirer le budget)
     * @return Categorie
     */
    @PutMapping("/{id}/budget")
    public Categorie updateBudget(@PathVariable Long id, @RequestBody Categorie categorie) {
        return categorieService.updateBudget(id, categorie.getBudgetMensuel());
    }

    /**
     * Change l'ordre d'affichage des catégories
     * {@code PUT /api/categorie/ordre}
     * @param ids List<Long> les identifiants dans le nouvel ordre
     */
    @PutMapping("/ordre")
    public void reordonner(@RequestBody List<Long> ids) {
        categorieService.reordonner(ids);
    }

    /**
     * Somme des transactions de chaque catégorie sur un mois
     * {@code GET /api/categorie/totaux}
     * @param year int
     * @param month int
     * @return Map<Long, Double> categorieId → somme
     */
    @GetMapping("/totaux")
    public Map<Long, Double> getTotauxDuMois(@RequestParam int year, @RequestParam int month) {
        return categorieService.getTotauxDuMois(year, month);
    }

    /**
     * Supprime une catégorie
     * {@code DELETE /api/categorie/{id}}
     * @param id Long
     */
    @DeleteMapping("/{id}")
    public void deleteCategorie(@PathVariable Long id) {
        categorieService.deleteCategorie(id);
    }
}