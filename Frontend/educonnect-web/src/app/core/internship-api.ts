import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { OffreStage, CandidatureStage } from './internship.models';

@Injectable({
  providedIn: 'root'
})
export class InternshipApi {

  private readonly baseUrl =
    `${environment.internshipApiBaseUrl}/api/offres`;

  private readonly candidatureUrl =
    `${environment.internshipApiBaseUrl}/api/candidatures`;

  constructor(private http: HttpClient) {}

  // ==========================
  // Gestion des offres
  // ==========================

  listerOffres(): Observable<OffreStage[]> {
    return this.http.get<OffreStage[]>(this.baseUrl);
  }

  consulterOffre(id: number): Observable<OffreStage> {
    return this.http.get<OffreStage>(`${this.baseUrl}/${id}`);
  }

  creerOffre(offre: OffreStage): Observable<OffreStage> {
    return this.http.post<OffreStage>(this.baseUrl, offre);
  }

  modifierOffre(id: number, offre: OffreStage): Observable<OffreStage> {
    return this.http.put<OffreStage>(`${this.baseUrl}/${id}`, offre);
  }

  publierOffre(id: number): Observable<OffreStage> {
    return this.http.put<OffreStage>(
      `${this.baseUrl}/${id}/publier`, {}
    );
  }

  supprimerOffre(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  // ==========================
  // Gestion des candidatures
  // ==========================

  listerCandidatures(): Observable<CandidatureStage[]> {
    return this.http.get<CandidatureStage[]>(this.candidatureUrl);
  }

  consulterCandidature(id: number): Observable<CandidatureStage> {
    return this.http.get<CandidatureStage>(
      `${this.candidatureUrl}/${id}`
    );
  }

  postuler(
    offreId: number,
    candidature: CandidatureStage
  ): Observable<CandidatureStage> {
    return this.http.post<CandidatureStage>(
      `${this.candidatureUrl}/offre/${offreId}`,
      candidature
    );
  }

  modifierCandidature(
    id: number,
    cvUrl: string
  ): Observable<CandidatureStage> {
    return this.http.put<CandidatureStage>(
      `${this.candidatureUrl}/${id}`,
      { cvUrl }
    );
  }

  annulerCandidature(id: number): Observable<void> {
    return this.http.delete<void>(
      `${this.candidatureUrl}/${id}`
    );
  }

  accepterCandidature(id: number): Observable<CandidatureStage> {
    return this.http.put<CandidatureStage>(
      `${this.candidatureUrl}/${id}/accepter`, {}
    );
  }

  refuserCandidature(id: number): Observable<CandidatureStage> {
    return this.http.put<CandidatureStage>(
      `${this.candidatureUrl}/${id}/refuser`, {}
    );
  }
}