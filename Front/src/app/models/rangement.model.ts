interface TransactionARanger {
    id: number;
    date: string;
    libelle: string;
    montant: number;
    suggestionId: number | null;
    confiance: number;
    rappel: string | null;
}

interface GroupeNonRange {
    motif: string;
    type: TypeCategorie;
    transactions: TransactionARanger[];
}

interface RangementAuto {
    transaction: Transaction;
    confiance: number;
    rappel: string | null;
}

interface Affectation {
    transactionId: number;
    categorieId: number | null;
    note?: string | null;
}