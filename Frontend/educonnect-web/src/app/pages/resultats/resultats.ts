import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { messageErreur } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { ExamenApiService } from '../../core/examen-api.service';
import { Examen, Resultat } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { ResultatApiService } from '../../core/resultat-api.service';

@Component({
  selector: 'app-resultats',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, DecimalPipe],
  templateUrl: './resultats.html',
  styleUrl: './resultats.scss'
})
export class ResultatsPage implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly examenApi = inject(ExamenApiService);
  private readonly resultatApi = inject(ResultatApiService);
  private readonly notifications = inject(NotificationService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);

  protected readonly examens = signal<Examen[]>([]);
  protected readonly examenSelectionne = signal<number | null>(null);
  protected readonly etudiantContexte = signal<number | null>(null);
  protected readonly resultats = signal<Resultat[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly editingId = signal<number | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    etudiantId: ['', [Validators.required, Validators.pattern(/^[0-9]+$/)]],
    note: [12, [Validators.required, Validators.min(0), Validators.max(20)]]
  });

  protected readonly resultatsAffiches = computed<Resultat[]>(() => {
    const resultats = this.resultats();
    if (!this.auth.isStaff()) {
      return resultats;
    }
    const examenId = this.examenSelectionne();
    return examenId !== null ? resultats.filter((resultat) => resultat.examenId === examenId) : resultats;
  });

  protected readonly moyenneEtudiant = computed(() => {
    const resultats = this.resultatsAffiches();
    if (!resultats.length) {
      return null;
    }
    return resultats.reduce((total, resultat) => total + resultat.note, 0) / resultats.length;
  });

  ngOnInit(): void {
    if (this.auth.isStaff()) {
      const etudiantId = Number(this.route.snapshot.queryParamMap.get('etudiantId'));
      if (Number.isInteger(etudiantId) && etudiantId > 0) {
        this.etudiantContexte.set(etudiantId);
        this.form.controls.etudiantId.setValue(String(etudiantId));
      }
      this.chargerExamens();
    } else {
      this.chargerResultatsEtudiant();
    }
  }

  protected chargerExamens(): void {
    this.loading.set(true);
    this.error.set(null);
    this.examenApi.lister().subscribe({
      next: (examens) => {
        this.examens.set(examens);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }

  protected selectionnerExamen(event: Event): void {
    const id = Number((event.target as HTMLSelectElement).value);
    this.examenSelectionne.set(Number.isInteger(id) && id > 0 ? id : null);
    this.annulerEdition();
  }

  protected chargerEtudiantResultats(): void {
    const etudiantId = Number(this.form.controls.etudiantId.value);
    if (!Number.isInteger(etudiantId) || etudiantId <= 0) {
      this.error.set('Saisissez un identifiant étudiant.');
      return;
    }
    this.rechargerPourEtudiant(etudiantId);
  }

  protected rechargerPourEtudiant(etudiantId: number): void {
    this.loading.set(true);
    this.resultatApi.listerParEtudiant(etudiantId).subscribe({
      next: (resultats) => {
        this.resultats.set(resultats);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }

  protected chargerResultatsEtudiant(): void {
    const etudiantId = this.auth.etudiantId();
    if (etudiantId === null) {
      this.loading.set(false);
      this.error.set('Le jeton ne contient pas d\'identifiant étudiant.');
      return;
    }
    this.rechargerPourEtudiant(etudiantId);
  }

  protected soumettreNote(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const examenId = this.examenSelectionne();
    if (examenId === null) {
      this.error.set('Sélectionnez un examen.');
      return;
    }

    const value = this.form.getRawValue();
    const etudiantId = Number(value.etudiantId);
    const note = Number(value.note);
    const modificationId = this.editingId();

    this.saving.set(true);
    this.error.set(null);

    const operation = modificationId === null
      ? this.resultatApi.saisir({ examenId, etudiantId, note })
      : this.resultatApi.modifier(modificationId, note);

    operation.subscribe({
      next: () => {
        this.saving.set(false);
        this.notifications.success(
          modificationId === null ? 'Note enregistrée.' : 'Note modifiée.'
        );
        const etudiantIdFinal = modificationId === null
          ? etudiantId
          : this.resultats().find((resultat) => resultat.idResultat === modificationId)?.etudiantId ?? etudiantId;
        this.annulerEdition();
        this.rechargerPourEtudiant(etudiantIdFinal);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }

  protected editer(resultat: Resultat): void {
    this.editingId.set(resultat.idResultat);
    this.form.patchValue({
      etudiantId: String(resultat.etudiantId),
      note: resultat.note
    });
  }

  protected annulerEdition(): void {
    this.editingId.set(null);
    this.form.patchValue({
      etudiantId: this.etudiantContexte() === null ? '' : String(this.etudiantContexte()),
      note: 12
    });
  }

  protected publier(resultat: Resultat): void {
    this.resultatApi.publier(resultat.idResultat).subscribe({
      next: () => {
        this.notifications.success('Résultat publié.');
        this.rechargerPourEtudiant(resultat.etudiantId);
      },
      error: (error: unknown) => this.notifications.error(messageErreur(error))
    });
  }

  protected statutClass(statut: string): string {
    return statut === 'PUBLIE' ? 'badge-success' : 'badge-warning';
  }
}
