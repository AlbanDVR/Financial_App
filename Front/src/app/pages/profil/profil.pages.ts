import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { THEMES, ThemeService } from '../../services/theme.service';

@Component({
    imports: [FormsModule],
    selector: 'app-profil-page',
    styleUrl: './profil.pages.scss',
    templateUrl: './profil.pages.html',
})
export class ProfilPages {
    username = '';
    motDePasseActuel = '';
    nouveauMotDePasse = '';
    confirmation = '';

    isSaving = signal(false);
    errorMessage = signal<string | null>(null);
    infoMessage = signal<string | null>(null);

    readonly themes = THEMES;

    constructor(public authService: AuthService, public themeService: ThemeService) {
        this.username = authService.utilisateur()?.username ?? '';
    }

    onEnregistrer(): void {
        this.errorMessage.set(null);
        this.infoMessage.set(null);

        if (!this.motDePasseActuel) {
            this.errorMessage.set('Le mot de passe actuel est obligatoire.');
            return;
        }
        if (this.nouveauMotDePasse !== this.confirmation) {
            this.errorMessage.set('Les deux nouveaux mots de passe ne correspondent pas.');
            return;
        }

        this.isSaving.set(true);
        this.authService.modifierProfil({
            username: this.username.trim(),
            motDePasseActuel: this.motDePasseActuel,
            nouveauMotDePasse: this.nouveauMotDePasse || undefined,
        }).subscribe({
            next: utilisateur => {
                this.isSaving.set(false);
                this.username = utilisateur.username;
                this.motDePasseActuel = '';
                this.nouveauMotDePasse = '';
                this.confirmation = '';
                this.infoMessage.set('Profil mis à jour.');
            },
            error: err => {
                this.isSaving.set(false);
                this.errorMessage.set(err?.error?.message ?? 'Erreur lors de la mise à jour du profil.');
                console.error(err);
            },
        });
    }
}
