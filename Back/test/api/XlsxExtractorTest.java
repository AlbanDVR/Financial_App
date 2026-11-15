package api;

import com.finance.api.extract.XlsxExtractor;
import com.finance.api.extract.dto.CompteDto;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Test;

import java.io.FileInputStream;
import java.util.List;

public class XlsxExtractorTest {

    @Test
    public void testExtraction() throws Exception {

        XlsxExtractor extractor = new XlsxExtractor();

        try (FileInputStream fis = new FileInputStream("../releve_test.xlsx");
             Workbook workbook = new XSSFWorkbook(fis)) {

            List<CompteDto> resultat = extractor.extract(workbook);
            resultat.forEach(c -> {
                System.out.println("Compte: " + c.getNom() + " / solde: " + c.getSolde());
                c.getTransactions().forEach(t ->
                        System.out.println("  - " + t.getDate() + " | " + t.getLibelle() + " | " + t.getMontant()));
            });
        }
    }
}
