import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Examen, ExamenFilters, ExamenRequest } from './models';

@Injectable({ providedIn: 'root' })
export class ExamenApiService {
  private readonly baseUrl = `${environment.apiBaseUrl}/api/examens`;

  constructor(private readonly http: HttpClient) {}

  lister(filters: ExamenFilters = {}): Observable<Examen[]> {
    let params = new HttpParams();
    if (filters.matiere?.trim()) {
      params = params.set('matiere', filters.matiere.trim());
    }
    if (filters.classe?.trim()) {
      params = params.set('classe', filters.classe.trim());
    }
    if (filters.date) {
      params = params.set('date', filters.date);
    }
    if (filters.type) {
      params = params.set('typeExamen', filters.type);
    }
    if (filters.q?.trim()) {
      params = params.set('q', filters.q.trim());
    }
    return this.http.get<Examen[]>(this.baseUrl, { params });
  }

  consulter(id: number): Observable<Examen> {
    return this.http.get<Examen>(`${this.baseUrl}/${id}`);
  }

  creer(request: ExamenRequest): Observable<Examen> {
    return this.http.post<Examen>(this.baseUrl, request);
  }

  modifier(id: number, request: ExamenRequest): Observable<Examen> {
    return this.http.put<Examen>(`${this.baseUrl}/${id}`, request);
  }

  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
