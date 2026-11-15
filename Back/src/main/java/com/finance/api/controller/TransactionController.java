package com.finance.api.controller;

import com.finance.api.dto.NouvelleTransaction;
import com.finance.api.model.Transaction;
import com.finance.api.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * API REST des transactions
 * {@code /api/transaction}
 */
@RestController
@RequestMapping("/api/transaction")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    /**
     * Liste toutes les transactions
     * {@code GET /api/transaction/getAll}
     * @return List<Transaction>
     */
    @GetMapping("/getAll")
    public List<Transaction> allTransactions() {
        return transactionService.getAllTransactions();
    }

    /**
     * Liste toutes les transactions par rapport à une date
     * {@code GET /api/transaction/getAllByDate}
     * @param date LocalDate
     * @return List<Transaction>
     */
    @GetMapping("/getAllByDate")
    public List<Transaction> getAllByDate(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return transactionService.getAllTransactionsByDate(date);
    }

    /**
     * Liste toutes les transactions par rapport à une année
     * {@code GET /api/transaction/getAllByYear}
     * @param year int
     * @return List<Transaction>
     */
    @GetMapping("/getAllByYear")
    public List<Transaction> getAllByYear(@RequestParam int year) {
        return transactionService.getAllTransactionsByYear(year);
    }

    /**
     * Liste toutes les transactions par rapport à une année et un mois
     * {@code GET /api/transaction/getAllByYearAndMonth}
     * @param year int
     * @param month int
     * @return List<Transaction>
     */
    @GetMapping("/getAllByYearAndMonth")
    public List<Transaction> getAllByYearAndMonth(@RequestParam int year, @RequestParam int month) {
        return transactionService.getAllTransactionsByYearAndMonth(year, month);
    }

    /**
     * Liste toutes les années disponibles dans les transactions
     * {@code GET /api/transaction/years}
     * @return List<Integer>
     */
    @GetMapping("/years")
    public List<Integer> getAvailableYears() {
        return transactionService.getAvailableYears();
    }

    /**
     * Liste tous les mois des transactions disponibles par rapport à une année
     * {@code GET /api/transaction/months}
     * @param year int
     * @return List<Integer>
     */
    @GetMapping("/months")
    public List<Integer> getAvailableMonths(@RequestParam int year) {
        return transactionService.getAvailableMonths(year);
    }

    /**
     * Liste tous les jours des transactions disponibles par rapport à une année et un mois
     * {@code GET /api/transaction/days}
     * @param year int
     * @param month int
     * @return List<Integer>
     */
    @GetMapping("/days")
    public List<Integer> getAvailableDays(@RequestParam int year, @RequestParam int month) {
        return transactionService.getAvailableDays(year, month);
    }

    /**
     * Liste les transactions d'une catégorie, sur un mois, une année ou toute la période
     * {@code GET /api/transaction/byCategorie}
     * @param categorieId Long
     * @param year Integer (facultatif)
     * @param month Integer (facultatif)
     * @return List<Transaction>
     */
    @GetMapping("/byCategorie")
    public List<Transaction> getByCategorie(@RequestParam Long categorieId,
                                            @RequestParam(required = false) Integer year,
                                            @RequestParam(required = false) Integer month) {
        return transactionService.getTransactionsByCategorie(categorieId, year, month);
    }

    /**
     * Ajoute une transaction à la main
     * {@code POST /api/transaction}
     * @param nouvelle NouvelleTransaction
     * @return Transaction
     */
    @PostMapping
    public Transaction creer(@RequestBody NouvelleTransaction nouvelle) {
        return transactionService.creer(nouvelle);
    }

    /**
     * Coche / décoche « black » sur une transaction
     * {@code PUT /api/transaction/{id}/black}
     * @param id Long
     * @param corps {"black": true|false}
     * @return Transaction
     */
    @PutMapping("/{id}/black")
    public Transaction modifierBlack(@PathVariable Long id, @RequestBody Map<String, Boolean> corps) {
        return transactionService.modifierBlack(id, Boolean.TRUE.equals(corps.get("black")));
    }

    /**
     * Supprime une transaction ajoutée à la main
     * {@code DELETE /api/transaction/{id}}
     * @param id Long
     */
    @DeleteMapping("/{id}")
    public void supprimer(@PathVariable Long id) {
        transactionService.supprimer(id);
    }
}
