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

    private final DataFormatter dataFormatter = new DataFormatter();

    public List<CompteDto> extract(Workbook workbook) {
        List<CompteDto> comptesExtraits = new ArrayList<>();

        Sheet sheet = workbook.getSheetAt(0);

        for(int i=sheet.getFirstRowNum(); i<=sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);

            if (row == null) {
                continue;
            }

            // Nouveau compte
            if (LIGNE_TITULAIRE.matcher(getString(row, 0).trim()).matches()) {

                // Création du compte
                CompteDto compte = new CompteDto();

                compte.setBanque(BANQUE_PAR_DEFAUT);
                compte.setNom(getString(sheet.getRow(i + 1), 0));
                compte.setSolde(parseDouble(getString(sheet.getRow(i + 3), 2)));

                // Début des transactions
                i = i + 7;

                // Ajout des transactions dans le compte
                while (sheet.getRow(i) != null) {
                    // On récupère la transaction
                    Row _row = sheet.getRow(i);

                    // Création de la transaction
                    TransactionDto transaction = new TransactionDto();

                    transaction.setDate(parseLocalDate(getString(_row, 0)));
                    transaction.setLibelle(getString(_row, 1));
                    transaction.setMontant(
                            getString(_row, 2).isEmpty() ? parseDouble(getString(_row, 3)) : -1 * parseDouble(getString(_row, 2))
                    );

                    compte.getTransactions().add(transaction);

                    i++;
                }

                comptesExtraits.add(compte);
            }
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