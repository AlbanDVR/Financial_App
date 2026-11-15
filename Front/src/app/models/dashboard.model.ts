interface CompteResume {
    id: number;
    nom: string;
    banque: string;
    solde: number;
}

interface MoisResume {
    annee: number;
    mois: number;
    recettes: number;
    depenses: number;
}

interface CategorieResume {
    id: number;
    nom: string;
    montant: number;
    budget: number | null;
}

interface OperationResume {
    id: number;
    date: string;
    libelle: string;
    montant: number;
    compte: string;
    categorie: string | null;
}

/** Données du dashboard d'un mois (dépenses en positif, virements entre ses comptes exclus) */
interface ResumeDashboard {
    annee: number;
    mois: number;
    recettes: number;
    depenses: number;
    recettesMoisPrecedent: number;
    depensesMoisPrecedent: number;
    nbVirementsInternes: number;
    soldeTotal: number;
    nbARanger: number;
    comptes: CompteResume[];
    evolution: MoisResume[];
    depensesParCategorie: CategorieResume[];
    depensesNonRangees: number;
    dernieresOperations: OperationResume[];
}
