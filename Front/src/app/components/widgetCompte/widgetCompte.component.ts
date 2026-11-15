import { Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
    standalone: true,
    imports: [CommonModule],
    selector: 'app-widget-compte',
    templateUrl: './widgetCompte.component.html',
    styleUrl: './widgetCompte.component.scss',
})
export class WidgetCompteComponent { 

    compte = input.required<Compte>();

}