package com.finance.api.controller;

import com.finance.api.dto.CreationUtilisateurRequest;
import com.finance.api.dto.ModificationUtilisateurRequest;
import com.finance.api.dto.UtilisateurDto;
import com.finance.api.security.UtilisateurCourant;
import com.finance.api.service.UtilisateurService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST de gestion des utilisateurs, réservée aux admins (voir SecurityConfig)
 * {@code /api/admin/utilisateur}
 */
@RestController
@RequestMapping("/api/admin/utilisateur")
@RequiredArgsConstructor
public class AdminController {

    private final UtilisateurService utilisateurService;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Liste tous les utilisateurs
     * {@code GET /api/admin/utilisateur/getAll}
     * @return List<UtilisateurDto>
     */
    @GetMapping("/getAll")
    public List<UtilisateurDto> getAll() {
        return utilisateurService.getAll();
    }

    /**
     * Crée un utilisateur
     * {@code POST /api/admin/utilisateur}
     * @param request CreationUtilisateurRequest
     * @return UtilisateurDto
     */
    @PostMapping
    public UtilisateurDto creer(@RequestBody CreationUtilisateurRequest request) {
        return utilisateurService.creer(request);
    }

    /**
     * Renomme un utilisateur, change son mot de passe et/ou son rôle
     * {@code PUT /api/admin/utilisateur/{id}}
     * @param id Long
     * @param request ModificationUtilisateurRequest
     * @return UtilisateurDto
     */
    @PutMapping("/{id}")
    public UtilisateurDto modifier(@PathVariable Long id, @RequestBody ModificationUtilisateurRequest request) {
        return utilisateurService.modifier(id, request);
    }

    /**
     * Supprime un utilisateur et toutes ses données
     * {@code DELETE /api/admin/utilisateur/{id}}
     * @param id Long
     */
    @DeleteMapping("/{id}")
    public void supprimer(@PathVariable Long id) {
        utilisateurService.supprimer(id, utilisateurCourant.id());
    }
}