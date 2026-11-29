import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, forkJoin, map, of } from 'rxjs';
import { Examen, StatistiquesExamen, StatistiquesGlobales } from './models';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class StatistiquesApiService {
  private readonly baseUrl = `${environment.apiBaseUrl}/api/examens`;

  constructor(private readonly http: HttpClient) {}

  parExamen(examenId: number): Observable<StatistiquesExamen> {
    return this.http.get<StatistiquesExamen>(`${this.baseUrl}/${examenId}/statistiques`);
  }

  /**
   * Agrège les statistiques par examen (endpoint `/api/examens/{id}/statistiques`)
   * afin de reconstituer les indicateurs globaux. L'API ne propose pas de
   * endpoint global ; l'agrégation est effectuée côté client à partir des
   * statistiques détaillées de chaque examen.
   */
  globales(examens: Examen[]): Observable<StatistiquesGlobales | null> {
    if (examens.length === 0) {
      return of(null);
    }

    return forkJoin(examens.map((examen) => this.parExamen(examen.idExamen))).pipe(
      map((responses: StatistiquesExamen[]) => this.calculerGlobales(examens, responses)),
    );
  }

  private calculerGlobales(examens: Examen[], stats: StatistiquesExamen[]): StatistiquesGlobales | null {
    if (examens.length === 0) {
      return null;
    }

    const statsParExamen = new Map<number, StatistiquesExamen>();
    for (const examen of examens) {
      statsParExamen.set(examen.idExamen, stats.find((stat) => stat.examenId === examen.idExamen) ?? null!);
    }

    const examensAvecResultats = examens.filter(
      (examen) => (statsParExamen.get(examen.idExamen)?.nombreResultats ?? 0) > 0,
    );

    const nombreResultats = examensAvecResultats.reduce(
      (total, examen) => total + (statsParExamen.get(examen.idExamen)?.nombreResultats ?? 0),
      0,
    );

    const nombreResultatsPublies = examensAvecResultats.reduce(
      (total, examen) => total + (statsParExamen.get(examen.idExamen)?.nombreResultatsPublies ?? 0),
      0,
    );

    const nombreReussis = examensAvecResultats.reduce(
      (total, examen) => total + (statsParExamen.get(examen.idExamen)?.nombreReussis ?? 0),
      0,
    );

    const tauxReussiteGlobal = nombreResultatsPublies > 0 ? (nombreReussis / nombreResultatsPublies) * 100 : 0;

    const moyenneGlobale =
      nombreResultats > 0
        ? examensAvecResultats.reduce(
            (total, examen) =>
              total + ((statsParExamen.get(examen.idExamen)?.moyenne ?? 0) * (statsParExamen.get(examen.idExamen)?.nombreResultats ?? 0)),
            0,
          ) / nombreResultats
        : null;

    const moyennePubliee =
      nombreResultatsPublies > 0
        ? examensAvecResultats.reduce(
            (total, examen) =>
              total +
              ((statsParExamen.get(examen.idExamen)?.moyennePubliee ?? 0) *
                (statsParExamen.get(examen.idExamen)?.nombreResultatsPublies ?? 0)),
            0,
          ) / nombreResultatsPublies
        : null;

    const repartitionParType: Record<string, number> = { PARTIEL: 0, FINAL: 0, RATTRAPAGE: 0 };
    for (const examen of examens) {
      repartitionParType[examen.typeExamen] = (repartitionParType[examen.typeExamen] ?? 0) + 1;
    }

    const dateLimite = new Date();
    dateLimite.setHours(0, 0, 0, 0);

    return {
      nombreExamens: examens.length,
      nombreExamensAVenir: examens.filter((examen) => new Date(examen.dateExamen).getTime() >= dateLimite.getTime())
        .length,
      nombreResultats,
      nombreResultatsPublies,
      moyenneGlobale: moyenneGlobale === null ? null : Math.round(moyenneGlobale * 100) / 100,
      moyennePubliee: moyennePubliee === null ? null : Math.round(moyennePubliee * 100) / 100,
      nombreReussis,
      tauxReussiteGlobal: Math.round(tauxReussiteGlobal * 100) / 100,
      repartitionParType,
    };
  }
}
