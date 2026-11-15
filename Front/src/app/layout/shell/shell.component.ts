import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { TopbarComponent } from '../topbar/topbar.component';
import { SidebarComponent } from '../sidebar/sidebar.component';
import { ConfidentialiteService } from '../../services/confidentialite.service';

/** Pages où les montants restent visibles même en mode discret (on y travaille sur les montants) */
const PAGES_SANS_MASQUE = ['/transactions', '/categories', '/rangement'];

/** Mise en page des pages accessibles une fois connecté */
@Component({
    selector: 'app-shell',
    imports: [RouterOutlet, TopbarComponent, SidebarComponent],
    styleUrl: './shell.component.scss',
    templateUrl: './shell.component.html',
    standalone: true
})
export class ShellComponent {

    private router = inject(Router);
    private confidentialite = inject(ConfidentialiteService);

    private url = toSignal(
        this.router.events.pipe(
            filter(evenement => evenement instanceof NavigationEnd),
            map(() => this.router.url),
        ),
        { initialValue: this.router.url },
    );

    /** Montants masqués sur la page affichée */
    masquerIci = computed(() =>
        this.confidentialite.masquer() && !PAGES_SANS_MASQUE.some(page => this.url().startsWith(page)));
}
