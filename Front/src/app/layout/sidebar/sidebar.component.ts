import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
    imports: [RouterLink, RouterLinkActive],
    selector: 'app-sidebar',
    styleUrl: './sidebar.component.scss',
    templateUrl: './sidebar.component.html',
    standalone: true
})
export class SidebarComponent {
    constructor(public authService: AuthService) { }
}