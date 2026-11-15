import { Component, signal } from '@angular/core';
import { CompteService } from '../../services/compte.service';
import { WidgetCompteComponent } from '../../components/widgetCompte/widgetCompte.component';

@Component({
  imports: [WidgetCompteComponent],
  selector: 'app-compte-page',
  styleUrl: './compte.pages.scss',
  templateUrl: './compte.pages.html',
})
export class ComptePages {
  allComptes = signal<Compte[]>([]);

  isLoading = signal(false);
  errorMessage = signal<string | null>(null);

  constructor(private compteService: CompteService) { 
    this.getAllComptes();
  }

  getAllComptes(): void {

    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.compteService.getAllCompte().subscribe((comptes : Compte[]) => {
      this.allComptes.set(comptes)
      this.isLoading.set(false);
    });
  }

  trackById(id: number, compte: Compte): number {
    return compte.id
  }
}
