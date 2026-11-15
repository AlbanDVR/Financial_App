import { Component, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { BilanService } from '../../services/bilan.service';

const MOIS = [
    'janvier', 'février', 'mars', 'avril', 'mai', 'juin',
    'juillet', 'août', 'septembre', 'octobre', 'novembre', 'décembre'
];

/** Historique des bilans mensuels, du plus récent au plus ancien */
@Component({
    imports: [CurrencyPipe, RouterLink],
    selector: 'app-bilans-page',
    styleUrl: './bilans.pages.scss',
    templateUrl: './bilans.pages.html',
})
export class BilansPages {

    bilans = signal<Bilan[]>([]);
    isLoading = signal(false);
    errorMessage = signal<string | null>(null);

    constructor(private bilanService: BilanService) {
        this.isLoading.set(true);
        this.bilanService.getAll().subscribe({
            next: bilans => {
                this.bilans.set(bilans);
                this.isLoading.set(false);
            },
            error: err => {
                this.isLoading.set(false);
                this.errorMessage.set('Erreur lors du chargement des bilans.');
                console.error(err);
            },
        });
    }

    titre(bilan: Bilan): string {
        return `${MOIS[bilan.mois - 1]} ${bilan.annee}`;
    }

    economies(bilan: Bilan): number {
        return bilan.recettes - bilan.depenses;
    }
}
