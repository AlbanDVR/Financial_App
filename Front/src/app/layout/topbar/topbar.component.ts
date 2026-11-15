import { Component, ElementRef, HostListener, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ImportButtonComponent } from '../../components/importButton/importButton.component';
import { AuthService } from '../../services/auth.service';
import { ConfidentialiteService } from '../../services/confidentialite.service';

@Component({
    imports: [ImportButtonComponent, RouterLink],
    selector: 'app-topbar',
    styleUrl: './topbar.component.scss',
    templateUrl: './topbar.component.html',
    standalone: true
})
export class TopbarComponent {
    menuOuvert = signal(false);

    constructor(public authService: AuthService, public confidentialite: ConfidentialiteService, private router: Router, private element: ElementRef<HTMLElement>) { }

    basculerMenu(event: MouseEvent): void {
        event.stopPropagation();
        this.menuOuvert.update(ouvert => !ouvert);
    }

    fermerMenu(): void {
        this.menuOuvert.set(false);
    }

    /** Ferme le menu au clic en dehors */
    @HostListener('document:click', ['$event'])
    onClicDocument(event: MouseEvent): void {
        if (!this.element.nativeElement.contains(event.target as Node)) {
            this.fermerMenu();
        }
    }

    @HostListener('document:keydown.escape')
    onEchap(): void {
        this.fermerMenu();
    }

    onDeconnexion(): void {
        this.fermerMenu();
        this.authService.logout().subscribe(() => this.router.navigate(['/login']));
    }
}