package com.finance.api.security;

import com.finance.api.model.Role;
import com.finance.api.model.Utilisateur;
import com.finance.api.repository.CategorieRepository;
import com.finance.api.repository.CompteRepository;
import com.finance.api.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Au démarrage :
 * - crée le premier admin s'il n'y en a aucun (ADMIN_USERNAME / ADMIN_PASSWORD)
 * - rattache les comptes et catégories créés avant l'authentification à un utilisateur (PROPRIETAIRE_DONNEES)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InitialisationUtilisateurs implements ApplicationRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final CompteRepository compteRepository;
    private final CategorieRepository categorieRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${finance.securite.admin.username:admin}")
    private String adminUsername;

    @Value("${finance.securite.admin.password:}")
    private String adminPassword;

    @Value("${finance.securite.proprietaire-donnees-existantes:}")
    private String proprietaireDonnees;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        creerPremierAdmin();
        rattacherDonneesExistantes();
    }

    private void creerPremierAdmin() {
        if (utilisateurRepository.countByRole(Role.ADMIN) > 0) {
            return;
        }
        if (adminPassword == null || adminPassword.length() < 8) {
            log.warn("Aucun admin en base : définir ADMIN_PASSWORD (8 caractères minimum) pour en créer un au démarrage");
            return;
        }
        Utilisateur admin = new Utilisateur();
        admin.setUsername(adminUsername);
        admin.setMotDePasse(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        utilisateurRepository.save(admin);
        log.info("Admin '{}' créé", adminUsername);
    }

    private void rattacherDonneesExistantes() {
        if (proprietaireDonnees == null || proprietaireDonnees.isBlank()) {
            return;
        }
        utilisateurRepository.findByUsername(proprietaireDonnees.trim()).ifPresentOrElse(
                utilisateur -> {
                    int comptes = compteRepository.rattacherOrphelins(utilisateur.getId());
                    int categories = categorieRepository.rattacherOrphelines(utilisateur.getId());
                    if (comptes + categories > 0) {
                        log.info("{} compte(s) et {} catégorie(s) sans propriétaire rattachés à '{}'",
                                comptes, categories, utilisateur.getUsername());
                    }
                },
                () -> log.warn("PROPRIETAIRE_DONNEES='{}' : utilisateur introuvable, rien n'a été rattaché",
                        proprietaireDonnees));
    }
}