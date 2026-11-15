interface Transaction {
    id: number;
    date: Date;
    libelle: string;
    montant: number;
    categorie: Categorie | null;
    note: string | null;
    /** Transaction « au black » (cochée à la main) */
    black: boolean;
    /** Ajoutée à la main (pas par un import) : peut être supprimée */
    manuelle: boolean;
    compte?: Compte;
}

/** Transaction ajoutée à la main (montant négatif = dépense, compteId null = Espèces) */
interface NouvelleTransaction {
    date: string;
    libelle: string;
    montant: number;
    compteId: number | null;
    categorieId: number | null;
    black: boolean;
    note: string | null;
}
