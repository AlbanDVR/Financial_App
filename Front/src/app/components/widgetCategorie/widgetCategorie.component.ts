import { Component, ElementRef, computed, effect, input, output, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

@Component({
    standalone: true,
    imports: [CommonModule, FormsModule, RouterLink],
    selector: 'app-widget-categorie',
    templateUrl: './widgetCategorie.component.html',
    styleUrl: './widgetCategorie.component.scss',
})
export class WidgetCategorieComponent {

    categorie = input.required<Categorie>();
    /** Montant du mois en cours, en valeur absolue (dépensé ou reçu) */
    montantMois = input<number>(0);

    supprimer = output<number>();
    modifierBudget = output<{ id: number; budgetMensuel: number | null }>();
    renommer = output<{ id: number; nom: string }>();

    isEditingBudget = signal(false);
    budgetEdition: number | null = null;
    budgetInput = viewChild<ElementRef<HTMLInputElement>>('budgetInput');

    isEditingNom = signal(false);
    nomEdition = '';
    nomInput = viewChild<ElementRef<HTMLInputElement>>('nomInput');

    estDepense = computed(() => this.categorie().type === 'DEPENSE');
    /** Part du budget consommée (null s'il n'y a pas de budget) */
    ratio = computed(() => {
        const budget = this.categorie().budgetMensuel;
        return this.estDepense() && budget ? this.montantMois() / budget : null;
    });
    depasse = computed(() => (this.ratio() ?? 0) > 1);
    /** Longueur de l'arc de la jauge, sur 100 */
    arc = computed(() => Math.min(100, (this.ratio() ?? 0) * 100));

    constructor() {
        effect(() => this.budgetInput()?.nativeElement.focus());
        effect(() => this.nomInput()?.nativeElement.select());
    }

    onSupprimer(): void {
        this.supprimer.emit(this.categorie().id);
    }

    onEditerNom(): void {
        this.nomEdition = this.categorie().nom;
        this.isEditingNom.set(true);
    }

    onValiderNom(): void {
        if (!this.isEditingNom()) {
            return;
        }
        this.isEditingNom.set(false);

        const nom = this.nomEdition.trim();
        if (nom && nom !== this.categorie().nom) {
            this.renommer.emit({ id: this.categorie().id, nom });
        }
    }

    onAnnulerNom(): void {
        this.isEditingNom.set(false);
    }

    onEditerBudget(): void {
        this.budgetEdition = this.categorie().budgetMensuel;
        this.isEditingBudget.set(true);
    }

    onValiderBudget(): void {
        if (!this.isEditingBudget()) {
            return;
        }
        this.isEditingBudget.set(false);

        const budget = this.budgetEdition ?? null;
        if (budget !== null && budget < 0) {
            return;
        }
        if (budget !== this.categorie().budgetMensuel) {
            this.modifierBudget.emit({ id: this.categorie().id, budgetMensuel: budget });
        }
    }

    onAnnulerBudget(): void {
        this.isEditingBudget.set(false);
    }
}