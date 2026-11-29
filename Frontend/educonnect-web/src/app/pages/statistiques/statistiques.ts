import { Component, inject, OnInit, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { messageErreur } from '../../core/api-error';
import { ExamenApiService } from '../../core/examen-api.service';
import { Examen, StatistiquesExamen, StatistiquesGlobales, TypeExamen } from '../../core/models';
import { StatistiquesApiService } from '../../core/statistiques-api.service';

@Component({
  selector: 'app-statistiques',
  imports: [DecimalPipe, RouterLink],
  templateUrl: './statistiques.html',
  styleUrl: './statistiques.scss'
})
export class StatistiquesPage implements OnInit {
  private readonly statistiquesApi = inject(StatistiquesApiService);
  private readonly examenApi = inject(ExamenApiService);

  protected readonly global = signal<StatistiquesGlobales | null>(null);
  protected readonly examens = signal<Examen[]>([]);
  protected readonly examenSelectionne = signal<number | null>(null);
  protected readonly statsExamen = signal<StatistiquesExamen | null>(null);
  protected readonly loading = signal(true);
  protected readonly loadingExamen = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly typesExamen: TypeExamen[] = ['PARTIEL', 'FINAL', 'RATTRAPAGE'];

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.loading.set(true);
    this.error.set(null);
    this.examenApi.lister().subscribe({
      next: (examens) => {
        this.examens.set(examens);
        this.loading.set(false);
        this.statistiquesApi.globales(examens).subscribe({
          next: (global) => {
            this.global.set(global);
            if (examens.length > 0) {
              this.examenSelectionne.set(examens[0].idExamen);
              this.chargerExamen(examens[0].idExamen);
            }
          },
          error: (error: unknown) => {
            this.error.set(messageErreur(error));
          },
        });
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(messageErreur(error));
      },
    });
  }

  protected selectionnerExamen(event: Event): void {
    const id = Number((event.target as HTMLSelectElement).value);
    if (!Number.isInteger(id) || id <= 0) {
      this.examenSelectionne.set(null);
      this.statsExamen.set(null);
      return;
    }
    this.examenSelectionne.set(id);
    this.chargerExamen(id);
  }

  protected chargerExamen(id: number): void {
    this.loadingExamen.set(true);
    this.statistiquesApi.parExamen(id).subscribe({
      next: (stats) => {
        this.statsExamen.set(stats);
        this.loadingExamen.set(false);
      },
      error: (error: unknown) => {
        this.loadingExamen.set(false);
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
