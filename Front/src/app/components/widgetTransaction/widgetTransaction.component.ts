import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
    standalone: true,
    imports: [CommonModule],
    selector: 'app-widget-transaction',
    templateUrl: './widgetTransaction.component.html',
    styleUrl: './widgetTransaction.component.scss',
})
export class WidgetTransactionComponent {

    transaction = input.required<Transaction>();
    changerBlack = output<boolean>();
    supprimer = output<void>();

}
