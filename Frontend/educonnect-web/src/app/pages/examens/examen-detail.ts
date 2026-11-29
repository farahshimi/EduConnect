import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { messageErreur } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { ExamenApiService } from '../../core/examen-api.service';
import { Examen, Resultat, StatistiquesExamen, TypeExamen } from '../../core/models';
import { ResultatApiService } from '../../core/resultat-api.service';
import { StatistiquesApiService } from '../../core/statistiques-api.service';

@Component({
  selector: 'app-examen-detail',
  imports: [RouterLink, DatePipe, DecimalPipe],
  templateUrl: './examen-detail.html',
  styleUrl: './examen-detail.scss'
})
export class ExamenDetailPage implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly examenApi = inject(ExamenApiService);
  private readonly resultatApi = inject(ResultatApiService);
  private readonly statistiquesApi = inject(StatistiquesApiService);
  private readonly route = inject(ActivatedRoute);

  protected readonly examenId = Number(this.route.snapshot.paramMap.get('id'));
  protected readonly examen = signal<Examen | null>(null);
  protected readonly statistiques = signal<StatistiquesExamen | null>(null);
  protected readonly resultats = signal<Resultat[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  protected readonly monResultat = computed(() =>
    this.resultats().find((resultat) => resultat.examenId === this.examenId) ?? null
  );

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.loading.set(true);
    this.error.set(null);

    if (this.auth.isStaff()) {
      forkJoin({
        examen: this.examenApi.consulter(this.examenId),
        statistiques: this.statistiquesApi.parExamen(this.examenId)
      }).subscribe({
        next: ({ examen, statistiques }) => {
          this.examen.set(examen);
          this.statistiques.set(statistiques);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.loading.set(false);
          this.error.set(messageErreur(error));
        }
      });
      return;
    }

    const etudiantId = this.auth.etudiantId();
    if (etudiantId === null) {
      this.loading.set(false);
      this.error.set("Aucun identifiant étudiant dans le jeton.");
      return;
    }

    forkJoin({
      examen: this.examenApi.consulter(this.examenId),
      resultats: this.resultatApi.listerParEtudiant(etudiantId)
    }).subscribe({
      next: ({ examen, resultats }) => {
        this.examen.set(examen);
        this.resultats.set(resultats);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }

  protected typeClass(type: TypeExamen): string {
    switch (type) {
      case 'FINAL':
        return 'badge-danger';
      case 'RATTRAPAGE':
        return 'badge-warning';
      default:
        return 'badge-primary';
    }
  }
}
