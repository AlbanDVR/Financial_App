import { Component, computed, signal } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CategorieService } from '../../services/categorie.service';
import { WidgetCategorieComponent } from '../../components/widgetCategorie/widgetCategorie.component';

const MOIS = [
    'janvier', 'février', 'mars', 'avril', 'mai', 'juin',
    'juillet', 'août', 'septembre', 'octobre', 'novembre', 'décembre'
];

@Component({
    imports: [WidgetCategorieComponent, FormsModule, NgTemplateOutlet],
    selector: 'app-categories-page',
    styleUrl: './categorie.pages.scss',
    templateUrl: './categorie.pages.html',
})
export class CategoriesPages {

    allCategories = signal<Categorie[]>([]);
    depenses = computed(() => this.allCategories().filter(c => c.type === 'DEPENSE'));
    recettes = computed(() => this.allCategories().filter(c => c.type === 'RECETTE'));

    /** Somme du mois en cours par catégorie */
    totaux = signal<Record<number, number>>({});
    moisCourant = `${MOIS[new Date().getMonth()]} ${new Date().getFullYear()}`;

    isLoading = signal(false);
    errorMessage = signal<string | null>(null);

    nouveauNom = '';
    nouveauType: TypeCategorie = 'DEPENSE';
    nouveauBudget: number | null = null;
    isCreating = signal(false);

    /** Glisser-déposer : catégorie déplacée et catégorie survolée */
    glissee = signal<number | null>(null);
    survolee = signal<number | null>(null);

    constructor(private categorieService: CategorieService) {
        this.getAllCategories();
        this.chargerTotaux();
    }

    getAllCategories(): void {
        this.isLoading.set(true);
        this.errorMessage.set(null);

        this.categorieService.getAllCategories().subscribe((categories: Categorie[]) => {
            this.allCategories.set(categories);
            this.isLoading.set(false);
        });
    }

    chargerTotaux(): void {
        const maintenant = new Date();
        this.categorieService.getTotaux(maintenant.getFullYear(), maintenant.getMonth() + 1)
            .subscribe(totaux => this.totaux.set(totaux));
    }

    montantMois(categorie: Categorie): number {
        return Math.abs(this.totaux()[categorie.id] ?? 0);
    }

    onCreer(): void {
        if (!this.nouveauNom.trim()) {
            return;
        }

        this.isCreating.set(true);
        this.errorMessage.set(null);

        this.categorieService.createCategorie({
            nom: this.nouveauNom.trim(),
            type: this.nouveauType,
            budgetMensuel: this.nouveauType === 'DEPENSE' ? this.nouveauBudget ?? null : null,
        }).subscribe({
            next: (categorie) => {
                this.allCategories.update(categories => [...categories, categorie]);
                this.nouveauNom = '';
                this.nouveauBudget = null;
                this.isCreating.set(false);
            },
            error: (err) => {
                this.isCreating.set(false);
                this.errorMessage.set("Erreur lors de la création de la catégorie.");
                console.error(err);
            },
        });
    }

    onRenommer(event: { id: number; nom: string }): void {
        this.errorMessage.set(null);

        this.categorieService.renommer(event.id, event.nom).subscribe({
            next: (categorie) => this.remplacer(categorie),
            error: (err) => {
                this.errorMessage.set("Erreur lors du renommage de la catégorie.");
                console.error(err);
            },
        });
    }

    onModifierBudget(event: { id: number; budgetMensuel: number | null }): void {
        this.errorMessage.set(null);

        this.categorieService.updateBudget(event.id, event.budgetMensuel).subscribe({
            next: (categorie) => this.remplacer(categorie),
            error: (err) => {
                this.errorMessage.set("Erreur lors de la modification du budget.");
                console.error(err);
            },
        });
    }

    onSupprimer(id: number): void {
        this.categorieService.deleteCategorie(id).subscribe(() => {
            this.allCategories.update(categories => categories.filter(c => c.id !== id));
        });
    }

    onDragStart(event: DragEvent, categorie: Categorie): void {
        this.glissee.set(categorie.id);
        if (event.dataTransfer) {
            event.dataTransfer.effectAllowed = 'move';
            event.dataTransfer.setData('text/plain', String(categorie.id));
        }
    }

    onDragOver(event: DragEvent, cible: Categorie): void {
        const source = this.allCategories().find(c => c.id === this.glissee());
        // On ne mélange pas dépenses et recettes
        if (!source || source.type !== cible.type) {
            return;
        }
        event.preventDefault();
        this.survolee.set(cible.id);
    }

    onDrop(event: DragEvent, cible: Categorie): void {
        event.preventDefault();
        const sourceId = this.glissee();
        this.onDragEnd();
        if (sourceId === null || sourceId === cible.id) {
            return;
        }

        const avant = this.allCategories();
        const liste = [...avant];
        const [deplacee] = liste.splice(liste.findIndex(c => c.id === sourceId), 1);
        liste.splice(liste.findIndex(c => c.id === cible.id) + (avant.indexOf(deplacee) < avant.indexOf(cible) ? 1 : 0), 0, deplacee);
        this.allCategories.set(liste);

        this.categorieService.reordonner(liste.map(c => c.id)).subscribe({
            error: (err) => {
                this.allCategories.set(avant);
                this.errorMessage.set("Erreur lors de l'enregistrement de l'ordre.");
                console.error(err);
            },
        });
    }

    onDragEnd(): void {
        this.glissee.set(null);
        this.survolee.set(null);
    }

    /** Position de l'indicateur de dépôt : au-dessus en remontant, en dessous en descendant */
    dessous(cible: Categorie): boolean {
        const liste = this.allCategories();
        return liste.findIndex(c => c.id === this.glissee()) < liste.indexOf(cible);
    }

    private remplacer(categorie: Categorie): void {
        this.allCategories.update(categories => categories.map(c => c.id === categorie.id ? categorie : c));
    }
}