import { Component, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TransactionService } from '../../services/transaction.service';
import { CompteService } from '../../services/compte.service';
import { CategorieService } from '../../services/categorie.service';
import { WidgetTransactionComponent } from '../../components/widgetTransaction/widgetTransaction.component';

const MOIS = [
    'Janvier', 'Février', 'Mars', 'Avril', 'Mai', 'Juin',
    'Juillet', 'Août', 'Septembre', 'Octobre', 'Novembre', 'Décembre'
];

@Component({
    imports: [WidgetTransactionComponent, FormsModule],
    selector: 'app-compte-page',
    styleUrl: './transactions.pages.scss',
    templateUrl: './transactions.pages.html',
})
export class TransactionsPages {

    allTransactions = signal<Transaction[]>([]);

    isLoading = signal(false);
    errorMessage = signal<string | null>(null);

    availableYears = signal<number[]>([]);
    availableMonths = signal<number[]>([]);
    availableDays = signal<number[]>([]);

    selectedYear = signal<number | null>(null);
    selectedMonth = signal<number | null>(null);
    selectedDay = signal<number | null>(null);

    moisNoms = MOIS;

    /** Formulaire d'ajout d'une transaction à la main */
    formulaireOuvert = signal(false);
    isSaving = signal(false);
    erreurAjout = signal<string | null>(null);
    comptes = signal<Compte[]>([]);
    categories = signal<Categorie[]>([]);
    nouvelle = this.formulaireVide();
    /** Catégories du même sens que la transaction saisie */
    categoriesDuSens = computed(() => this.categories().filter(c => c.type === this.sensSaisi()));
    private sensSaisi = signal<TypeCategorie>('DEPENSE');

    constructor(
        private transactionService: TransactionService,
        private compteService: CompteService,
        private categorieService: CategorieService,
    ) {
        this.getAllTransactions();
        this.transactionService.getAvailableYears().subscribe(years => this.availableYears.set(years));
    }

    ouvrirFormulaire(): void {
        this.nouvelle = this.formulaireVide();
        this.sensSaisi.set('DEPENSE');
        this.erreurAjout.set(null);
        this.formulaireOuvert.set(true);
        // Comptes bancaires (le compte « Espèces » est proposé à part) et catégories pour les listes
        this.compteService.getAllCompte().subscribe(comptes =>
            this.comptes.set(comptes.filter(c => !(c.banque === 'Espèces' && c.nom === 'Espèces'))));
        this.categorieService.getAllCategories().subscribe(categories => this.categories.set(categories));
    }

    onChangerSens(sens: TypeCategorie): void {
        this.nouvelle.sens = sens;
        this.nouvelle.categorieId = null;
        this.sensSaisi.set(sens);
    }

    onAjouter(): void {
        const montant = Number(this.nouvelle.montant);
        if (!this.nouvelle.date || !this.nouvelle.libelle.trim() || !montant || montant <= 0) {
            this.erreurAjout.set('Renseigne la date, le libellé et un montant positif.');
            return;
        }
        this.isSaving.set(true);
        this.erreurAjout.set(null);
        this.transactionService.creer({
            date: this.nouvelle.date,
            libelle: this.nouvelle.libelle.trim(),
            montant: this.nouvelle.sens === 'DEPENSE' ? -montant : montant,
            compteId: this.nouvelle.compteId,
            categorieId: this.nouvelle.categorieId,
            black: this.nouvelle.black,
            note: this.nouvelle.note.trim() || null,
        }).subscribe({
            next: () => {
                this.isSaving.set(false);
                this.formulaireOuvert.set(false);
                this.transactionService.getAvailableYears().subscribe(years => this.availableYears.set(years));
                this.recharger();
            },
            error: (err) => {
                this.isSaving.set(false);
                this.erreurAjout.set(err?.error?.message ?? "Erreur lors de l'ajout de la transaction.");
                console.error(err);
            },
        });
    }

