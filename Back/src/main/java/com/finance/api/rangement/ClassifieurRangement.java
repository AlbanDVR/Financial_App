package com.finance.api.rangement;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Devine la catégorie d'une transaction à partir des transactions déjà rangées (l'historique).
 * <p>
 * 1. Libellé : on cherche dans l'historique les transactions au libellé le plus proche
 *    (mots communs après normalisation, coefficient de Dice).
 * 2. Montant : pour chaque catégorie candidate, on regarde si le montant ressemble aux montants
 *    déjà rangés dans cette catégorie (estimation par noyau, en échelle logarithmique,
 *    avec une largeur propre à chaque catégorie : une catégorie aux montants très réguliers
 *    comme « Lessive » à 4 € est très sélective, une catégorie aux montants variés l'est moins).
 * 3. Récence : les rangements récents pèsent plus que les anciens.
 * <p>
 * Le rangement n'est automatique que si tout concorde (libellé très proche, catégorie
 * nettement majoritaire, montant plausible). Sinon on renvoie seulement une suggestion.
 * Classe sans dépendance à Spring/JPA pour pouvoir la tester facilement.
 */
public class ClassifieurRangement {

    /** Similarité de libellé minimale pour qu'une transaction de l'historique soit prise en compte */
    static final double SIMILARITE_MIN = 0.4;
    /** Similarité de libellé minimale pour ranger automatiquement (sinon suggestion) */
    static final double SIMILARITE_AUTO = 0.8;
    /** On garde les voisins à moins de cet écart de la meilleure similarité */
    static final double TOLERANCE_PALIER = 0.1;
    /** Probabilité minimale de la meilleure catégorie pour ranger automatiquement */
    static final double CONFIANCE_AUTO = 0.9;
    /** Un rangement vieux d'un an compte deux fois moins */
    static final double DEMI_VIE_JOURS = 365;
    /** Largeurs du noyau en log(montant) : 0.15 ≈ ±15 %, 1.0 ≈ ×2.7 */
    static final double LARGEUR_MIN = 0.15;
    static final double LARGEUR_MAX = 1.0;
    /** Largeur utilisée tant qu'une catégorie a moins de 3 exemples (≈ ±25 %) */
    static final double LARGEUR_PEU_D_EXEMPLES = 0.25;
    /** Montant plausible s'il est à moins de N largeurs d'un montant déjà vu dans la catégorie */
    static final double ECART_PLAUSIBLE = 3;

    /** Mots bancaires qui n'aident pas à reconnaître le commerçant */
    static final Set<String> MOTS_IGNORES = Set.of(
            "CB", "CARTE", "PAIEMENT", "PAR", "PRLV", "PRELEVEMENT", "SEPA", "VIR", "VIREMENT",
            "INST", "INSTANTANE", "RECU", "EMIS", "FACTURE", "REF", "ECH", "DU", "LE", "LA", "DE"
    );

    /**
     * Une transaction déjà rangée (note facultative laissée lors du rangement)
     */
    public record Exemple(String libelle, double montant, LocalDate date, long categorieId, String note) {
    }

    /**
     * Résultat : catégorie proposée (null si aucune idée), confiance entre 0 et 1,
     * si elle est assez sûre pour être appliquée sans demander,
     * et la note de la transaction déjà rangée la plus ressemblante (null si aucune)
     */
    public record Prediction(Long categorieId, double confiance, boolean automatique, String note) {
        public static final Prediction AUCUNE = new Prediction(null, 0, false, null);
    }

    private record ExempleIndexe(Exemple exemple, Set<String> mots, double logMontant) {
    }

    private record Voisin(ExempleIndexe exemple, double poids) {
    }

    /** mot → exemples contenant ce mot, séparé entre recettes (true) et dépenses (false) */
    private final Map<Boolean, Map<String, List<ExempleIndexe>>> index = new HashMap<>();

    public ClassifieurRangement(List<Exemple> historique) {
        for (Exemple exemple : historique) {
            Set<String> mots = mots(exemple.libelle());
            if (mots.isEmpty() || exemple.montant() == 0) {
                continue;
            }
            ExempleIndexe indexe = new ExempleIndexe(exemple, mots, Math.log(Math.abs(exemple.montant())));
            Map<String, List<ExempleIndexe>> parMot = index.computeIfAbsent(estRecette(exemple.montant()), k -> new HashMap<>());
            for (String mot : mots) {
                parMot.computeIfAbsent(mot, k -> new ArrayList<>()).add(indexe);
            }
        }
    }

    /**
     * Normalise un libellé bancaire : majuscules, sans accents ni ponctuation,
     * sans mots contenant des chiffres (dates, références, n° de carte) et sans mots bancaires génériques.
     * Ex : "CB CARREFOUR 12/09 PARIS 4" → "CARREFOUR PARIS", "LYDIA LYDIA SOLUTION LYDIA" → "LYDIA SOLUTION"
     * @param libelle String
     * @return String (vide si rien de significatif)
     */
    public static String normaliser(String libelle) {
        return String.join(" ", mots(libelle));
    }

    /**
     * Une transaction positive est une recette, sinon une dépense
     * @param montant double
     * @return boolean
     */
    public static boolean estRecette(double montant) {
        return montant > 0;
    }

