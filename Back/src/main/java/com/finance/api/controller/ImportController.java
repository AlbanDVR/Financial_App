package com.finance.api.controller;

import com.finance.api.service.ImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * API REST des import
 * {@code /api/import}
 */
@RestController
@RequestMapping("/api/import")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;

    /**
     * Import d'un fichier xlsx dans la BDD
     * {@code POST api/import/xlsx}
     * @param file MultipartFile
     * @return ResponseEntity<Void>
     * @throws IOException Status de l'appel
     */
    @PostMapping("/xlsx")
    public ResponseEntity<Void> importXlsx(@RequestParam("file") MultipartFile file) throws IOException {
        importService.importFromXlsx(file.getInputStream());
        return ResponseEntity.ok().build();
    }
}