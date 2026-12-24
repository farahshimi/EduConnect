import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { InternshipApi } from '../../../core/internship-api';
import { OffreStage } from '../../../core/internship.models';

@Component({
  selector: 'app-offre-form',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './offre-form.html',
  styleUrl: './offre-form.scss'
})
export class OffreForm implements OnInit {

  modeModification = false;
  id: number | null = null;
  loading = false;
  saving = false;
  erreur = '';

  offre: OffreStage = {
    titre: '',
    entreprise: '',
    description: '',
    domaine: '',
    localisation: '',
    dureeMois: 3,
    dateLimite: ''
  };

  constructor(
    private api: InternshipApi,
    private route: ActivatedRoute,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    const paramId = this.route.snapshot.paramMap.get('id');

    if (paramId !== null) {
      this.modeModification = true;
      this.id = Number(paramId);

      if (!Number.isInteger(this.id) || this.id <= 0) {
        this.erreur = 'Identifiant invalide.';
        return;
      }

      this.chargerOffre();
    }
  }

  chargerOffre(): void {
    if (this.id === null) return;

    this.loading = true;

    this.api.consulterOffre(this.id).subscribe({
      next: (data) => {
        this.offre = data;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error(err);
        this.erreur = 'Impossible de charger cette offre.';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  enregistrer(form: NgForm): void {
    if (form.invalid || this.saving || this.loading) return;

    if (this.modeModification &&
        (this.id === null ||
         !Number.isInteger(this.id) ||
         this.id <= 0 ||
         this.offre.idOffre !== this.id)) {
      this.erreur = 'Impossible de modifier cette offre.';
      return;
    }

    this.saving = true;
    this.erreur = '';

    const requete = this.modeModification && this.id !== null
      ? this.api.modifierOffre(this.id, this.offre)
      : this.api.creerOffre(this.offre);

    requete.subscribe({
      next: () => {
        this.saving = false;
        this.router.navigate(['/internships']);
      },
      error: (err) => {
        console.error(err);
        this.erreur = 'Impossible d’enregistrer cette offre.';
        this.saving = false;
        this.cdr.detectChanges();
      }
    });
  }
}