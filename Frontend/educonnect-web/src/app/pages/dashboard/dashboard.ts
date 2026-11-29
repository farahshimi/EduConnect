import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { messageErreur } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { ExamenApiService } from '../../core/examen-api.service';
import { Examen, Resultat, StatistiquesGlobales, TypeExamen } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { ResultatApiService } from '../../core/resultat-api.service';
import { StatistiquesApiService } from '../../core/statistiques-api.service';

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, DatePipe, DecimalPipe],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class DashboardPage implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly examenApi = inject(ExamenApiService);
  private readonly resultatApi = inject(ResultatApiService);
  private readonly statistiquesApi = inject(StatistiquesApiService);
  private readonly notifications = inject(NotificationService);

  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly examens = signal<Examen[]>([]);
  protected readonly resultats = signal<Resultat[]>([]);
  protected readonly statistiques = signal<StatistiquesGlobales | null>(null);

  protected readonly resultatsPublies = computed(() =>
    this.resultats().filter((resultat) => resultat.statutPublication === 'PUBLIE')
  );

  protected readonly moyennePersonnelle = computed(() => {
    const notes = this.resultatsPublies();
    if (!notes.length) {
      return null;
    }
    return notes.reduce((total, resultat) => total + resultat.note, 0) / notes.length;
  });

  protected readonly prochainsExamens = computed(() => this.examens().slice(0, 6));
  protected readonly typesExamen: TypeExamen[] = ['PARTIEL', 'FINAL', 'RATTRAPAGE'];

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.loading.set(true);
    this.error.set(null);

    if (this.auth.isStaff()) {
      this.examenApi.lister().subscribe({
        next: (examens) => {
          this.examens.set(examens);
          this.loading.set(false);
          this.statistiquesApi.globales(examens).subscribe({
            next: (statistiques) => {
              this.statistiques.set(statistiques);
            },
            error: (error: unknown) => {
              this.error.set(messageErreur(error));
            },
          });
        },
        error: (error: unknown) => {
          this.examens.set([]);
          this.loading.set(false);
          this.error.set(messageErreur(error));
        },
      });
      return;
    }

    const etudiantId = this.auth.etudiantId();
    if (etudiantId === null) {
      this.loading.set(false);
      this.error.set(
        "Le jeton ne contient pas d'identifiant étudiant. Reconnectez-vous avec un profil étudiant."
      );
      return;
    }

    forkJoin({
      examens: this.examenApi.lister(),
      resultats: this.resultatApi.listerParEtudiant(etudiantId)
    }).subscribe({
      next: ({ examens, resultats }) => {
        this.examens.set(examens);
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

  protected rafraichir(): void {
    this.notifications.info('Actualisation des données…');
    this.charger();
  }
}
