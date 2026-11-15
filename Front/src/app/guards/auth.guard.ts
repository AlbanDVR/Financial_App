import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from '../services/auth.service';

/** Laisse passer si quelqu'un est connecté, sinon renvoie vers la page de connexion */
export const authGuard: CanActivateFn = () => {
    const router = inject(Router);
    return inject(AuthService).verifierSession().pipe(
        map(utilisateur => utilisateur ? true : router.createUrlTree(['/login'])),
    );
};

/** Laisse passer uniquement un admin (le back vérifie aussi le rôle) */
export const adminGuard: CanActivateFn = () => {
    const router = inject(Router);
    return inject(AuthService).verifierSession().pipe(
        map(utilisateur => utilisateur?.role === 'ADMIN' ? true : router.createUrlTree(['/'])),
    );
};

/** Page de connexion : inutile si on est déjà connecté */
export const anonymeGuard: CanActivateFn = () => {
    const router = inject(Router);
    return inject(AuthService).verifierSession().pipe(
        map(utilisateur => utilisateur ? router.createUrlTree(['/']) : true),
    );
};