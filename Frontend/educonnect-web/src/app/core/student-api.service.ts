import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  DossierAcademique,
  DossierAcademiqueRequest,
  AdhesionClubAcceptee,
  EtudiantExamensResponse,
  Etudiant,
  EtudiantRequest
} from './models';

@Injectable({ providedIn: 'root' })
export class StudentApiService {
  private readonly baseUrl =
    `${environment.gatewayBaseUrl}/student-service/api/etudiants`;

  constructor(private readonly http: HttpClient) {}

  lister(): Observable<Etudiant[]> {
    return this.http.get<Etudiant[]>(this.baseUrl);
  }

  consulter(id: number): Observable<Etudiant> {
    return this.http.get<Etudiant>(`${this.baseUrl}/${id}`);
  }

  rechercherMatricule(matricule: string): Observable<Etudiant> {
    return this.http.get<Etudiant>(
      `${this.baseUrl}/matricule/${encodeURIComponent(matricule.trim())}`
    );
  }

  creer(request: EtudiantRequest): Observable<Etudiant> {
    return this.http.post<Etudiant>(this.baseUrl, request);
  }

  modifier(id: number, request: EtudiantRequest): Observable<Etudiant> {
    return this.http.put<Etudiant>(`${this.baseUrl}/${id}`, request);
  }

  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  dossier(idEtudiant: number): Observable<DossierAcademique> {
    return this.http.get<DossierAcademique>(
      `${environment.gatewayBaseUrl}/student-service/api/etudiants/${idEtudiant}/dossier`
    );
  }

  examensPourEtudiant(idEtudiant: number): Observable<EtudiantExamensResponse> {
    return this.http.get<EtudiantExamensResponse>(
      `${this.baseUrl}/${idEtudiant}/examens`
    );
  }

  adhesionsClubAcceptees(idEtudiant: number): Observable<AdhesionClubAcceptee[]> {
    return this.http.get<AdhesionClubAcceptee[]>(
      `${this.baseUrl}/${idEtudiant}/adhesions-club`
    );
  }

  creerDossier(
    idEtudiant: number,
    request: DossierAcademiqueRequest
  ): Observable<DossierAcademique> {
    return this.http.post<DossierAcademique>(
      `${environment.gatewayBaseUrl}/student-service/api/etudiants/${idEtudiant}/dossier`,
      request
    );
  }

  modifierDossier(
    idDossier: number,
    request: DossierAcademiqueRequest
  ): Observable<DossierAcademique> {
    return this.http.put<DossierAcademique>(
      `${environment.gatewayBaseUrl}/student-service/api/dossiers/${idDossier}`,
      request
    );
  }

  supprimerDossier(idDossier: number): Observable<void> {
    return this.http.delete<void>(
      `${environment.gatewayBaseUrl}/student-service/api/dossiers/${idDossier}`
    );
  }
}
