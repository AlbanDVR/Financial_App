package com.finance.api.controller;

import com.finance.api.dto.LoginRequest;
import com.finance.api.dto.ModificationProfilRequest;
import com.finance.api.dto.UtilisateurDto;
import com.finance.api.repository.UtilisateurRepository;
import com.finance.api.security.UtilisateurConnecte;
import com.finance.api.security.UtilisateurCourant;
import com.finance.api.service.UtilisateurService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * API REST de l'authentification
 * {@code /api/auth} (la déconnexion {@code POST /api/auth/logout} est gérée par Spring Security)
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurService utilisateurService;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Connecte un utilisateur et ouvre sa session
     * {@code POST /api/auth/login}
     * @param login LoginRequest
     * @return UtilisateurDto
     */
    @PostMapping("/login")
    public UtilisateurDto login(@RequestBody LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(login.username(), login.password()));
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiant ou mot de passe incorrect");
        }

        // Nouvelle session à chaque connexion (protection contre la fixation de session)
        HttpSession ancienneSession = request.getSession(false);
        if (ancienneSession != null) {
            ancienneSession.invalidate();
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        UtilisateurConnecte utilisateur = (UtilisateurConnecte) authentication.getPrincipal();
        return me(utilisateur).getBody();
    }

    /**
     * Modifie le nom et/ou le mot de passe de l'utilisateur connecté
     * {@code PUT /api/auth/profil}
     * @param request ModificationProfilRequest
     * @return UtilisateurDto
     */
    @PutMapping("/profil")
    public UtilisateurDto modifierProfil(@RequestBody ModificationProfilRequest request) {
        return utilisateurService.modifierProfil(utilisateurCourant.id(), request);
    }

    /**
     * Donne l'utilisateur connecté (401 si personne n'est connecté)
     * {@code GET /api/auth/me}
     * @return UtilisateurDto
     */
    @GetMapping("/me")
    public ResponseEntity<UtilisateurDto> me(@AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        if (utilisateur == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return utilisateurRepository.findById(utilisateur.getId())
                .map(UtilisateurDto::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }
}