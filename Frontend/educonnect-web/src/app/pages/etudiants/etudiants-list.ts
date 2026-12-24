import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { messageErreur } from '../../core/api-error';
import { Etudiant } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { StudentApiService } from '../../core/student-api.service';

@Component({
  selector: 'app-etudiants-list',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './etudiants-list.html',
  styleUrl: './etudiants-list.scss'
})
export class EtudiantsListPage implements OnInit {
  private readonly studentApi = inject(StudentApiService);
  private readonly notifications = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  protected readonly etudiants = signal<Etudiant[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly search = this.fb.nonNullable.control('');

  protected readonly filtres = computed(() => {
    const query = this.search.value.trim().toLowerCase();
    if (!query) {
      return this.etudiants();
    }
    return this.etudiants().filter((etudiant) =>
      [
        etudiant.matricule,
        etudiant.nom,
        etudiant.prenom,
        etudiant.email,
        etudiant.telephone
      ].some((value) => value?.toLowerCase().includes(query))
    );
  });

  protected readonly avecDossier = computed(
    () => this.etudiants().filter((etudiant) => etudiant.dossierAcademique).length
  );

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.loading.set(true);
    this.error.set(null);
    this.studentApi.lister().subscribe({
      next: (etudiants) => {
        this.etudiants.set(etudiants);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(messageErreur(error));
      }
    });
  }

  protected supprimer(etudiant: Etudiant): void {
    const nom = `${etudiant.prenom} ${etudiant.nom}`.trim();
    if (!window.confirm(`Supprimer définitivement ${nom || 'cet étudiant'} ? Son dossier académique sera aussi supprimé.`)) {
      return;
    }
    this.studentApi.supprimer(etudiant.idEtudiant).subscribe({
      next: () => {
        this.notifications.success('Étudiant supprimé.');
        this.charger();
      },
      error: (error: unknown) => this.notifications.error(messageErreur(error))
    });
  }

  protected initiales(etudiant: Etudiant): string {
    return `${etudiant.prenom?.charAt(0) ?? ''}${etudiant.nom?.charAt(0) ?? ''}`.toUpperCase() ||
      'EC';
  }
}
