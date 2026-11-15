import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class BilanService {
    constructor(private http: HttpClient) { }

    get(year: number, month: number): Observable<Bilan> {
        const params = new HttpParams().set('year', year).set('month', month);
        return this.http.get<Bilan>('/api/bilan', { params });
    }

    getAll(): Observable<Bilan[]> {
        return this.http.get<Bilan[]>('/api/bilan/getAll');
    }

    /** Texte vide = suppression du bilan */
    enregistrer(annee: number, mois: number, texte: string): Observable<Bilan> {
        return this.http.put<Bilan>('/api/bilan', { annee, mois, texte });
    }
}
