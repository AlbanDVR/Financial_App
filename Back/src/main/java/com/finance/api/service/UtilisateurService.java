package com.finance.api.service;

import com.finance.api.dto.CreationUtilisateurRequest;
import com.finance.api.dto.ModificationProfilRequest;
import com.finance.api.dto.ModificationUtilisateurRequest;
import com.finance.api.dto.UtilisateurDto;
import com.finance.api.model.Role;
import com.finance.api.model.Utilisateur;
import com.finance.api.repository.BilanMoisRepository;
import com.finance.api.repository.CategorieRepository;
import com.finance.api.repository.CompteRepository;
import com.finance.api.repository.TransactionRepository;
import com.finance.api.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Logique métier autour des utilisateurs (gestion par l'admin)
 */
@Service
@RequiredArgsConstructor
public class UtilisateurService {

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._-]{3,50}");
    private static final int LONGUEUR_MIN_MOT_DE_PASSE = 8;

    private final UtilisateurRepository utilisateurRepository;
    private final CompteRepository compteRepository;
    private final CategorieRepository categorieRepository;
    private final TransactionRepository transactionRepository;
    private final BilanMoisRepository bilanMoisRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Permet d'avoir tous les utilisateurs
     * @return List<UtilisateurDto>
     */
    public List<UtilisateurDto> getAll() {
        return utilisateurRepository.findAll().stream()
                .sorted(Comparator.comparing(Utilisateur::getId))
                .map(UtilisateurDto::from)
                .toList();
    }

    /**
     * Permet de créer un utilisateur, avec son mot de passe haché
     * @param request CreationUtilisateurRequest
     * @return UtilisateurDto
     */
    public UtilisateurDto creer(CreationUtilisateurRequest request) {
        String username = verifierUsername(request.username());
        verifierMotDePasse(request.password());

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(username);
        utilisateur.setMotDePasse(passwordEncoder.encode(request.password()));
        utilisateur.setRole(request.role() == null ? Role.USER : request.role());
        return UtilisateurDto.from(utilisateurRepository.save(utilisateur));
    }

    /**
     * Permet de renommer un utilisateur, changer son mot de passe et/ou son rôle
     * @param id Long
     * @param request ModificationUtilisateurRequest
     * @return UtilisateurDto
     */
    @Transactional
    public UtilisateurDto modifier(Long id, ModificationUtilisateurRequest request) {
        Utilisateur utilisateur = trouver(id);
        if (request.username() != null && !request.username().trim().equals(utilisateur.getUsername())) {
            utilisateur.setUsername(verifierUsername(request.username()));
        }
        if (request.password() != null) {
            verifierMotDePasse(request.password());
            utilisateur.setMotDePasse(passwordEncoder.encode(request.password()));
        }
        if (request.role() != null && request.role() != utilisateur.getRole()) {
            if (utilisateur.getRole() == Role.ADMIN) {
                verifierPasDernierAdmin();
            }
            utilisateur.setRole(request.role());
        }
        return UtilisateurDto.from(utilisateurRepository.save(utilisateur));
    }

    /**
     * Permet à un utilisateur de modifier son propre nom et/ou mot de passe,
     * après vérification de son mot de passe actuel
     * @param id Long l'utilisateur connecté
     * @param request ModificationProfilRequest
     * @return UtilisateurDto
     */
    @Transactional
    public UtilisateurDto modifierProfil(Long id, ModificationProfilRequest request) {
        Utilisateur utilisateur = trouver(id);
        if (request.motDePasseActuel() == null
                || !passwordEncoder.matches(request.motDePasseActuel(), utilisateur.getMotDePasse())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mot de passe actuel incorrect");
        }
        if (request.username() != null && !request.username().isBlank()
                && !request.username().trim().equals(utilisateur.getUsername())) {
            utilisateur.setUsername(verifierUsername(request.username()));
        }
        if (request.nouveauMotDePasse() != null && !request.nouveauMotDePasse().isEmpty()) {
            verifierMotDePasse(request.nouveauMotDePasse());
            utilisateur.setMotDePasse(passwordEncoder.encode(request.nouveauMotDePasse()));
        }
        return UtilisateurDto.from(utilisateurRepository.save(utilisateur));
    }

    /**
     * Permet de supprimer un utilisateur et toutes ses données (comptes, transactions, catégories)
     * @param id Long
     * @param idConnecte Long l'admin qui fait la demande (ne peut pas se supprimer lui-même)
     */
    @Transactional
    public void supprimer(Long id, Long idConnecte) {
        if (id.equals(idConnecte)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de supprimer son propre compte");
        }
        Utilisateur utilisateur = trouver(id);
        if (utilisateur.getRole() == Role.ADMIN) {
            verifierPasDernierAdmin();
        }
        bilanMoisRepository.supprimerDeUtilisateur(id);
        transactionRepository.supprimerDeUtilisateur(id);
        compteRepository.supprimerDeUtilisateur(id);
        categorieRepository.supprimerDeUtilisateur(id);
        utilisateurRepository.delete(utilisateur);
    }

    private Utilisateur trouver(Long id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    /**
     * Vérifie le format et l'unicité d'un identifiant
     * @param username String
     * @return String l'identifiant nettoyé
     */
    private String verifierUsername(String username) {
        String nettoye = username == null ? "" : username.trim();
        if (!USERNAME.matcher(nettoye).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "L'identifiant doit faire 3 à 50 caractères (lettres, chiffres, . _ -)");
        }
        if (utilisateurRepository.existsByUsername(nettoye)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet identifiant existe déjà");
        }
        return nettoye;
    }

    private void verifierMotDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le mot de passe doit faire au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caractères");
        }
    }

    private void verifierPasDernierAdmin() {
        if (utilisateurRepository.countByRole(Role.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Il doit rester au moins un admin");
        }
    }
}