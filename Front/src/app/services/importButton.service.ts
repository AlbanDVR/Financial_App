import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class ImportButtonService {
    constructor(private http: HttpClient) { }

    importXlsx(file: File): Observable<void> {
        const formData = new FormData();
        formData.append('file', file);
        return this.http.post<void>('/api/import/xlsx', formData);
    }
}