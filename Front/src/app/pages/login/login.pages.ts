import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
    imports: [FormsModule],
    selector: 'app-login-page',
    styleUrl: './login.pages.scss',
    templateUrl: './login.pages.html',
})
export class LoginPages {
    username = '';
    password = '';
    isLoading = signal(false);
    errorMessage = signal<string | null>(null);

    constructor(private authService: AuthService, private router: Router) { }

    onConnexion(): void {
        if (!this.username.trim() || !this.password) {
            return;
        }

        this.isLoading.set(true);
        this.errorMessage.set(null);

        this.authService.login(this.username.trim(), this.password).subscribe({
            next: () => {
                this.isLoading.set(false);
                this.router.navigate(['/']);
            },
            error: (err) => {
                this.isLoading.set(false);
                this.password = '';
                this.errorMessage.set(err.status === 401
                    ? 'Identifiant ou mot de passe incorrect.'
                    : 'Erreur lors de la connexion.');
            },
        });
    }
}