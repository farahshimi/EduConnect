import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { messageErreur } from '../../core/api-error';
import { ExamenApiService } from '../../core/examen-api.service';
import { ExamenRequest, TypeExamen } from '../../core/models';
import { NotificationService } from '../../core/notification.service';

@Component({
  selector: 'app-examen-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './examen-form.html',
  styleUrl: './examen-form.scss'
})
export class ExamenFormPage implements OnInit {
  private readonly examenApi = inject(ExamenApiService);
  private readonly notifications = inject(NotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  protected readonly examenId = signal<number | null>(null);
  protected readonly loading = signal(false);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    matiere: ['', [Validators.required, Validators.maxLength(120)]],
    dateExamen: ['', [Validators.required]],
    heureDebut: ['09:00', [Validators.required]],
    dureeMinutes: [120, [Validators.required, Validators.min(1), Validators.max(720)]],
    salle: ['', [Validators.required, Validators.maxLength(60)]],
    classe: ['', [Validators.required, Validators.maxLength(60)]],
    typeExamen: ['PARTIEL' as TypeExamen, [Validators.required]]
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (Number.isInteger(id) && id > 0) {
      this.examenId.set(id);
      this.charger(id);
    }
  }

  protected get modeEdition(): boolean {
    return this.examenId() !== null;
  }

  protected charger(id: number): void {
    this.loading.set(true);
    this.examenApi.consulter(id).subscribe({
      next: (examen) => {
        this.form.patchValue({
          matiere: examen.matiere,
          dateExamen: examen.dateExamen,
          heureDebut: examen.heureDebut.slice(0, 5),
          dureeMinutes: examen.dureeMinutes,
          salle: examen.salle,
          classe: examen.classe,
          typeExamen: examen.typeExamen
        });
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    const request: ExamenRequest = {
      matiere: value.matiere.trim(),
      dateExamen: value.dateExamen,
      heureDebut: value.heureDebut,
      dureeMinutes: Number(value.dureeMinutes),
      salle: value.salle.trim(),
      classe: value.classe.trim(),
      typeExamen: value.typeExamen
    };

    this.saving.set(true);
    this.error.set(null);

    const id = this.examenId();
    const operation = id === null
      ? this.examenApi.creer(request)
      : this.examenApi.modifier(id, request);

    operation.subscribe({
      next: (examen) => {
        this.saving.set(false);
        this.notifications.success(id === null ? 'Examen planifié.' : 'Examen mis à jour.');
        void this.router.navigate(['/examens', examen.idExamen]);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }
}