    /**
     * Devine la catégorie d'une transaction
     * @param libelle String
     * @param montant double
     * @param date LocalDate
     * @return Prediction
     */
    public Prediction predire(String libelle, double montant, LocalDate date) {
        Set<String> mots = mots(libelle);
        if (mots.isEmpty() || montant == 0) {
            return Prediction.AUCUNE;
        }

        // 1. Voisins par libellé, uniquement parmi les transactions du même sens (recette/dépense)
        Map<String, List<ExempleIndexe>> parMot = index.getOrDefault(estRecette(montant), Map.of());
        Map<ExempleIndexe, Double> similarites = new HashMap<>();
        for (String mot : mots) {
            for (ExempleIndexe exemple : parMot.getOrDefault(mot, List.of())) {
                similarites.computeIfAbsent(exemple, e -> dice(mots, e.mots()));
            }
        }
        double meilleureSimilarite = similarites.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        if (meilleureSimilarite < SIMILARITE_MIN) {
            return Prediction.AUCUNE;
        }

        // On ne garde que le meilleur palier : si des libellés identiques existent, on n'utilise qu'eux
        double seuil = Math.max(SIMILARITE_MIN, meilleureSimilarite - TOLERANCE_PALIER);
        Map<Long, List<Voisin>> parCategorie = new HashMap<>();
        similarites.forEach((exemple, similarite) -> {
            if (similarite >= seuil) {
                double poids = similarite * recence(exemple.exemple().date(), date);
                parCategorie.computeIfAbsent(exemple.exemple().categorieId(), k -> new ArrayList<>())
                        .add(new Voisin(exemple, poids));
            }
        });

        // 2. Score de chaque catégorie = poids des voisins × ressemblance du montant
        double x = Math.log(Math.abs(montant));
        Map<Long, Double> scores = new HashMap<>();
        Map<Long, Double> poidsTotaux = new HashMap<>();
        Map<Long, Boolean> plausibles = new HashMap<>();
        parCategorie.forEach((categorieId, voisins) -> {
            double largeur = largeur(voisins);
            double poidsTotal = 0;
            double densite = 0;
            double ecartMin = Double.MAX_VALUE;
            for (Voisin voisin : voisins) {
                double ecart = (x - voisin.exemple().logMontant()) / largeur;
                poidsTotal += voisin.poids();
                densite += voisin.poids() * Math.exp(-0.5 * ecart * ecart);
                ecartMin = Math.min(ecartMin, Math.abs(ecart));
            }
            // densité normalisée par la largeur : une catégorie régulière qui colle au montant l'emporte
            scores.put(categorieId, densite / largeur);
            poidsTotaux.put(categorieId, poidsTotal);
            plausibles.put(categorieId, ecartMin <= ECART_PLAUSIBLE);
        });

        // 3. Décision
        double totalScores = scores.values().stream().mapToDouble(Double::doubleValue).sum();
        Map<Long, Double> base = totalScores > 1e-12 ? scores : poidsTotaux;
        double total = base.values().stream().mapToDouble(Double::doubleValue).sum();
        Map.Entry<Long, Double> meilleure = base.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow();
        double confiance = meilleure.getValue() / total;

        boolean montantPlausible = totalScores > 1e-12 && plausibles.get(meilleure.getKey());
        if (!montantPlausible) {
            // montant jamais vu dans cette catégorie : simple piste
            confiance = Math.min(confiance, 0.5);
        }
        // le libellé seulement proche réduit aussi la confiance affichée
        confiance *= Math.min(1, meilleureSimilarite / SIMILARITE_AUTO);

        boolean automatique = montantPlausible
                && meilleureSimilarite >= SIMILARITE_AUTO
                && confiance >= CONFIANCE_AUTO;

        return new Prediction(meilleure.getKey(), confiance, automatique, noteLaPlusProche(parCategorie.get(meilleure.getKey()), x));
    }

    /**
     * Note de la transaction au montant le plus proche parmi celles qui en ont une
     */
    private static String noteLaPlusProche(List<Voisin> voisins, double x) {
        return voisins.stream()
                .filter(v -> v.exemple().exemple().note() != null && !v.exemple().exemple().note().isBlank())
                .min(Comparator.comparingDouble(v -> Math.abs(x - v.exemple().logMontant())))
                .map(v -> v.exemple().exemple().note())
                .orElse(null);
    }

    /**
     * Largeur du noyau d'une catégorie : règle de Silverman sur l'écart-type pondéré des log(montants)
     */
    private static double largeur(List<Voisin> voisins) {
        double poidsTotal = voisins.stream().mapToDouble(Voisin::poids).sum();
        double moyenne = voisins.stream().mapToDouble(v -> v.poids() * v.exemple().logMontant()).sum() / poidsTotal;
        double variance = voisins.stream()
                .mapToDouble(v -> v.poids() * Math.pow(v.exemple().logMontant() - moyenne, 2)).sum() / poidsTotal;
        double largeur = 1.06 * Math.sqrt(variance) * Math.pow(voisins.size(), -0.2);
        if (voisins.size() < 3) {
            largeur = Math.max(largeur, LARGEUR_PEU_D_EXEMPLES);
        }
        return Math.min(LARGEUR_MAX, Math.max(LARGEUR_MIN, largeur));
    }

    private static double recence(LocalDate dateExemple, LocalDate date) {
        if (dateExemple == null || date == null) {
            return 1;
        }
        long jours = Math.abs(ChronoUnit.DAYS.between(dateExemple, date));
        return Math.pow(0.5, jours / DEMI_VIE_JOURS);
    }

    private static double dice(Set<String> a, Set<String> b) {
        long communs = a.stream().filter(b::contains).count();
        return 2.0 * communs / (a.size() + b.size());
    }

    private static Set<String> mots(String libelle) {
        if (libelle == null) {
            return Set.of();
        }
        String texte = Normalizer.normalize(libelle, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", " ")
                .trim();
        return Arrays.stream(texte.split(" "))
                .filter(mot -> mot.length() > 1)
                .filter(mot -> !mot.matches(".*\\d.*"))
                .filter(mot -> !MOTS_IGNORES.contains(mot))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}