import { Component, computed, effect, input, signal, untracked } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CategorieService } from '../../services/categorie.service';
import { TransactionService } from '../../services/transaction.service';
import { RangementService } from '../../services/rangement.service';
import { ChoixCategorieComponent } from '../../components/choixCategorie/choixCategorie.component';

const MOIS = [
    'Janvier', 'Février', 'Mars', 'Avril', 'Mai', 'Juin',
    'Juillet', 'Août', 'Septembre', 'Octobre', 'Novembre', 'Décembre'
];

/** Minuscules sans accents, pour une recherche tolérante */
function normaliser(texte: string): string {
    return texte.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().trim();
}

@Component({
    imports: [CommonModule, RouterLink, ChoixCategorieComponent],
    selector: 'app-categorie-detail-page',
    styleUrl: './categorieDetail.pages.scss',
    templateUrl: './categorieDetail.pages.html',
})
export class CategorieDetailPages {

    /** Paramètre de route :id */
    id = input.required<string>();

    categories = signal<Categorie[]>([]);
    transactions = signal<Transaction[]>([]);

    annee = signal(new Date().getFullYear());
    /** null = toute la période */
    mois = signal<number | null>(new Date().getMonth() + 1);
    recherche = signal('');

    isLoading = signal(false);
    errorMessage = signal<string | null>(null);

    categorieId = computed(() => Number(this.id()));
    categorie = computed(() => this.categories().find(c => c.id === this.categorieId()) ?? null);
    /** Catégories vers lesquelles déplacer une transaction (même sens) */
    categoriesDuSens = computed(() => {
        const categorie = this.categorie();
        return categorie ? this.categories().filter(c => c.type === categorie.type) : [];
    });

    transactionsFiltrees = computed(() => {
        const recherche = normaliser(this.recherche());
        if (!recherche) {
            return this.transactions();
        }
        return this.transactions().filter(t => {
            // le montant est cherchable en « 3.5 », « 3.50 » ou « 3,50 »
            const montant = Math.abs(t.montant).toFixed(2);
            const texte = `${t.libelle} ${t.note ?? ''} ${Math.abs(t.montant)} ${montant} ${montant.replace('.', ',')}`;
            return normaliser(texte).includes(recherche);
        });
    });
    total = computed(() => this.transactionsFiltrees().reduce((somme, t) => somme + t.montant, 0));
    periode = computed(() => {
        const mois = this.mois();
        return mois === null ? 'Toute la période' : `${MOIS[mois - 1]} ${this.annee()}`;
    });
    /** Valeur pour <input type="month"> (AAAA-MM) */
    valeurMois = computed(() => {
        const mois = this.mois();
        return mois === null ? '' : `${this.annee()}-${String(mois).padStart(2, '0')}`;
    });

    constructor(
        private categorieService: CategorieService,
        private transactionService: TransactionService,
        private rangementService: RangementService,
    ) {
        this.categorieService.getAllCategories().subscribe(categories => this.categories.set(categories));
        // Recharge à chaque changement de catégorie (navigation d'une catégorie à l'autre)
        effect(() => {
            this.categorieId();
            untracked(() => this.charger());
        });
    }

    charger(): void {
        const id = this.categorieId();
        const mois = this.mois();
        this.isLoading.set(true);
        this.errorMessage.set(null);

        this.transactionService.getTransactionsByCategorie(id, mois === null ? null : this.annee(), mois).subscribe({
            next: (transactions) => {
                this.transactions.set(transactions);
                this.isLoading.set(false);
            },
            error: (err) => {
                this.isLoading.set(false);
                this.errorMessage.set('Erreur lors du chargement des transactions.');
                console.error(err);
            },
        });
    }

    moisPrecedent(): void {
        const mois = this.mois() ?? new Date().getMonth() + 1;
        if (mois === 1) {
            this.annee.update(annee => annee - 1);
            this.mois.set(12);
        } else {
            this.mois.set(mois - 1);
        }
        this.charger();
    }

    moisSuivant(): void {
        const mois = this.mois() ?? new Date().getMonth() + 1;
        if (mois === 12) {
            this.annee.update(annee => annee + 1);
            this.mois.set(1);
        } else {
            this.mois.set(mois + 1);
        }
        this.charger();
    }

    onChoisirMois(valeur: string): void {
        if (!valeur) {
            return;
        }
        const [annee, mois] = valeur.split('-').map(Number);
        this.annee.set(annee);
        this.mois.set(mois);
        this.charger();
    }

    moisActuel(): void {
        this.annee.set(new Date().getFullYear());
        this.mois.set(new Date().getMonth() + 1);
        this.charger();
    }

    toutePeriode(): void {
        this.mois.set(null);
        this.charger();
    }

    /** Déplace une transaction dans une autre catégorie (null = la remettre à ranger) */
    onChangerCategorie(transaction: Transaction, categorieId: number | null): void {
        if (categorieId === this.categorieId()) {
            return;
        }
        this.errorMessage.set(null);

        this.rangementService.ranger([{ transactionId: transaction.id, categorieId }]).subscribe({
            next: () => this.transactions.update(transactions => transactions.filter(t => t.id !== transaction.id)),
            error: (err) => {
                this.errorMessage.set('Erreur lors du changement de catégorie.');
                console.error(err);
            },
        });
    }

    onModifierNote(transaction: Transaction, note: string): void {
        if (note.trim() === (transaction.note ?? '')) {
            return;
        }
        this.rangementService.ranger([{ transactionId: transaction.id, categorieId: this.categorieId(), note }]).subscribe({
            next: () => this.transactions.update(transactions => transactions.map(t =>
                t.id === transaction.id ? { ...t, note: note.trim() || null } : t)),
            error: (err) => {
                this.errorMessage.set("Erreur lors de l'enregistrement de la note.");
                console.error(err);
            },
        });
    }
}