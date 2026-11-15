import { Injectable, computed, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, map, of, switchMap, tap } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class AuthService {
    /** Utilisateur connecté (null = personne, undefined = pas encore vérifié auprès du back) */
    utilisateur = signal<Utilisateur | null | undefined>(undefined);
    estAdmin = computed(() => this.utilisateur()?.role === 'ADMIN');

    constructor(private http: HttpClient) { }

    /** Demande au back qui est connecté (la session est dans un cookie HttpOnly) */
    verifierSession(): Observable<Utilisateur | null> {
        const dejaConnu = this.utilisateur();
        if (dejaConnu !== undefined) {
            return of(dejaConnu);
        }
        return this.http.get<Utilisateur>('/api/auth/me').pipe(
            catchError(() => of(null)),
            tap(utilisateur => this.utilisateur.set(utilisateur)),
        );
    }

    login(username: string, password: string): Observable<Utilisateur> {
        return this.http.post<Utilisateur>('/api/auth/login', { username, password }).pipe(
            tap(utilisateur => this.utilisateur.set(utilisateur)),
        );
    }

    logout(): Observable<void> {
        return this.http.post<void>('/api/auth/logout', {}).pipe(
            catchError(() => of(undefined)),
            // La déconnexion efface le jeton CSRF : on en redemande un, sinon la connexion suivante est refusée (403)
            switchMap(() => this.http.get('/api/auth/me').pipe(catchError(() => of(null)))),
            map(() => this.utilisateur.set(null)),
        );
    }

    /** Modifie son propre nom et/ou mot de passe (le mot de passe actuel est obligatoire) */
    modifierProfil(modification: { username?: string; motDePasseActuel: string; nouveauMotDePasse?: string }): Observable<Utilisateur> {
        return this.http.put<Utilisateur>('/api/auth/profil', modification).pipe(
            tap(utilisateur => this.utilisateur.set(utilisateur)),
        );
    }

    /** Session expirée ou invalide : on oublie l'utilisateur */
    oublier(): void {
        this.utilisateur.set(null);
    }
}