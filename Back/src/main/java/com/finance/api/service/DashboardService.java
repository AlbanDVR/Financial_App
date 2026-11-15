package com.finance.api.service;

import com.finance.api.dto.ResumeDashboard;
import com.finance.api.dto.ResumeDashboard.CategorieResume;
import com.finance.api.dto.ResumeDashboard.CompteResume;
import com.finance.api.dto.ResumeDashboard.MoisResume;
import com.finance.api.dto.ResumeDashboard.OperationResume;
import com.finance.api.model.Compte;
import com.finance.api.model.Transaction;
import com.finance.api.model.TypeCategorie;
import com.finance.api.repository.CategorieRepository;
import com.finance.api.repository.CompteRepository;
import com.finance.api.repository.TransactionRepository;
import com.finance.api.security.UtilisateurCourant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Logique métier autour du dashboard
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    /** Nombre de mois affichés dans l'évolution (mois choisi compris) */
    private static final int NB_MOIS_EVOLUTION = 12;
    /** Écart maximal en jours entre les deux côtés d'un virement entre ses propres comptes */
    private static final int JOURS_VIREMENT_INTERNE = 3;

    private final TransactionService transactionService;
    private final TransactionRepository transactionRepository;
    private final CompteRepository compteRepository;
    private final CategorieRepository categorieRepository;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Permet d'avoir le total des recettes à partir d'une liste de transaction
     * @param listTransaction List<Transaction>
     * @return float
     */
    public float getRecetteWithTransactions(List<Transaction> listTransaction) {

        float total = 0;

        for(Transaction transaction : listTransaction){
            if(transaction.getMontant() > 0){
                total += transaction.getMontant();
            }
        }

        return total;
    }

    /**
     * Permet d'avoir toutes les recettes connu en BDD
     * @return float
     */
    public float getAllRecette(){
        return getRecetteWithTransactions(transactionService.getAllTransactions());
    }

    /**
     * Permet d'avoir le total des recettes d'une année
     * @param year int
     * @return float
     */
    public float getRecetteByYears(int year){

        List<Transaction> listTransaction = transactionService.getAllTransactionsByYear(year);

        return getRecetteWithTransactions(listTransaction);
    }

    /**
     * Permet d'avoir le total des recettes d'un mois d'une année
     * @param year int
     * @param month int
     * @return float
     */
    public float getRecetteByMonths(int year, int month){

        List<Transaction> listTransaction = transactionService.getAllTransactionsByYearAndMonth(year, month);

        return getRecetteWithTransactions(listTransaction);
    }

    /**
     * Permet d'avoir toutes les données du dashboard pour un mois :
     * recettes / dépenses (virements entre ses propres comptes exclus), évolution sur 12 mois,
     * dépenses par catégorie avec budget, soldes des comptes et dernières opérations
     * @param year int
     * @param month int
     * @return ResumeDashboard
     */
    @Transactional(readOnly = true)
    public ResumeDashboard getResume(int year, int month) {
        Long utilisateurId = utilisateurCourant.id();
        YearMonth moisChoisi = YearMonth.of(year, month);
        YearMonth premierMois = moisChoisi.minusMonths(NB_MOIS_EVOLUTION - 1L);

        // Quelques jours de marge pour reconnaître les virements internes à cheval sur deux mois
        List<Transaction> transactions = transactionRepository.findByCompteUtilisateurIdAndDateBetween(utilisateurId,
                premierMois.atDay(1).minusDays(JOURS_VIREMENT_INTERNE),
                moisChoisi.atEndOfMonth().plusDays(JOURS_VIREMENT_INTERNE));
        Set<Transaction> internes = virementsInternes(transactions);

        Map<YearMonth, double[]> parMois = new HashMap<>();
        for (Transaction transaction : transactions) {
            if (internes.contains(transaction)) {
                continue;
            }
            double[] totaux = parMois.computeIfAbsent(YearMonth.from(transaction.getDate()), m -> new double[2]);
            if (transaction.getMontant() > 0) {
                totaux[0] += transaction.getMontant();
            } else {
                totaux[1] -= transaction.getMontant();
            }
        }

        List<MoisResume> evolution = new ArrayList<>();
        for (YearMonth m = premierMois; !m.isAfter(moisChoisi); m = m.plusMonths(1)) {
            double[] totaux = parMois.getOrDefault(m, new double[2]);
            evolution.add(new MoisResume(m.getYear(), m.getMonthValue(), arrondi(totaux[0]), arrondi(totaux[1])));
        }
        MoisResume courant = evolution.get(evolution.size() - 1);
        MoisResume precedent = evolution.get(evolution.size() - 2);

        List<Transaction> duMois = transactions.stream()
                .filter(t -> YearMonth.from(t.getDate()).equals(moisChoisi))
                .toList();
        int nbInternesDuMois = (int) duMois.stream().filter(internes::contains).count();

        List<Compte> comptes = compteRepository.findByUtilisateurId(utilisateurId);
        List<CompteResume> comptesResume = comptes.stream()
                .sorted(Comparator.comparing(Compte::getSolde).reversed())
                .map(c -> new CompteResume(c.getId(), c.getNom(), c.getBanque(), arrondi(c.getSolde())))
                .toList();
        double soldeTotal = comptes.stream().mapToDouble(Compte::getSolde).sum();

        List<OperationResume> dernieres = transactionRepository
                .findTop6ByCompteUtilisateurIdAndDateLessThanEqualOrderByDateDescIdDesc(utilisateurId, moisChoisi.atEndOfMonth())
                .stream()
                .map(t -> new OperationResume(t.getId(), t.getDate(), t.getLibelle(), t.getMontant(),
                        t.getCompte().getNom(), t.getCategorie() == null ? null : t.getCategorie().getNom()))
                .toList();

        return new ResumeDashboard(
                year, month,
                courant.recettes(), courant.depenses(),
                precedent.recettes(), precedent.depenses(),
                nbInternesDuMois,
                arrondi(soldeTotal),
                transactionRepository.countByCompteUtilisateurIdAndCategorieIsNull(utilisateurId),
                comptesResume,
                evolution,
                depensesParCategorie(utilisateurId, duMois, internes),
                arrondi(duMois.stream()
                        .filter(t -> !internes.contains(t) && t.getCategorie() == null && t.getMontant() < 0)
                        .mapToDouble(t -> -t.getMontant()).sum()),
                dernieres
        );
    }

    /**
     * Recettes et dépenses d'un mois de l'utilisateur connecté, virements entre ses comptes exclus
     * @param mois YearMonth
     * @return double[] {recettes, dépenses} (dépenses en positif)
     */
    @Transactional(readOnly = true)
    public double[] recettesDepenses(YearMonth mois) {
        List<Transaction> transactions = transactionRepository.findByCompteUtilisateurIdAndDateBetween(utilisateurCourant.id(),
                mois.atDay(1).minusDays(JOURS_VIREMENT_INTERNE), mois.atEndOfMonth().plusDays(JOURS_VIREMENT_INTERNE));
        Set<Transaction> internes = virementsInternes(transactions);
        double recettes = 0;
        double depenses = 0;
        for (Transaction transaction : transactions) {
            if (internes.contains(transaction) || !YearMonth.from(transaction.getDate()).equals(mois)) {
                continue;
            }
            if (transaction.getMontant() > 0) {
                recettes += transaction.getMontant();
            } else {
                depenses -= transaction.getMontant();
            }
        }
        return new double[]{arrondi(recettes), arrondi(depenses)};
    }

    /**
     * Dépenses nettes du mois par catégorie de dépenses (remboursements déduits),
     * avec les catégories ayant un budget même sans dépense, de la plus grosse à la plus petite
     */
    private List<CategorieResume> depensesParCategorie(Long utilisateurId, List<Transaction> duMois, Set<Transaction> internes) {
        Map<Long, Double> netParCategorie = new HashMap<>();
        for (Transaction transaction : duMois) {
            if (!internes.contains(transaction) && transaction.getCategorie() != null) {
                netParCategorie.merge(transaction.getCategorie().getId(), transaction.getMontant(), Double::sum);
            }
        }
        return categorieRepository.findByUtilisateurId(utilisateurId).stream()
                .filter(c -> c.getType() == TypeCategorie.DEPENSE)
                .map(c -> new CategorieResume(c.getId(), c.getNom(),
                        arrondi(Math.max(0, -netParCategorie.getOrDefault(c.getId(), 0.0))), c.getBudgetMensuel()))
                .filter(c -> c.montant() > 0 || c.budget() != null)
                .sorted(Comparator.comparingDouble(CategorieResume::montant).reversed()
                        .thenComparing(CategorieResume::nom))
                .toList();
    }

    /**
     * Repère les virements entre ses propres comptes : une sortie et une entrée du même montant,
     * sur deux comptes différents, à quelques jours d'écart. Chaque transaction n'est appariée qu'une fois.
     */
    private Set<Transaction> virementsInternes(List<Transaction> transactions) {
        Map<Long, List<Transaction>> sortiesParMontant = new HashMap<>();
        for (Transaction transaction : transactions) {
            if (transaction.getMontant() < 0) {
                sortiesParMontant.computeIfAbsent(enCentimes(-transaction.getMontant()), k -> new ArrayList<>()).add(transaction);
            }
        }

        Set<Transaction> internes = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Transaction> entrees = transactions.stream()
                .filter(t -> t.getMontant() > 0)
                .sorted(Comparator.comparing(Transaction::getDate))
                .toList();
        for (Transaction entree : entrees) {
            Transaction meilleure = null;
            long meilleurEcart = Long.MAX_VALUE;
            for (Transaction sortie : sortiesParMontant.getOrDefault(enCentimes(entree.getMontant()), List.of())) {
                long ecart = Math.abs(ChronoUnit.DAYS.between(sortie.getDate(), entree.getDate()));
                if (!internes.contains(sortie) && !sortie.getCompte().getId().equals(entree.getCompte().getId())
                        && ecart <= JOURS_VIREMENT_INTERNE && ecart < meilleurEcart) {
                    meilleure = sortie;
                    meilleurEcart = ecart;
                }
            }
            if (meilleure != null) {
                internes.add(meilleure);
                internes.add(entree);
            }
        }
        return internes;
    }

    private static long enCentimes(double montant) {
        return Math.round(montant * 100);
    }

    private static double arrondi(double montant) {
        return Math.round(montant * 100) / 100.0;
    }
}
