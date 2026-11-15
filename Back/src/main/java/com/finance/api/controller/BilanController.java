package com.finance.api.controller;

import com.finance.api.dto.BilanDto;
import com.finance.api.dto.EnregistrementBilan;
import com.finance.api.service.BilanService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST des bilans mensuels
 * {@code /api/bilan}
 */
@RestController
@RequestMapping("/api/bilan")
@RequiredArgsConstructor
public class BilanController {

    private final BilanService bilanService;

    /**
     * Bilan d'un mois (texte null s'il n'y en a pas encore)
     * {@code GET /api/bilan}
     * @param year int
     * @param month int
     * @return BilanDto
     */
    @GetMapping
    public BilanDto get(@RequestParam int year, @RequestParam int month) {
        return bilanService.get(year, month);
    }

    /**
     * Tous les bilans écrits, les plus récents d'abord
     * {@code GET /api/bilan/getAll}
     * @return List<BilanDto>
     */
    @GetMapping("/getAll")
    public List<BilanDto> getAll() {
        return bilanService.getAll();
    }

    /**
     * Écrit ou modifie le bilan d'un mois (texte vide = suppression)
     * {@code PUT /api/bilan}
     * @param enregistrement EnregistrementBilan
     * @return BilanDto
     */
    @PutMapping
    public BilanDto enregistrer(@RequestBody EnregistrementBilan enregistrement) {
        return bilanService.enregistrer(enregistrement);
    }
}
