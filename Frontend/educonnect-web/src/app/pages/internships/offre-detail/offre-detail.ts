import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { InternshipApi } from '../../../core/internship-api';
import { OffreStage } from '../../../core/internship.models';

@Component({
  selector: 'app-offre-detail',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './offre-detail.html',
  styleUrl: './offre-detail.scss'
})
export class OffreDetail implements OnInit {

  offre: OffreStage | null = null;
  loading = true;
  erreur = '';

  constructor(
    private route: ActivatedRoute,
    private api: InternshipApi,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));

    if (!Number.isInteger(id) || id <= 0) {
      this.erreur = 'Identifiant invalide.';
      this.loading = false;
      return;
    }

    this.api.consulterOffre(id).subscribe({
      next: (data) => {
        this.offre = data;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Impossible de charger cette offre.';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }
}