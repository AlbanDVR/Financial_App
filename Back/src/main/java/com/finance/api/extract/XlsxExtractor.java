package com.finance.api.extract;

import com.finance.api.extract.dto.CompteDto;
import com.finance.api.extract.dto.TransactionDto;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Permet de faire l'extraction d'un fichier xlsx, et de mettre les données dans les dtos
 */
@Component
public class XlsxExtractor {

    private static final String BANQUE_PAR_DEFAUT = "Crédit Agricole Centre Est"; // à variabiliser quand implémentation d'une autre banque
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    // Ligne du titulaire qui précède chaque compte (ex : "M.       DUPONT JEAN", "MME DUPONT MARIE")
    private static final Pattern LIGNE_TITULAIRE = Pattern.compile("^(M\\.|MME|MLLE|MR)\\s+\\S.*");

    // Ligne de transaction : commence par une date jj/mm/aaaa
    private static final Pattern LIGNE_DATE = Pattern.compile("^\\d{2}/\\d{2}/\\d{4}$");

    private final DataFormatter dataFormatter = new DataFormatter();

    public List<CompteDto> extract(Workbook workbook) {
        List<CompteDto> comptesExtraits = new ArrayList<>();

        Sheet sheet = workbook.getSheetAt(0);

        // Lecture ligne par ligne, sans décalage fixe : un compte sans opération n'a pas de tableau
        // ("Aucune opération effectuée..."), et le compte suivant peut commencer juste après.
        CompteDto compte = null;

        for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);

            if (row == null) {
                continue;
            }

            String colonneA = getString(row, 0).trim();

            if (LIGNE_TITULAIRE.matcher(colonneA).matches()) {
                // Nouveau compte : son nom est sur la ligne suivante
                compte = new CompteDto();
                compte.setBanque(BANQUE_PAR_DEFAUT);
                Row ligneNom = sheet.getRow(i + 1);
                compte.setNom(ligneNom == null ? "" : getString(ligneNom, 0).trim());
                comptesExtraits.add(compte);
                i++;
            } else if (compte == null) {
                // En-tête du fichier ("Téléchargement du ...") avant le premier compte
                continue;
            } else if (getString(row, 1).trim().startsWith("Solde")) {
                compte.setSolde(parseDouble(getString(row, 2)));
            } else if (LIGNE_DATE.matcher(colonneA).matches()) {
                TransactionDto transaction = new TransactionDto();

                transaction.setDate(parseLocalDate(colonneA));
                transaction.setLibelle(getString(row, 1));
                transaction.setMontant(
                        getString(row, 2).isBlank() ? parseDouble(getString(row, 3)) : -1 * parseDouble(getString(row, 2))
                );

                compte.getTransactions().add(transaction);
            }
            // Autres lignes ("Liste des opérations...", en-têtes de colonnes, "Aucune opération...") : ignorées
        }

        return comptesExtraits;

    }

    private String getString(Row row, int index) {
        return dataFormatter.formatCellValue(row.getCell(index));
    }

    private Double parseDouble(String value) {
        String cleaned = value.replaceAll("\\p{javaSpaceChar}", "")
                .replace("€", "")
                .trim();

        if (cleaned.contains(",") && cleaned.contains(".")) {
            // Cas "1,147.06"
            cleaned = cleaned.replace(",", "");
        } else {
            // Cas "2706,58"
            cleaned = cleaned.replace(",", ".");
        }

        return Double.parseDouble(cleaned);
    }

    private LocalDate parseLocalDate(String value) {

        return LocalDate.parse(value.trim(), DATE_FORMAT);
    }
}