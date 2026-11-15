import { Component, signal } from '@angular/core';
import { ImportButtonService } from '../../services/importButton.service';

@Component({
    standalone: true,
    imports: [],
    selector: 'app-import-button',
    templateUrl: './importButton.component.html',
    styleUrl: './importButton.component.scss',
})
export class ImportButtonComponent {
    isLoading = signal(false);
    errorMessage = signal<string | null>(null);

    constructor(private importButtonService: ImportButtonService) { }

    onFileSelected(event: Event): void {
        const input = event.target as HTMLInputElement;
        const file = input.files?.[0];
        if (!file) {
            return;
        }

        this.isLoading.set(true);
        this.errorMessage.set(null);

        this.importButtonService.importXlsx(file).subscribe({
            next: () => {
                this.isLoading.set(false);
                input.value = '';
            },
            error: (err) => {
                this.isLoading.set(false);
                this.errorMessage.set("Erreur lors de l'import du fichier.");
                console.error(err);
            },
        });
    }
}