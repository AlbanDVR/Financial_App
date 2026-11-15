import { Component, computed, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { BilanService } from '../../services/bilan.service';
import { DashboardService } from '../../services/dashboard.service';
import { GraphiqueRecettesDepensesComponent } from '../../components/graphiqueRecettesDepenses/graphiqueRecettesDepenses.component';

const MOIS = [
    'janvier', 'février', 'mars', 'avril', 'mai', 'juin',
    'juillet', 'août', 'septembre', 'octobre', 'novembre', 'décembre'
];

/** Variation d'un montant par rapport au mois précédent */
interface Variation {
    ecart: number;
    hausse: boolean;
    /** true si la variation est une bonne nouvelle (recettes en hausse, dépenses en baisse) */
    favorable: boolean;
}

@Component({
    imports: [CurrencyPipe, DatePipe, RouterLink, FormsModule, GraphiqueRecettesDepensesComponent],
    selector: 'app-dashboard-page',
    styleUrl: './dashboard.pages.scss',
    templateUrl: './dashboard.pages.html',
    standalone: true
})
export class DashboardPages {

    annee = signal(new Date().getFullYear());
    mois = signal(new Date().getMonth() + 1);

    resume = signal<ResumeDashboard | null>(null);
    isLoading = signal(false);
    errorMessage = signal<string | null>(null);

    titreMois = computed(() => `${MOIS[this.mois() - 1]} ${this.annee()}`);
    moisPrecedentNom = computed(() => MOIS[(this.mois() + 10) % 12]);
    estMoisActuel = computed(() =>
        this.annee() === new Date().getFullYear() && this.mois() === new Date().getMonth() + 1);
    moisSelectionne = computed(() => ({ annee: this.annee(), mois: this.mois() }));

    soldeDuMois = computed(() => {
        const r = this.resume();
        return r ? r.recettes - r.depenses : 0;
    });
    /** Part des recettes mise de côté (null si aucune recette) */
    tauxEpargne = computed(() => {
        const r = this.resume();
        return r && r.recettes > 0 ? Math.round((this.soldeDuMois() / r.recettes) * 100) : null;
    });

    variationRecettes = computed(() => {
        const r = this.resume();
        return r ? this.variation(r.recettes, r.recettesMoisPrecedent, true) : null;
    });
    variationDepenses = computed(() => {
        const r = this.resume();
        return r ? this.variation(r.depenses, r.depensesMoisPrecedent, false) : null;
    });

    /** Plus grosse valeur des barres de catégories (dépense ou budget), pour l'échelle commune */
    maxCategorie = computed(() => {
        const r = this.resume();
        if (!r) {
            return 1;
        }
        return Math.max(1, r.depensesNonRangees,
            ...r.depensesParCategorie.flatMap(c => [c.montant, c.budget ?? 0]));
    });

    /** Bilan écrit du mois affiché */
    texteBilan = '';
    bilanModifie = signal(false);
    isSavingBilan = signal(false);
    private bilan = signal<Bilan | null>(null);
    private erreurBilan = signal<string | null>(null);
    etatBilan = computed(() => {
        if (this.erreurBilan()) {
            return this.erreurBilan();
        }
        if (this.bilanModifie()) {
            return 'Modifications non enregistrées';
        }
        const date = this.bilan()?.dateModification;
        return date ? `Enregistré le ${new Date(date).toLocaleDateString('fr-FR')} à ${new Date(date).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })}` : null;
    });

    constructor(private dashboardService: DashboardService, private bilanService: BilanService, route: ActivatedRoute) {
        // Mois demandé dans l'adresse (ex : depuis la page Bilans), sinon le mois actuel
        const annee = Number(route.snapshot.queryParamMap.get('annee'));
        const mois = Number(route.snapshot.queryParamMap.get('mois'));
        if (annee >= 1900 && mois >= 1 && mois <= 12) {
            this.annee.set(annee);
            this.mois.set(mois);
        }
        this.charger();
    }

    onEnregistrerBilan(): void {
        this.isSavingBilan.set(true);
        this.erreurBilan.set(null);
        this.bilanService.enregistrer(this.annee(), this.mois(), this.texteBilan).subscribe({
            next: bilan => {
                this.bilan.set(bilan);
                this.texteBilan = bilan.texte ?? '';
                this.bilanModifie.set(false);
                this.isSavingBilan.set(false);
            },
            error: err => {
                this.isSavingBilan.set(false);
                this.erreurBilan.set(err?.error?.message ?? "Erreur lors de l'enregistrement du bilan.");
                console.error(err);
            },
        });
    }

    private chargerBilan(): void {
        this.bilan.set(null);
        this.texteBilan = '';
        this.bilanModifie.set(false);
        this.erreurBilan.set(null);
        const annee = this.annee();
        const mois = this.mois();
        this.bilanService.get(annee, mois).subscribe({
            next: bilan => {
                // ignore une réponse arrivée après un changement de mois
                if (bilan.annee === this.annee() && bilan.mois === this.mois()) {
                    this.bilan.set(bilan);
                    this.texteBilan = bilan.texte ?? '';
                }
            },
            error: err => console.error(err),
        });
    }

    charger(): void {
        this.chargerBilan();
        this.isLoading.set(true);
        this.errorMessage.set(null);
        this.dashboardService.getResume(this.annee(), this.mois()).subscribe({
            next: resume => {
                this.resume.set(resume);
                this.isLoading.set(false);
            },
            error: err => {
                this.isLoading.set(false);
                this.errorMessage.set('Erreur lors du chargement du tableau de bord.');
                console.error(err);
            },
        });
    }

    changerMois(decalage: number): void {
        const date = new Date(this.annee(), this.mois() - 1 + decalage, 1);
        this.allerA(date.getFullYear(), date.getMonth() + 1);
    }

    moisActuel(): void {
        this.allerA(new Date().getFullYear(), new Date().getMonth() + 1);
    }

    allerA(annee: number, mois: number): void {
        if (this.bilanModifie() && !confirm('Le bilan du mois n\'est pas enregistré. Changer de mois quand même ?')) {
            return;
        }
        this.bilanModifie.set(false);
        this.annee.set(annee);
        this.mois.set(mois);
        this.charger();
    }

    /** Largeur d'une barre de catégorie, en % de la plus grande valeur */
    largeur(montant: number): number {
        return Math.min(100, (montant / this.maxCategorie()) * 100);
    }

    depassement(categorie: CategorieResume): number {
        return categorie.budget === null ? 0 : categorie.montant - categorie.budget;
    }

    /** Nom du compte sans le numéro (« Livret A n° 0008… » -> « Livret A ») */
    nomCourt(nom: string): string {
        return nom.split(/\s+n°/)[0];
    }

    numero(nom: string): string | null {
        const numero = nom.match(/n°\s*(\S+)/)?.[1];
        return numero ? '•••' + numero.slice(-4) : null;
    }

    private variation(actuel: number, precedent: number, hausseFavorable: boolean): Variation | null {
        if (precedent === 0) {
            return null;
        }
        const ecart = actuel - precedent;
        return { ecart: Math.abs(ecart), hausse: ecart > 0, favorable: (ecart > 0) === hausseFavorable };
    }
}
