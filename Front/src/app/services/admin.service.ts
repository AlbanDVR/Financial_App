import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class AdminService {
    constructor(private http: HttpClient) { }

    getAllUtilisateurs(): Observable<Utilisateur[]> {
        return this.http.get<Utilisateur[]>('/api/admin/utilisateur/getAll');
    }

    creer(username: string, password: string, role: Role): Observable<Utilisateur> {
        return this.http.post<Utilisateur>('/api/admin/utilisateur', { username, password, role });
    }

    /** null = inchangé */
    modifier(id: number, modification: { username?: string; password?: string; role?: Role }): Observable<Utilisateur> {
        return this.http.put<Utilisateur>(`/api/admin/utilisateur/${id}`, modification);
    }

    supprimer(id: number): Observable<void> {
        return this.http.delete<void>(`/api/admin/utilisateur/${id}`);
    }
}