import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AdminService } from '../../services/admin.service';
import { AuthService } from '../../services/auth.service';

@Component({
    imports: [FormsModule],
    selector: 'app-admin-page',
    styleUrl: './admin.pages.scss',
    templateUrl: './admin.pages.html',
})
export class AdminPages {
    utilisateurs = signal<Utilisateur[]>([]);
    isLoading = signal(false);
    errorMessage = signal<string | null>(null);
    infoMessage = signal<string | null>(null);

    nouveauUsername = '';
    nouveauPassword = '';
    nouveauRole: Role = 'USER';

    constructor(private adminService: AdminService, public authService: AuthService) {
        this.charger();
    }

    charger(): void {
        this.isLoading.set(true);
        this.adminService.getAllUtilisateurs().subscribe({
            next: utilisateurs => {
                this.utilisateurs.set(utilisateurs);
                this.isLoading.set(false);
            },
            error: err => this.erreur(err, 'Erreur lors du chargement des utilisateurs.'),
        });
    }

    onCreer(): void {
        if (!this.nouveauUsername.trim() || !this.nouveauPassword) {
            return;
        }
        this.reset();
        this.adminService.creer(this.nouveauUsername.trim(), this.nouveauPassword, this.nouveauRole).subscribe({
            next: utilisateur => {
                this.utilisateurs.update(liste => [...liste, utilisateur]);
                this.nouveauUsername = '';
                this.nouveauPassword = '';
                this.nouveauRole = 'USER';
                this.infoMessage.set(`Utilisateur « ${utilisateur.username} » créé.`);
            },
            error: err => this.erreur(err, "Erreur lors de la création de l'utilisateur."),
        });
    }

    onChangerRole(utilisateur: Utilisateur, role: Role): void {
        this.reset();
        this.adminService.modifier(utilisateur.id, { role }).subscribe({
            next: modifie => {
                this.remplacer(modifie);
                if (modifie.id === this.authService.utilisateur()?.id) {
                    this.authService.utilisateur.set(modifie);
                }
            },
            error: err => {
                this.erreur(err, 'Erreur lors du changement de rôle.');
                this.charger();
            },
        });
    }

    onRenommer(utilisateur: Utilisateur): void {
        const username = prompt(`Nouvel identifiant pour « ${utilisateur.username} » :`, utilisateur.username)?.trim();
        if (!username || username === utilisateur.username) {
            return;
        }
        this.reset();
        this.adminService.modifier(utilisateur.id, { username }).subscribe({
            next: modifie => {
                this.remplacer(modifie);
                // Son propre compte : mettre à jour le nom affiché en haut
                if (modifie.id === this.authService.utilisateur()?.id) {
                    this.authService.utilisateur.set(modifie);
                }
                this.infoMessage.set(`« ${utilisateur.username} » renommé en « ${modifie.username} ».`);
            },
            error: err => this.erreur(err, 'Erreur lors du renommage.'),
        });
    }

    onReinitialiserMotDePasse(utilisateur: Utilisateur): void {
        const password = prompt(`Nouveau mot de passe pour « ${utilisateur.username} » (8 caractères minimum) :`);
        if (!password) {
            return;
        }
        this.reset();
        this.adminService.modifier(utilisateur.id, { password }).subscribe({
            next: () => this.infoMessage.set(`Mot de passe de « ${utilisateur.username} » modifié.`),
            error: err => this.erreur(err, 'Erreur lors du changement de mot de passe.'),
        });
    }

    onSupprimer(utilisateur: Utilisateur): void {
        if (!confirm(`Supprimer « ${utilisateur.username} » et TOUTES ses données (comptes, transactions, catégories) ?`)) {
            return;
        }
        this.reset();
        this.adminService.supprimer(utilisateur.id).subscribe({
            next: () => this.utilisateurs.update(liste => liste.filter(u => u.id !== utilisateur.id)),
            error: err => this.erreur(err, "Erreur lors de la suppression de l'utilisateur."),
        });
    }

    private remplacer(utilisateur: Utilisateur): void {
        this.utilisateurs.update(liste => liste.map(u => u.id === utilisateur.id ? utilisateur : u));
    }

    private reset(): void {
        this.errorMessage.set(null);
        this.infoMessage.set(null);
    }

    /** Affiche le message renvoyé par le back s'il y en a un */
    private erreur(err: any, defaut: string): void {
        this.isLoading.set(false);
        this.errorMessage.set(err?.error?.message ?? defaut);
        console.error(err);
    }
}