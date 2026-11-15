import { Component, computed, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RangementService } from '../../services/rangement.service';
import { CategorieService } from '../../services/categorie.service';
import { ChoixCategorieComponent } from '../../components/choixCategorie/choixCategorie.component';

@Component({
    imports: [CommonModule, FormsModule, ChoixCategorieComponent],
    selector: 'app-rangement-page',
    styleUrl: './rangement.pages.scss',
    templateUrl: './rangement.pages.html',
})
export class RangementPages {

    groupes = signal<GroupeNonRange[]>([]);
    categories = signal<Categorie[]>([]);
    rangeesAuto = signal<RangementAuto[]>([]);

    onglet = signal<TypeCategorie>('DEPENSE');
    ouverts = signal<Set<string>>(new Set());

    isLoading = signal(false);
    isRangementAuto = signal(false);
    message = signal<string | null>(null);
    errorMessage = signal<string | null>(null);

    /** Catégorie choisie pour chaque transaction, pré-remplie avec la suggestion */
    choix: Record<number, number | null> = {};
    /** Note saisie pour chaque transaction */
    notes: Record<number, string> = {};

    groupesAffiches = computed(() => this.groupes().filter(g => g.type === this.onglet()));
    categoriesAffichees = computed(() => this.categories().filter(c => c.type === this.onglet()));
    nbDepenses = computed(() => this.compter('DEPENSE'));
    nbRecettes = computed(() => this.compter('RECETTE'));

    constructor(private rangementService: RangementService, private categorieService: CategorieService) {
        this.categorieService.getAllCategories().subscribe(categories => this.categories.set(categories));
        this.charger();
    }

    charger(): void {
        this.isLoading.set(true);
        this.rangementService.getNonRangees().subscribe({
            next: (groupes) => {
                this.choix = {};
                this.notes = {};
                for (const groupe of groupes) {
                    for (const transaction of groupe.transactions) {
                        this.choix[transaction.id] = transaction.suggestionId;
                    }
                }
                // Les groupes aux suggestions différentes (ex : Lydia) sont ouverts : il faut regarder ligne par ligne
                this.ouverts.set(new Set(groupes.filter(g => this.suggestionsMixtes(g)).map(g => this.cle(g))));
                this.groupes.set(groupes);
                this.isLoading.set(false);
            },
            error: (err) => {
                this.isLoading.set(false);
                this.errorMessage.set('Erreur lors du chargement des transactions à ranger.');
                console.error(err);
            },
        });
    }

    onRangerAutomatiquement(): void {
        this.isRangementAuto.set(true);
        this.message.set(null);
        this.errorMessage.set(null);

        this.rangementService.rangerAutomatiquement().subscribe({
            next: (rangees) => {
                this.isRangementAuto.set(false);
                this.rangeesAuto.set(rangees);
                this.message.set(rangees.length === 0
                    ? 'Aucune transaction reconnue avec assez de certitude.'
                    : `${rangees.length} transaction(s) rangée(s) automatiquement, vérifie-les ci-dessous.`);
                this.charger();
            },
            error: (err) => {
                this.isRangementAuto.set(false);
                this.errorMessage.set('Erreur lors du rangement automatique.');
                console.error(err);
            },
        });
    }

    onRanger(groupe: GroupeNonRange): void {
        const affectations: Affectation[] = groupe.transactions
            .filter(t => this.choix[t.id] != null)
            .map(t => ({ transactionId: t.id, categorieId: this.choix[t.id], note: this.notes[t.id]?.trim() || null }));
        if (affectations.length === 0) {
            return;
        }
        this.errorMessage.set(null);

        this.rangementService.ranger(affectations).subscribe({
            next: () => {
                const rangees = new Set(affectations.map(a => a.transactionId));
                this.groupes.update(groupes => groupes
                    .map(g => g === groupe ? { ...g, transactions: g.transactions.filter(t => !rangees.has(t.id)) } : g)
                    .filter(g => g.transactions.length > 0));
            },
            error: (err) => {
                this.errorMessage.set('Erreur lors du rangement.');
                console.error(err);
            },
        });
    }

    /** Corrige (ou annule si null) une transaction rangée automatiquement */
    onCorriger(rangee: RangementAuto, categorieId: number | null): void {
        this.rangementService.ranger([{ transactionId: rangee.transaction.id, categorieId }]).subscribe({
            next: () => {
                if (categorieId === null) {
                    this.rangeesAuto.update(rangees => rangees.filter(r => r !== rangee));
                    this.charger();
                    return;
                }
                const categorie = this.categories().find(c => c.id === categorieId) ?? null;
                this.rangeesAuto.update(rangees => rangees.map(r =>
                    r === rangee ? { ...r, transaction: { ...r.transaction, categorie } } : r));
            },
            error: (err) => {
                this.errorMessage.set('Erreur lors de la correction.');
                console.error(err);
            },
        });
    }

    appliquerAuGroupe(groupe: GroupeNonRange, categorieId: number | null): void {
        for (const transaction of groupe.transactions) {
            this.choix[transaction.id] = categorieId;
        }
    }

    noterLeGroupe(groupe: GroupeNonRange, note: string): void {
        for (const transaction of groupe.transactions) {
            this.notes[transaction.id] = note;
        }
    }

    basculer(groupe: GroupeNonRange): void {
        const cle = this.cle(groupe);
        this.ouverts.update(ouverts => {
            const copie = new Set(ouverts);
            copie.has(cle) ? copie.delete(cle) : copie.add(cle);
            return copie;
        });
    }

    estOuvert(groupe: GroupeNonRange): boolean {
        return this.ouverts().has(this.cle(groupe));
    }

    cle(groupe: GroupeNonRange): string {
        return groupe.type + '|' + groupe.motif;
    }

    suggestionsMixtes(groupe: GroupeNonRange): boolean {
        return new Set(groupe.transactions.map(t => t.suggestionId)).size > 1;
    }

    nbChoisis(groupe: GroupeNonRange): number {
        return groupe.transactions.filter(t => this.choix[t.id] != null).length;
    }

    /** Résumé du choix actuel du groupe */
    resume(groupe: GroupeNonRange): string {
        const choisis = new Set(groupe.transactions.map(t => this.choix[t.id] ?? null));
        if (choisis.size > 1) {
            return 'plusieurs catégories';
        }
        const [categorieId] = [...choisis];
        return categorieId === null ? 'à choisir' : '→ ' + this.nomCategorie(categorieId);
    }

    /** Premier rappel de note du groupe (affiché même groupe replié) */
    rappel(groupe: GroupeNonRange): string | null {
        return groupe.transactions.find(t => t.rappel)?.rappel ?? null;
    }

    nomCategorie(id: number | null): string {
        return this.categories().find(c => c.id === id)?.nom ?? '';
    }

    categoriesDuSens(montant: number): Categorie[] {
        const type: TypeCategorie = montant > 0 ? 'RECETTE' : 'DEPENSE';
        return this.categories().filter(c => c.type === type);
    }

    total(groupe: GroupeNonRange): number {
        return groupe.transactions.reduce((somme, t) => somme + t.montant, 0);
    }

    private compter(type: TypeCategorie): number {
        return this.groupes().filter(g => g.type === type).reduce((nb, g) => nb + g.transactions.length, 0);
    }
}