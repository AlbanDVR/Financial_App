package com.finance.api.service;

import com.finance.api.dto.Affectation;
import com.finance.api.dto.GroupeNonRange;
import com.finance.api.dto.RangementAuto;
import com.finance.api.dto.TransactionARanger;
import com.finance.api.model.Categorie;
import com.finance.api.model.Transaction;
import com.finance.api.model.TypeCategorie;
import com.finance.api.rangement.ClassifieurRangement;
import com.finance.api.rangement.ClassifieurRangement.Exemple;
import com.finance.api.rangement.ClassifieurRangement.Prediction;
import com.finance.api.repository.CategorieRepository;
import com.finance.api.repository.TransactionRepository;
import com.finance.api.security.UtilisateurCourant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Logique métier autour du rangement des transactions dans les catégories.
 * Le rangement apprend des transactions déjà rangées (voir {@link ClassifieurRangement}).
 */
@Service
@RequiredArgsConstructor
public class RangementService {

    private final TransactionRepository transactionRepository;
    private final CategorieRepository categorieRepository;
    private final UtilisateurCourant utilisateurCourant;

    /**
     * Range les transactions sans catégorie dont la catégorie est quasi certaine
     * @return List<RangementAuto> les transactions rangées, pour vérification
     */
    @Transactional
    public List<RangementAuto> rangerAutomatiquement() {
        ClassifieurRangement classifieur = entrainer();
        Map<Long, Categorie> categories = categorieRepository.findByUtilisateurId(utilisateurCourant.id()).stream()
                .collect(Collectors.toMap(Categorie::getId, Function.identity()));

        List<RangementAuto> rangees = new ArrayList<>();
        for (Transaction transaction : transactionRepository.findByCompteUtilisateurIdAndCategorieIsNull(utilisateurCourant.id())) {
            Prediction prediction = predire(classifieur, transaction);
            Categorie categorie = prediction.automatique() ? categories.get(prediction.categorieId()) : null;
            if (categorie != null) {
                transaction.setCategorie(categorie);
                rangees.add(new RangementAuto(transaction, prediction.confiance(), prediction.note()));
            }
        }
        transactionRepository.saveAll(rangees.stream().map(RangementAuto::transaction).toList());
        return rangees;
    }

    /**
     * Liste les transactions sans catégorie, groupées par sens et libellé normalisé,
     * avec une suggestion de catégorie et un éventuel rappel de note pour chacune
     * @return List<GroupeNonRange>
     */
    public List<GroupeNonRange> getNonRangees() {
        ClassifieurRangement classifieur = entrainer();
        Map<Cle, List<TransactionARanger>> groupes = new LinkedHashMap<>();

        transactionRepository.findByCompteUtilisateurIdAndCategorieIsNull(utilisateurCourant.id()).stream()
                .sorted(Comparator.comparing(Transaction::getDate).reversed())
                .forEach(transaction -> {
                    Prediction prediction = predire(classifieur, transaction);
                    Cle cle = new Cle(typeDe(transaction.getMontant()), cleDeGroupe(transaction));
                    groupes.computeIfAbsent(cle, k -> new ArrayList<>()).add(new TransactionARanger(
                            transaction.getId(), transaction.getDate(), transaction.getLibelle(), transaction.getMontant(),
                            prediction.categorieId(), prediction.confiance(), prediction.note()));
                });

        return groupes.entrySet().stream()
                .map(entry -> new GroupeNonRange(entry.getKey().motif(), entry.getKey().type(), entry.getValue()))
                .sorted(Comparator.comparingInt((GroupeNonRange g) -> g.transactions().size()).reversed())
                .toList();
    }

    /**
     * Range (ou dérange si categorieId est null) des transactions à la main, et met à jour leur note
     * @param affectations List<Affectation>
     */
    @Transactional
    public void ranger(List<Affectation> affectations) {
        List<Transaction> modifiees = new ArrayList<>();
        for (Affectation affectation : affectations) {
            Transaction transaction = transactionRepository.findByIdAndCompteUtilisateurId(affectation.transactionId(), utilisateurCourant.id())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction introuvable"));

            Categorie categorie = null;
            if (affectation.categorieId() != null) {
                categorie = categorieRepository.findByIdAndUtilisateurId(affectation.categorieId(), utilisateurCourant.id())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Catégorie introuvable"));
                if (!sensCoherent(transaction, categorie)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Une dépense ne peut pas être rangée dans une catégorie de recettes, et inversement");
                }
            }
            transaction.setCategorie(categorie);
            if (affectation.note() != null) {
                transaction.setNote(affectation.note().isBlank() ? null : affectation.note().trim());
            }
            modifiees.add(transaction);
        }
        transactionRepository.saveAll(modifiees);
    }

    /**
     * Sens d'une transaction d'après son montant
     * @param montant double
     * @return TypeCategorie
     */
    public static TypeCategorie typeDe(double montant) {
        return ClassifieurRangement.estRecette(montant) ? TypeCategorie.RECETTE : TypeCategorie.DEPENSE;
    }

    /**
     * Construit le classifieur à partir des transactions déjà rangées
     * (celles rangées dans une catégorie du mauvais sens sont ignorées)
     */
    private ClassifieurRangement entrainer() {
        List<Exemple> historique = transactionRepository.findByCompteUtilisateurIdAndCategorieIsNotNull(utilisateurCourant.id()).stream()
                .filter(t -> sensCoherent(t, t.getCategorie()))
                .map(t -> new Exemple(t.getLibelle(), t.getMontant(), t.getDate(), t.getCategorie().getId(), t.getNote()))
                .toList();
        return new ClassifieurRangement(historique);
    }

    private static Prediction predire(ClassifieurRangement classifieur, Transaction transaction) {
        return classifieur.predire(transaction.getLibelle(), transaction.getMontant(), transaction.getDate());
    }

    private static boolean sensCoherent(Transaction transaction, Categorie categorie) {
        return typeDe(transaction.getMontant()) == categorie.getType();
    }

    private static String cleDeGroupe(Transaction transaction) {
        String motif = ClassifieurRangement.normaliser(transaction.getLibelle());
        return motif.isBlank() ? transaction.getLibelle() : motif;
    }

    private record Cle(TypeCategorie type, String motif) {
    }
}