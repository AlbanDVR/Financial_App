package com.finance.api.service;

import com.finance.api.extract.XlsxExtractor;
import com.finance.api.extract.dto.CompteDto;
import com.finance.api.extract.dto.TransactionDto;
import com.finance.api.model.Compte;
import com.finance.api.model.Transaction;
import com.finance.api.repository.CompteRepository;
import com.finance.api.repository.TransactionRepository;
import com.finance.api.security.UtilisateurCourant;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

/**
 * Logique métier autour de l'import d'un fichier
 */
@Service
@RequiredArgsConstructor
public class ImportService {

    private final XlsxExtractor xlsxExtractor;
    private final CompteRepository compteRepository;
    private final TransactionRepository transactionRepository;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Permet l'extraction et l'enregistrement en BDD d'un fichier Xlsx
     * @param fileStream InputStream
     */
    public void importFromXlsx(InputStream fileStream) {
        try (Workbook workbook = new XSSFWorkbook(fileStream)) {
            List<CompteDto> comptesExtraits = xlsxExtractor.extract(workbook);
            for(CompteDto compteDto : comptesExtraits) {
                enregistrer(compteDto);
            }
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de la lecture du fichier xlsx", e);
        }
    }

    /**
     * Permet l'enregistrement en BDD d'un {@link CompteDto}
     * @param compteDto CompteDto
     * @see CompteDto
     */
    private void enregistrer(CompteDto compteDto) {

        // Compte
        Optional<Compte> compteExistant = compteRepository.findByNomAndBanqueAndUtilisateurId(
                compteDto.getNom(), compteDto.getBanque(), utilisateurCourant.id());
        Compte compte = new Compte();

        if(compteExistant.isEmpty()){
            // Si le compte existe pas
            compte.setBanque(compteDto.getBanque());
            compte.setNom(compteDto.getNom());
            compte.setSolde(compteDto.getSolde());
            compte.setUtilisateur(utilisateurCourant.entite());
        }
        else{
            // Si le compte existe
            compte = compteExistant.get();
            compte.setSolde(compteDto.getSolde());
        }

        compte = compteRepository.save(compte);

        // Transactions
        for (TransactionDto transactionDto : compteDto.getTransactions()) {
            // S'il existe déjà la transaction dans le compte
            if(transactionRepository.existsByCompteIdAndDateAndLibelleAndMontant(compte.getId(), transactionDto.getDate(), transactionDto.getLibelle(), transactionDto.getMontant())){
                continue;
            }

            // Sinon
            Transaction transaction = new Transaction();
            transaction.setCompte(compte);
            transaction.setDate(transactionDto.getDate());
            transaction.setLibelle(transactionDto.getLibelle());
            transaction.setMontant(transactionDto.getMontant());
            transactionRepository.save(transaction);
        }
    }
}