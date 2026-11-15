import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class RangementService {
    constructor(private http: HttpClient) { }

    rangerAutomatiquement(): Observable<RangementAuto[]> {
        return this.http.post<RangementAuto[]>('/api/rangement/auto', null);
    }

    getNonRangees(): Observable<GroupeNonRange[]> {
        return this.http.get<GroupeNonRange[]>('/api/rangement/nonRangees');
    }

    /** Range, dérange (categorieId null) et/ou modifie la note de transactions */
    ranger(affectations: Affectation[]): Observable<void> {
        return this.http.post<void>('/api/rangement/ranger', { affectations });
    }
}