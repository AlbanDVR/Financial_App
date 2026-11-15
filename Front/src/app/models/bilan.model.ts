/** Bilan écrit d'un mois (texte null = pas encore écrit), avec recettes et dépenses du mois */
interface Bilan {
    annee: number;
    mois: number;
    texte: string | null;
    dateModification: string | null;
    recettes: number;
    depenses: number;
}
