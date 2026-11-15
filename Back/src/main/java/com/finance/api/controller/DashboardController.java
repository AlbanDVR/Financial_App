package com.finance.api.controller;

import com.finance.api.dto.ResumeDashboard;
import com.finance.api.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST du dashboard
 * {@code /api/dashboard}
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * Permet d'avoir toutes les recettes connu en BDD
     * {@code GET /api/dashboard/recette/getAll}
     * @return float
     */
    @GetMapping("/recette/getAll")
    public float allRecette() {
        return dashboardService.getAllRecette();
    }

    /**
     * Permet d'avoir toutes les recettes connu en BDD par année
     * {@code GET /api/dashboard/recette/year}
     * @return float
     */
    @GetMapping("/recette/year")
    public float getAllRecetteByYear(@RequestParam int year) {
        return dashboardService.getRecetteByYears(year);
    }

    /**
     * Permet d'avoir toutes les recettes connu en BDD par mois
     * {@code GET /api/dashboard/recette/month}
     * @return float
     */
    @GetMapping("/recette/month")
    public float allRecette(@RequestParam int year, @RequestParam int month) {
        return dashboardService.getRecetteByMonths(year, month);
    }

    /**
     * Toutes les données du dashboard pour un mois
     * {@code GET /api/dashboard/resume}
     * @param year int
     * @param month int
     * @return ResumeDashboard
     */
    @GetMapping("/resume")
    public ResumeDashboard getResume(@RequestParam int year, @RequestParam int month) {
        return dashboardService.getResume(year, month);
    }
}
