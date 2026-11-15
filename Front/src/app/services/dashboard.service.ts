import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class DashboardService {
    constructor(private http: HttpClient) { }

    getAllRecette(): Observable<number | null> {
        return this.http.get<number | null>('/api/dashboard/recette/getAll');
    }

    /** Toutes les données du dashboard pour un mois */
    getResume(year: number, month: number): Observable<ResumeDashboard> {
        const params = new HttpParams().set('year', year).set('month', month);
        return this.http.get<ResumeDashboard>('/api/dashboard/resume', { params });
    }
}
