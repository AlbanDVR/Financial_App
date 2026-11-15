import { Component, DestroyRef, ElementRef, afterNextRender, computed, input, output, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';

const MOIS_COURTS = ['janv.', 'févr.', 'mars', 'avr.', 'mai', 'juin', 'juil.', 'août', 'sept.', 'oct.', 'nov.', 'déc.'];
const MOIS_LONGS = ['janvier', 'février', 'mars', 'avril', 'mai', 'juin', 'juillet', 'août', 'septembre', 'octobre', 'novembre', 'décembre'];

/** Hauteur fixe du dessin ; la largeur suit celle de la carte (le texte garde sa taille) */
const HAUTEUR = 240;
const MARGE = { haut: 12, droite: 8, bas: 26, gauche: 52 };
const ECART_BARRES = 2;

interface Colonne {
    mois: MoisResume;
    libelle: string;
    x: number;
    largeurColonne: number;
    recette: { x: number; y: number; hauteur: number; largeur: number; chemin: string };
    depense: { x: number; y: number; hauteur: number; largeur: number; chemin: string };
}

/**
 * Barres groupées recettes / dépenses par mois, avec infobulle au survol ou au clavier
 * Clic sur un mois : émet ce mois (pour l'afficher dans le dashboard)
 */
@Component({
    standalone: true,
    imports: [CurrencyPipe],
    selector: 'app-graphique-recettes-depenses',
    templateUrl: './graphiqueRecettesDepenses.component.html',
    styleUrl: './graphiqueRecettesDepenses.component.scss',
})
export class GraphiqueRecettesDepensesComponent {

    evolution = input.required<MoisResume[]>();
    /** Mois actuellement affiché dans le dashboard (mis en avant) */
    moisSelectionne = input<{ annee: number; mois: number } | null>(null);
    choisirMois = output<{ annee: number; mois: number }>();

    largeur = signal(640);
    readonly hauteur = HAUTEUR;
    readonly marge = MARGE;

    survole = signal<number | null>(null);
    vueTableau = signal(false);

    /** On ne garde pas les mois vides en tête (avant le premier relevé importé) */
    mois = computed(() => {
        const liste = this.evolution();
        const premier = liste.findIndex(m => m.recettes > 0 || m.depenses > 0);
        return premier === -1 ? liste.slice(-1) : liste.slice(premier);
    });

    /** Pas rond entre deux graduations (environ 4 intervalles) */
    private pas = computed(() => {
        const max = Math.max(0, ...this.mois().flatMap(m => [m.recettes, m.depenses]));
        return max === 0 ? 100 : pasRond(max / 4);
    });

    private maximum = computed(() => {
        const max = Math.max(0, ...this.mois().flatMap(m => [m.recettes, m.depenses]));
        return Math.max(1, Math.ceil(max / this.pas())) * this.pas();
    });

    graduations = computed(() => {
        const nb = Math.round(this.maximum() / this.pas());
        return Array.from({ length: nb + 1 }, (_, i) => i * this.pas()).map(valeur => ({ valeur, y: this.y(valeur) }));
    });

    constructor(element: ElementRef<HTMLElement>, destroyRef: DestroyRef) {
        afterNextRender(() => {
            const observateur = new ResizeObserver(entrees => {
                const largeur = Math.round(entrees[0].contentRect.width);
                if (largeur > 0) {
                    this.largeur.set(largeur);
                }
            });
            observateur.observe(element.nativeElement);
            destroyRef.onDestroy(() => observateur.disconnect());
        });
    }

    colonnes = computed<Colonne[]>(() => {
        const mois = this.mois();
        const largeurUtile = this.largeur() - MARGE.gauche - MARGE.droite;
        const largeurColonne = largeurUtile / Math.max(mois.length, 1);
        // Barres fines : au plus 22px chacune, le reste en respiration entre les mois
        const largeurBarre = Math.min(22, (largeurColonne * 0.6 - ECART_BARRES) / 2);
        return mois.map((m, i) => {
            const centre = MARGE.gauche + largeurColonne * (i + 0.5);
            const xRecette = centre - ECART_BARRES / 2 - largeurBarre;
            const xDepense = centre + ECART_BARRES / 2;
            return {
                mois: m,
                libelle: MOIS_COURTS[m.mois - 1],
                x: MARGE.gauche + largeurColonne * i,
                largeurColonne,
                recette: this.barre(xRecette, largeurBarre, m.recettes),
                depense: this.barre(xDepense, largeurBarre, m.depenses),
            };
        });
    });

    infobulle = computed(() => {
        const index = this.survole();
        const colonne = index === null ? null : this.colonnes()[index];
        if (!colonne) {
            return null;
        }
        // Infobulle à droite de la colonne, ou à gauche si on est près du bord
        const largeur = this.largeur();
        const aDroite = colonne.x + colonne.largeurColonne / 2 < largeur * 0.6;
        const pourcentage = ((aDroite ? colonne.x + colonne.largeurColonne : colonne.x) / largeur) * 100;
        return {
            titre: `${MOIS_LONGS[colonne.mois.mois - 1]} ${colonne.mois.annee}`,
            mois: colonne.mois,
            solde: colonne.mois.recettes - colonne.mois.depenses,
            gauche: aDroite ? `${pourcentage}%` : null,
            droite: aDroite ? null : `${100 - pourcentage}%`,
        };
    });

    estSelectionne(m: MoisResume): boolean {
        const choisi = this.moisSelectionne();
        return !!choisi && choisi.annee === m.annee && choisi.mois === m.mois;
    }

    nomMois(m: MoisResume): string {
        return `${MOIS_LONGS[m.mois - 1]} ${m.annee}`;
    }

    libelleAxe(valeur: number): string {
        return valeur >= 1000 ? `${(valeur / 1000).toLocaleString('fr-FR', { maximumFractionDigits: 1 })} k€` : `${valeur} €`;
    }

    private y(valeur: number): number {
        const hauteurUtile = HAUTEUR - MARGE.haut - MARGE.bas;
        return MARGE.haut + hauteurUtile * (1 - valeur / this.maximum());
    }

    /** Barre ancrée sur l'axe, coins supérieurs arrondis (4px) */
    private barre(x: number, largeur: number, valeur: number) {
        const base = this.y(0);
        const haut = this.y(valeur);
        const hauteur = base - haut;
        const r = Math.min(4, largeur / 2, hauteur);
        const chemin = hauteur <= 0 ? '' :
            `M${x},${base} V${haut + r} Q${x},${haut} ${x + r},${haut} H${x + largeur - r} Q${x + largeur},${haut} ${x + largeur},${haut + r} V${base} Z`;
        return { x, y: haut, hauteur, largeur, chemin };
    }
}

/** Pas « rond » juste au-dessus : 647 -> 1 000, 280 -> 500, 120 -> 200 */
function pasRond(valeur: number): number {
    const puissance = Math.pow(10, Math.floor(Math.log10(valeur)));
    return [1, 2, 5, 10].find(p => p * puissance >= valeur)! * puissance;
}
