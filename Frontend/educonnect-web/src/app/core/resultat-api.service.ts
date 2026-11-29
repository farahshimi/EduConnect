import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Resultat, ResultatRequest } from './models';

@Injectable({ providedIn: 'root' })
export class ResultatApiService {
  private readonly baseUrl = `${environment.apiBaseUrl}/api/resultats`;

  constructor(private readonly http: HttpClient) {}

  saisir(request: ResultatRequest): Observable<Resultat> {
    return this.http.post<Resultat>(this.baseUrl, request);
  }

  modifier(id: number, note: number): Observable<Resultat> {
    return this.http.put<Resultat>(`${this.baseUrl}/${id}`, { note });
  }

  publier(id: number): Observable<Resultat> {
    return this.http.patch<Resultat>(`${this.baseUrl}/${id}/publier`, {});
  }

  listerParEtudiant(etudiantId: number): Observable<Resultat[]> {
    return this.http.get<Resultat[]>(`${this.baseUrl}/etudiant/${etudiantId}`);
  }

}
