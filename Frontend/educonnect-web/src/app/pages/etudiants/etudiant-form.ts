import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { messageErreur } from '../../core/api-error';
import { EtudiantRequest } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { StudentApiService } from '../../core/student-api.service';

@Component({
  selector: 'app-etudiant-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './etudiant-form.html',
  styleUrl: './etudiant-form.scss'
})
export class EtudiantFormPage implements OnInit {
  private readonly studentApi = inject(StudentApiService);
  private readonly notifications = inject(NotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  protected readonly etudiantId = signal<number | null>(null);
  protected readonly loading = signal(false);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    matricule: ['', [Validators.required, Validators.maxLength(40)]],
    nom: ['', [Validators.required, Validators.maxLength(80)]],
    prenom: ['', [Validators.required, Validators.maxLength(80)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(160)]],
    telephone: [''],
    dateNaissance: [''],
    keycloakId: ['']
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (Number.isInteger(id) && id > 0) {
      this.etudiantId.set(id);
      this.charger(id);
    }
  }

  protected get modeEdition(): boolean {
    return this.etudiantId() !== null;
  }

  protected charger(id: number): void {
    this.loading.set(true);
    this.studentApi.consulter(id).subscribe({
      next: (etudiant) => {
        this.form.patchValue({
          matricule: etudiant.matricule,
          nom: etudiant.nom,
          prenom: etudiant.prenom,
          email: etudiant.email,
          telephone: etudiant.telephone ?? '',
          dateNaissance: etudiant.dateNaissance ?? '',
          keycloakId: etudiant.keycloakId ?? ''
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
    const request: EtudiantRequest = {
      matricule: value.matricule.trim(),
      nom: value.nom.trim(),
      prenom: value.prenom.trim(),
      email: value.email.trim(),
      telephone: value.telephone.trim() || null,
      dateNaissance: value.dateNaissance || null,
      keycloakId: value.keycloakId.trim() || null
    };

    this.saving.set(true);
    this.error.set(null);
    const id = this.etudiantId();
    const operation = id === null
      ? this.studentApi.creer(request)
      : this.studentApi.modifier(id, request);

    operation.subscribe({
      next: (etudiant) => {
        this.saving.set(false);
        this.notifications.success(
          id === null ? 'Étudiant créé.' : 'Profil étudiant mis à jour.'
        );
        void this.router.navigate(['/etudiants', etudiant.idEtudiant]);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }
}
