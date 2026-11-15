import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class CompteService {
    constructor(private http: HttpClient) { }

    getAllCompte(): Observable<Compte[]> {
        return this.http.get<Compte[]>('/api/compte/getAll');
    }
}