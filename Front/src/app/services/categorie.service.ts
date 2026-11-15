import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class CategorieService {
    constructor(private http: HttpClient) { }

    getAllCategories(): Observable<Categorie[]> {
        return this.http.get<Categorie[]>('/api/categorie/getAll');
    }

    createCategorie(categorie: Omit<Categorie, 'id' | 'ordre'>): Observable<Categorie> {
        return this.http.post<Categorie>('/api/categorie', categorie);
    }

    renommer(id: number, nom: string): Observable<Categorie> {
        return this.http.put<Categorie>(`/api/categorie/${id}/nom`, { nom });
    }

    updateBudget(id: number, budgetMensuel: number | null): Observable<Categorie> {
        return this.http.put<Categorie>(`/api/categorie/${id}/budget`, { budgetMensuel });
    }

    reordonner(ids: number[]): Observable<void> {
        return this.http.put<void>('/api/categorie/ordre', ids);
    }

    /** Somme des transactions de chaque catégorie sur un mois (clé = id de la catégorie) */
    getTotaux(year: number, month: number): Observable<Record<number, number>> {
        const params = new HttpParams().set('year', year).set('month', month);
        return this.http.get<Record<number, number>>('/api/categorie/totaux', { params });
    }

    deleteCategorie(id: number): Observable<void> {
        return this.http.delete<void>(`/api/categorie/${id}`);
    }
}