    onChangerBlack(transaction: Transaction, black: boolean): void {
        this.errorMessage.set(null);
        this.remplacerBlack(transaction.id, black);
        this.transactionService.modifierBlack(transaction.id, black).subscribe({
            error: (err) => {
                this.errorMessage.set('Erreur lors de la modification.');
                this.remplacerBlack(transaction.id, !black);
                console.error(err);
            },
        });
    }

    private remplacerBlack(id: number, black: boolean): void {
        this.allTransactions.update(liste => liste.map(t => t.id === id ? { ...t, black } : t));
    }

    onSupprimer(transaction: Transaction): void {
        if (!confirm(`Supprimer la transaction « ${transaction.libelle} » ?`)) {
            return;
        }
        this.transactionService.supprimer(transaction.id).subscribe({
            next: () => this.allTransactions.update(liste => liste.filter(t => t.id !== transaction.id)),
            error: (err) => {
                this.errorMessage.set(err?.error?.message ?? 'Erreur lors de la suppression.');
                console.error(err);
            },
        });
    }

    /** Recharge la liste avec les filtres actuels */
    private recharger(): void {
        const jour = this.selectedDay();
        const mois = this.selectedMonth();
        const annee = this.selectedYear();
        if (jour !== null) {
            this.onDayChange(jour);
        } else if (mois !== null) {
            this.onMonthChange(mois);
        } else if (annee !== null) {
            this.onYearChange(annee);
        } else {
            this.getAllTransactions();
        }
    }

    private formulaireVide() {
        const aujourdhui = new Date();
        const date = `${aujourdhui.getFullYear()}-${String(aujourdhui.getMonth() + 1).padStart(2, '0')}-${String(aujourdhui.getDate()).padStart(2, '0')}`;
        return {
            date,
            sens: 'DEPENSE' as TypeCategorie,
            montant: null as number | null,
            libelle: '',
            compteId: null as number | null,
            categorieId: null as number | null,
            black: false,
            note: '',
        };
    }

    getAllTransactions(): void {
        this.isLoading.set(true);
        this.errorMessage.set(null);

        this.transactionService.getAllTransaction().subscribe((transactions: Transaction[]) => {
            this.allTransactions.set(transactions);
            this.isLoading.set(false);
        });
    }

    onYearChange(year: number | null): void {
        this.selectedYear.set(year);
        this.selectedMonth.set(null);
        this.selectedDay.set(null);
        this.availableMonths.set([]);
        this.availableDays.set([]);

        if (year === null) {
            this.getAllTransactions();
            return;
        }

        this.isLoading.set(true);
        this.transactionService.getAvailableMonths(year).subscribe(months => 
            this.availableMonths.set(months)
        );
        this.transactionService.getAllTransactionsByYear(year).subscribe(transactions => {
            this.allTransactions.set(transactions);
            this.isLoading.set(false);
        });
    }

    onMonthChange(month: number | null): void {
        this.selectedMonth.set(month);
        this.selectedDay.set(null);
        this.availableDays.set([]);

        const year = this.selectedYear();
        if (year === null) {
            return;
        }

        if (month === null) {
            this.onYearChange(year);
            return;
        }

        this.isLoading.set(true);
        this.transactionService.getAvailableDays(year, month).subscribe(days => this.availableDays.set(days));
        this.transactionService.getAllTransactionsByYearAndMonth(year, month).subscribe(transactions => {
            this.allTransactions.set(transactions);
            this.isLoading.set(false);
        });
    }

    onDayChange(day: number | null): void {
        this.selectedDay.set(day);

        const year = this.selectedYear();
        const month = this.selectedMonth();
        if (year === null || month === null) {
            return;
        }

        if (day === null) {
            this.onMonthChange(month);
            return;
        }

        const date = `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;

        this.isLoading.set(true);
        this.transactionService.getAllTransactionsByDate(date).subscribe(transactions => {
            this.allTransactions.set(transactions);
            this.isLoading.set(false);
        });
    }

    resetFilters(): void {
        this.selectedYear.set(null);
        this.selectedMonth.set(null);
        this.selectedDay.set(null);
        this.availableMonths.set([]);
        this.availableDays.set([]);
        this.getAllTransactions();
    }
    
    trackById(id: number, transaction: Transaction): number {
        return transaction.id
    }
}