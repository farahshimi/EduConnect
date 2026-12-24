import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { InternshipApi } from '../../../core/internship-api';
import { OffreStage } from '../../../core/internship.models';
import { AuthService } from '../../../core/auth.service';

@Component({
  selector: 'app-offres-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './offres-list.html',
  styleUrl: './offres-list.scss'
})
export class OffresList implements OnInit {

  offres: OffreStage[] = [];
  recherche = '';
  filtreStatut = '';
  loading = true;
  erreur = '';

  constructor(
    private api: InternshipApi,
    private cdr: ChangeDetectorRef,
    public auth: AuthService
  ) {}

  ngOnInit(): void {
    this.chargerOffres();
  }

  chargerOffres(): void {
    this.loading = true;
    this.erreur = '';

    this.api.listerOffres().subscribe({
      next: (data) => {
        this.offres = this.auth.isStaff()
          ? data
          : data.filter(o => this.estDisponible(o));

        this.loading = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error(err);
        this.erreur = 'Impossible de charger les offres.';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  estDisponible(offre: OffreStage): boolean {
    const now = new Date();

    const today =
      `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;

    return offre.statut === 'PUBLIEE' &&
      (!offre.dateLimite || offre.dateLimite >= today);
  }

  get offresFiltrees(): OffreStage[] {
    const q = this.recherche.toLowerCase().trim();

    return this.offres.filter(offre => {

      const correspond =
        (offre.titre ?? '').toLowerCase().includes(q) ||
        (offre.entreprise ?? '').toLowerCase().includes(q) ||
        (offre.domaine ?? '').toLowerCase().includes(q) ||
        (offre.localisation ?? '').toLowerCase().includes(q);

      const statut =
        !this.filtreStatut ||
        offre.statut === this.filtreStatut;

      return correspond && statut;
    });
  }

  get totalPubliees(): number {
    return this.offres.filter(
      o => o.statut === 'PUBLIEE'
    ).length;
  }

  get totalBrouillons(): number {
    return this.offres.filter(
      o => o.statut === 'BROUILLON'
    ).length;
  }

  get totalEntreprises(): number {
    return new Set(
      this.offres.map(o => o.entreprise)
    ).size;
  }

  get totalDomaines(): number {
    return new Set(
      this.offres.map(o => o.domaine)
    ).size;
  }

  publier(id: number): void {
    if (!this.auth.isStaff()) return;

    this.api.publierOffre(id).subscribe({
      next: () => this.chargerOffres(),
      error: (err) => {
        console.error(err);
        this.erreur = 'Erreur lors de la publication.';
        this.cdr.detectChanges();
      }
    });
  }

  supprimer(id: number): void {
    if (!this.auth.isStaff()) return;

    if (!confirm('Supprimer cette offre de stage ?')) {
      return;
    }

    this.api.supprimerOffre(id).subscribe({
      next: () => this.chargerOffres(),
      error: (err) => {
        console.error(err);
        this.erreur = 'Impossible de supprimer cette offre.';
        this.cdr.detectChanges();
      }
    });
  }
}