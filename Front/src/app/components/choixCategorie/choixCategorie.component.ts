import { Component, ElementRef, HostListener, computed, input, model, signal } from '@angular/core';

/**
 * Menu déroulant de choix d'une catégorie, dans l'ordre des catégories
 * Utilisation : <app-choix-categorie [categories]="..." [(valeur)]="..." />
 */
@Component({
    standalone: true,
    selector: 'app-choix-categorie',
    templateUrl: './choixCategorie.component.html',
    styleUrl: './choixCategorie.component.scss',
})
export class ChoixCategorieComponent {

    categories = input.required<Categorie[]>();
    valeur = model<number | null>(null);
    placeholder = input('Choisir une catégorie');
    /** Libellé de l'option « sans catégorie » (pas d'option si null) */
    optionVide = input<string | null>(null);

    ouvert = signal(false);
    selection = computed(() => this.categories().find(c => c.id === this.valeur()) ?? null);

    constructor(private hote: ElementRef<HTMLElement>) { }

    basculer(): void {
        this.ouvert.update(ouvert => !ouvert);
    }

    choisir(id: number | null): void {
        this.valeur.set(id);
        this.ouvert.set(false);
    }

    @HostListener('document:click', ['$event'])
    onClicDocument(event: MouseEvent): void {
        if (!this.hote.nativeElement.contains(event.target as Node)) {
            this.ouvert.set(false);
        }
    }

    @HostListener('keydown.escape')
    onEchap(): void {
        this.ouvert.set(false);
    }
}