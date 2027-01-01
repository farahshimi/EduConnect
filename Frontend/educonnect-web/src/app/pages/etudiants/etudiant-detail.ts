import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { messageErreur } from '../../core/api-error';
import {
  AdhesionClubAcceptee,
  DossierAcademique,
  DossierAcademiqueRequest,
  EtudiantExamensResponse,
  Etudiant,
  StatutDossier
} from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { AuthService } from '../../core/auth.service';
import { StudentApiService } from '../../core/student-api.service';

@Component({
  selector: 'app-etudiant-detail',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './etudiant-detail.html',
  styleUrl: './etudiant-detail.scss'
})
export class EtudiantDetailPage implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly studentApi = inject(StudentApiService);
  private readonly notifications = inject(NotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  protected readonly etudiant = signal<Etudiant | null>(null);
  protected readonly dossier = signal<DossierAcademique | null>(null);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly examens = signal<EtudiantExamensResponse | null>(null);
  protected readonly examensLoading = signal(false);
  protected readonly examensError = signal<string | null>(null);
  protected readonly adhesionsClub = signal<AdhesionClubAcceptee[]>([]);
  protected readonly adhesionsClubLoading = signal(false);
  protected readonly adhesionsClubError = signal<string | null>(null);

  protected readonly dossierForm = this.fb.nonNullable.group({
    niveau: ['', [Validators.required, Validators.maxLength(80)]],
    specialite: ['', [Validators.required, Validators.maxLength(120)]],
    classe: ['', [Validators.required, Validators.maxLength(80)]],
    anneeUniversitaire: ['', [Validators.required, Validators.maxLength(20)]],
    statut: ['ACTIF' as StatutDossier, [Validators.required]]
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (Number.isInteger(id) && id > 0) {
      this.charger(id);
    } else {
      this.loading.set(false);
      this.error.set('Identifiant étudiant invalide.');
    }
  }

  protected charger(id: number): void {
    this.loading.set(true);
    this.error.set(null);
    this.studentApi.consulter(id).subscribe({
      next: (etudiant) => {
        this.etudiant.set(etudiant);
        this.chargerDossier(id);
        this.chargerAdhesionsClub(id);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }

  protected chargerAdhesionsClub(id: number): void {
    this.adhesionsClubLoading.set(true);
    this.adhesionsClubError.set(null);
    this.studentApi.adhesionsClubAcceptees(id).subscribe({
      next: (events) => {
        this.adhesionsClub.set(events);
        this.adhesionsClubLoading.set(false);
      },
      error: (error: unknown) => {
        this.adhesionsClubLoading.set(false);
        this.adhesionsClubError.set(messageErreur(error));
      }
    });
  }

  protected chargerDossier(id: number): void {
    this.studentApi.dossier(id).subscribe({
      next: (dossier) => {
        this.dossier.set(dossier);
        this.dossierForm.patchValue({
          niveau: dossier.niveau,
          specialite: dossier.specialite,
          classe: dossier.classe,
          anneeUniversitaire: dossier.anneeUniversitaire,
          statut: dossier.statut
        });
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.dossier.set(null);
          return;
        }
        this.error.set(messageErreur(error));
      }
    });
  }

  protected sauvegarderDossier(): void {
    const etudiant = this.etudiant();
    if (!etudiant || this.dossierForm.invalid) {
      this.dossierForm.markAllAsTouched();
      return;
    }
    const value = this.dossierForm.getRawValue();
    const request: DossierAcademiqueRequest = {
      niveau: value.niveau.trim(),
      specialite: value.specialite.trim(),
      classe: value.classe.trim(),
      anneeUniversitaire: value.anneeUniversitaire.trim(),
      statut: value.statut
    };
    const dossier = this.dossier();
    this.saving.set(true);
    this.error.set(null);
    const operation = dossier
      ? this.studentApi.modifierDossier(dossier.idDossier, request)
      : this.studentApi.creerDossier(etudiant.idEtudiant, request);

    operation.subscribe({
      next: (saved) => {
        this.dossier.set(saved);
        this.examens.set(null);
        this.saving.set(false);
        this.notifications.success(
          dossier ? 'Dossier académique mis à jour.' : 'Dossier académique créé.'
        );
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }

  protected chargerExamensDeClasse(): void {
    const etudiant = this.etudiant();
    if (!etudiant || !this.dossier()) {
      this.examensError.set('Créez d’abord le dossier académique de cet étudiant.');
      return;
    }

    this.examensLoading.set(true);
    this.examensError.set(null);
    this.examens.set(null);
    this.studentApi.examensPourEtudiant(etudiant.idEtudiant).subscribe({
      next: (response) => {
        this.examens.set(response);
        this.examensLoading.set(false);
      },
      error: (error: unknown) => {
        this.examensLoading.set(false);
        this.examensError.set(messageErreur(error));
      }
    });
  }

  protected supprimerDossier(): void {
    const dossier = this.dossier();
    if (!dossier) {
      return;
    }
    if (!window.confirm('Supprimer le dossier académique de cet étudiant ?')) {
      return;
    }
    this.studentApi.supprimerDossier(dossier.idDossier).subscribe({
      next: () => {
        this.dossier.set(null);
        this.dossierForm.reset({
          niveau: '',
          specialite: '',
          classe: '',
          anneeUniversitaire: '',
          statut: 'ACTIF'
        });
        this.notifications.success('Dossier académique supprimé.');
      },
      error: (error: unknown) => this.notifications.error(messageErreur(error))
    });
  }

  protected supprimerEtudiant(): void {
    const etudiant = this.etudiant();
    if (!etudiant) {
      return;
    }
    const nom = `${etudiant.prenom} ${etudiant.nom}`.trim();
    if (!window.confirm(`Supprimer définitivement ${nom || 'cet étudiant'} ?`)) {
      return;
    }
    this.studentApi.supprimer(etudiant.idEtudiant).subscribe({
      next: () => {
        this.notifications.success('Étudiant supprimé.');
        void this.router.navigate(['/etudiants']);
      },
      error: (error: unknown) => this.notifications.error(messageErreur(error))
    });
  }

  protected initiales(etudiant: Etudiant): string {
    return `${etudiant.prenom?.charAt(0) ?? ''}${etudiant.nom?.charAt(0) ?? ''}`.toUpperCase() ||
      'EC';
  }

  protected statutClass(statut: StatutDossier): string {
    switch (statut) {
      case 'SUSPENDU':
        return 'badge-warning';
      case 'DIPLOME':
        return 'badge-success';
      default:
        return 'badge-primary';
    }
  }
}
