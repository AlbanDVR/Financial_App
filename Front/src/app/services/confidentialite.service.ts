import { Injectable, signal } from '@angular/core';

const CLE = 'finance.masquerMontants';

/**
 * Mode discret : masque les montants à l'écran (partage d'écran, démo...).
 * Le choix est retenu dans le navigateur.
 */
@Injectable({ providedIn: 'root' })
export class ConfidentialiteService {
    masquer = signal(this.lire());

    basculer(): void {
        this.masquer.update(masquer => !masquer);
        try {
            localStorage.setItem(CLE, String(this.masquer()));
        } catch {
            // stockage indisponible (navigation privée...) : le choix vaut pour la session
        }
    }

    private lire(): boolean {
        try {
            return localStorage.getItem(CLE) === 'true';
        } catch {
            return false;
        }
    }
}
