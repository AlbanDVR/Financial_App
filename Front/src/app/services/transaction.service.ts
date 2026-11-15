import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class TransactionService {
    constructor(private http: HttpClient) { }

    getAllTransaction(): Observable<Transaction[]> {
        return this.http.get<Transaction[]>('/api/transaction/getAll');
    }

    getAllTransactionsByDate(date: string): Observable<Transaction[]> {
        const params = new HttpParams().set('date', date);
        return this.http.get<Transaction[]>('/api/transaction/getAllByDate', { params });
    }

    getAllTransactionsByYear(year: number): Observable<Transaction[]> {
        const params = new HttpParams().set('year', year);
        return this.http.get<Transaction[]>('/api/transaction/getAllByYear', { params });
    }

    getAllTransactionsByYearAndMonth(year: number, month: number): Observable<Transaction[]> {
        const params = new HttpParams().set('year', year).set('month', month);
        return this.http.get<Transaction[]>('/api/transaction/getAllByYearAndMonth', { params });
    }

    getAvailableYears(): Observable<number[]> {
        return this.http.get<number[]>('/api/transaction/years');
    }

    getAvailableMonths(year: number): Observable<number[]> {
        const params = new HttpParams().set('year', year);
        return this.http.get<number[]>('/api/transaction/months', { params });
    }

    getAvailableDays(year: number, month: number): Observable<number[]> {
        const params = new HttpParams().set('year', year).set('month', month);
        return this.http.get<number[]>('/api/transaction/days', { params });
    }

    /** Transactions d'une catégorie : un mois, une année (month null) ou toute la période (year null) */
    getTransactionsByCategorie(categorieId: number, year: number | null, month: number | null): Observable<Transaction[]> {
        let params = new HttpParams().set('categorieId', categorieId);
        if (year !== null) {
            params = params.set('year', year);
            if (month !== null) {
                params = params.set('month', month);
            }
        }
        return this.http.get<Transaction[]>('/api/transaction/byCategorie', { params });
    }

    /** Ajoute une transaction à la main */
    creer(transaction: NouvelleTransaction): Observable<Transaction> {
        return this.http.post<Transaction>('/api/transaction', transaction);
    }

    modifierBlack(id: number, black: boolean): Observable<Transaction> {
        return this.http.put<Transaction>(`/api/transaction/${id}/black`, { black });
    }

    /** Supprime une transaction ajoutée à la main */
    supprimer(id: number): Observable<void> {
        return this.http.delete<void>(`/api/transaction/${id}`);
    }
}
