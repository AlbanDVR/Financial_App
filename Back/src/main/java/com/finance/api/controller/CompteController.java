package com.finance.api.controller;

import com.finance.api.model.Compte;
import com.finance.api.service.CompteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST des comptes
 * {@code /api/compte}
 */
@RestController
@RequestMapping("/api/compte")
@RequiredArgsConstructor
public class CompteController {

    private final CompteService compteService;

    /**
     * Liste tous les comptes
     * {@code GET /api/compte/getAll}
     * @return List<Compte>
     */
    @GetMapping("/getAll")
    public List<Compte> allComptes() {
        return compteService.getAllComptes();
    }
}