import { Injectable, signal } from '@angular/core';

const CLE = 'finance.theme';

export interface Theme {
    id: string;
    nom: string;
    description: string;
    sombre: boolean;
    /** Couleurs de l'aperçu : fond, surface, principale (reprises de styles.scss) */
    apercu: [string, string, string];
}

export const THEMES: Theme[] = [
    { id: 'foret', nom: 'Forêt', description: 'Sobre, vert bancaire', sombre: false, apercu: ['#f4f4f4', '#ffffff', '#2f6f4f'] },
    { id: 'ocean', nom: 'Océan', description: 'Calme et pro, bleu', sombre: false, apercu: ['#f5f8fc', '#ffffff', '#2563eb'] },
    { id: 'nuit', nom: 'Nuit', description: 'Sombre, vert menthe', sombre: true, apercu: ['#1a1d23', '#23272f', '#34d399'] },
    { id: 'minuit', nom: 'Minuit violet', description: 'Sombre façon fintech', sombre: true, apercu: ['#14121f', '#1e1b2e', '#a78bfa'] },
    { id: 'sable', nom: 'Sable', description: 'Chaleureux, crème et terracotta', sombre: false, apercu: ['#f7f3ec', '#fffdf8', '#a9512d'] },
    { id: 'graphite', nom: 'Graphite', description: 'Minimaliste noir et blanc', sombre: false, apercu: ['#fafafa', '#ffffff', '#111111'] },
    { id: 'lavande', nom: 'Lavande', description: 'Pastel et doux', sombre: false, apercu: ['#f6f4fb', '#ffffff', '#6d5bb8'] },
    { id: 'corail', nom: 'Corail', description: 'Dynamique et coloré', sombre: false, apercu: ['#fdf7f5', '#ffffff', '#c4412d'] },
    { id: 'ardoise', nom: 'Ardoise', description: 'Sombre bleuté, cyan', sombre: true, apercu: ['#0f172a', '#1e293b', '#22d3ee'] },
    { id: 'contraste', nom: 'Contraste élevé', description: 'Lisibilité maximale', sombre: false, apercu: ['#ffffff', '#ffffff', '#0040dd'] },
];

/**
 * Thème de l'application : posé sur <html data-theme="..."> et retenu dans le navigateur
 * (index.html l'applique déjà avant le démarrage d'Angular pour éviter un flash de couleurs)
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {
    theme = signal(this.lire());

    constructor() {
        this.appliquer(this.theme());
    }

    choisir(id: string): void {
        if (!THEMES.some(t => t.id === id)) {
            return;
        }
        this.theme.set(id);
        this.appliquer(id);
        try {
            localStorage.setItem(CLE, id);
        } catch {
            // stockage indisponible : le choix vaut pour la session
        }
    }

    private appliquer(id: string): void {
        document.documentElement.dataset['theme'] = id;
    }

    private lire(): string {
        try {
            const id = localStorage.getItem(CLE);
            return THEMES.some(t => t.id === id) ? id! : 'foret';
        } catch {
            return 'foret';
        }
    }
}
