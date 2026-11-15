type TypeCategorie = 'DEPENSE' | 'RECETTE';

interface Categorie {
    id: number;
    nom: string;
    budgetMensuel: number | null;
    type: TypeCategorie;
    ordre: number | null;
}