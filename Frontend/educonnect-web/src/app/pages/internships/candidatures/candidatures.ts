import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { InternshipApi } from '../../../core/internship-api';
import { CandidatureStage, OffreStage } from '../../../core/internship.models';
import { AuthService } from '../../../core/auth.service';

@Component({
  selector: 'app-candidatures',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './candidatures.html',
  styleUrl: './candidatures.scss'
})
export class Candidatures implements OnInit {

  candidatures: CandidatureStage[] = [];
  offres: OffreStage[] = [];

  loading = true;
  saving = false;
  decisionEnCours = false;
  erreur = '';
  succes = '';

  afficherFormulaire = false;
  candidatureSelectionnee: CandidatureStage | null = null;
  idModification: number | null = null;

  offreId: number | null = null;
  etudiantId: number | null = null;
  cvUrl = '';

  constructor(
    private api: InternshipApi,
    private cdr: ChangeDetectorRef,
    private route: ActivatedRoute,
    public auth: AuthService
  ) {}

  ngOnInit(): void {
    this.chargerCandidatures();
    this.chargerOffres();
  }

  chargerCandidatures(): void {
    this.loading = true;

    this.api.listerCandidatures().subscribe({
      next: (data) => {

        if (this.auth.isStaff()) {
          this.candidatures = data;
        } else if (this.auth.isStudent()) {
          const id = this.auth.etudiantId();

          this.candidatures = id !== null
            ? data.filter(c => c.etudiantId === id)
            : [];
        } else {
          this.candidatures = [];
        }

        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Impossible de charger les candidatures.';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  chargerOffres(): void {
    this.api.listerOffres().subscribe({
      next: (data) => {
        const now = new Date();

        const today =
          `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;

        this.offres = data.filter(o =>
          o.statut === 'PUBLIEE' &&
          (!o.dateLimite || o.dateLimite >= today)
        );

        const paramId = this.route.snapshot.queryParamMap.get('offreId');

        if (paramId && this.auth.isStudent()) {
          const id = Number(paramId);

          if (this.offres.some(o => o.idOffre === id)) {
            this.nouvelleCandidature(id);
          } else {
            this.erreur = 'Cette offre n’est plus disponible.';
          }
        }

        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Impossible de charger les offres.';
        this.cdr.detectChanges();
      }
    });
  }

  // ==========================
  // Statistiques
  // ==========================

  get totalEnAttente(): number {
    return this.candidatures.filter(
      c => c.statut === 'EN_ATTENTE'
    ).length;
  }

  get totalAcceptees(): number {
    return this.candidatures.filter(
      c => c.statut === 'ACCEPTEE'
    ).length;
  }

  get totalRefusees(): number {
    return this.candidatures.filter(
      c => c.statut === 'REFUSEE'
    ).length;
  }

  // ==========================
  // Permissions
  // ==========================

  estProprietaire(c: CandidatureStage): boolean {
    return this.auth.isStudent() &&
      this.auth.etudiantId() !== null &&
      c.etudiantId === this.auth.etudiantId();
  }

  // ==========================
  // Nouvelle candidature
  // ==========================

  nouvelleCandidature(offreId: number | null = null): void {
    if (!this.auth.isStudent()) return;

    this.idModification = null;
    this.offreId = offreId;
    this.etudiantId = this.auth.etudiantId();
    this.cvUrl = '';
    this.erreur = '';
    this.succes = '';
    this.candidatureSelectionnee = null;

    if (this.etudiantId === null) {
      this.erreur = 'Identifiant étudiant introuvable.';
      return;
    }

    this.afficherFormulaire = true;
  }

  // ==========================
  // Consulter
  // ==========================

  consulter(id: number): void {

    const candidature = this.candidatures.find(
      c => c.idCandidature === id
    );

    if (!candidature) return;

    if (!this.auth.isStaff() &&
        !this.estProprietaire(candidature)) {
      return;
    }

    this.erreur = '';
    this.afficherFormulaire = false;

    this.api.consulterCandidature(id).subscribe({
      next: (data) => {

        if (this.auth.isStaff() || this.estProprietaire(data)) {
          this.candidatureSelectionnee = data;
        }

        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Candidature introuvable.';
        this.cdr.detectChanges();
      }
    });
  }

  // ==========================
  // Modifier
  // ==========================

  modifier(c: CandidatureStage): void {

    if (!this.estProprietaire(c) ||
        c.statut !== 'EN_ATTENTE' ||
        !c.idCandidature) {
      return;
    }

    this.idModification = c.idCandidature;
    this.offreId = c.offreStage?.idOffre ?? null;
    this.etudiantId = this.auth.etudiantId();
    this.cvUrl = c.cvUrl;
    this.erreur = '';
    this.succes = '';
    this.candidatureSelectionnee = null;
    this.afficherFormulaire = true;
  }

  // ==========================
  // Enregistrer
  // ==========================

  enregistrer(): void {

    if (!this.auth.isStudent() ||
        this.saving ||
        !this.cvUrl.trim()) {
      return;
    }

    this.etudiantId = this.auth.etudiantId();

    if (this.etudiantId === null ||
        !Number.isInteger(this.etudiantId) ||
        this.etudiantId <= 0) {
      this.erreur = 'Identifiant étudiant invalide.';
      return;
    }

    try {
      const url = new URL(this.cvUrl.trim());

      if (!['http:', 'https:'].includes(url.protocol)) {
        throw new Error();
      }
    } catch {
      this.erreur = 'Veuillez saisir une URL de CV valide.';
      return;
    }

    this.erreur = '';
    this.succes = '';

    if (this.idModification === null) {

      if (!this.offreId ||
          !this.offres.some(o => o.idOffre === this.offreId)) {
        this.erreur = 'Veuillez sélectionner une offre disponible.';
        return;
      }

      const existe = this.candidatures.some(
        c => c.offreStage?.idOffre === this.offreId
      );

      if (existe) {
        this.erreur = 'Vous avez déjà postulé à cette offre.';
        return;
      }

    } else {

      const candidature = this.candidatures.find(
        c => c.idCandidature === this.idModification
      );

      if (!candidature ||
          !this.estProprietaire(candidature) ||
          candidature.statut !== 'EN_ATTENTE') {
        this.erreur = 'Modification non autorisée.';
        return;
      }
    }

    this.saving = true;

    const requete = this.idModification !== null
      ? this.api.modifierCandidature(
          this.idModification,
          this.cvUrl.trim()
        )
      : this.api.postuler(this.offreId!, {
          etudiantId: this.etudiantId,
          cvUrl: this.cvUrl.trim()
        });

    requete.subscribe({
      next: () => {
        this.succes = this.idModification !== null
          ? 'Candidature modifiée avec succès.'
          : 'Candidature envoyée avec succès.';

        this.saving = false;
        this.afficherFormulaire = false;
        this.chargerCandidatures();
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error(err);
        this.erreur = 'Impossible d’enregistrer la candidature.';
        this.saving = false;
        this.cdr.detectChanges();
      }
    });
  }

  // ==========================
  // Annuler
  // ==========================

  annuler(id: number): void {

    const candidature = this.candidatures.find(
      c => c.idCandidature === id
    );

    if (!candidature ||
        !this.estProprietaire(candidature) ||
        candidature.statut !== 'EN_ATTENTE') {
      return;
    }

    if (!confirm('Voulez-vous annuler cette candidature ?')) {
      return;
    }

    this.erreur = '';
    this.succes = '';

    this.api.annulerCandidature(id).subscribe({
      next: () => {
        this.succes = 'Candidature annulée avec succès.';
        this.candidatureSelectionnee = null;
        this.afficherFormulaire = false;
        this.chargerCandidatures();
      },
      error: () => {
        this.erreur = 'Impossible d’annuler cette candidature.';
        this.cdr.detectChanges();
      }
    });
  }

  // ==========================
  // Accepter - Staff
  // ==========================

  accepter(id: number): void {

    if (!this.auth.isStaff() || this.decisionEnCours) return;

    const candidature = this.candidatures.find(
      c => c.idCandidature === id
    );

    if (candidature?.statut !== 'EN_ATTENTE') return;

    if (!confirm('Accepter cette candidature ?')) return;

    this.erreur = '';
    this.succes = '';
    this.decisionEnCours = true;

    this.api.accepterCandidature(id).subscribe({
      next: () => {
        this.succes = 'Candidature acceptée avec succès.';
        this.candidatureSelectionnee = null;
        this.decisionEnCours = false;
        this.chargerCandidatures();
        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Impossible d’accepter cette candidature.';
        this.decisionEnCours = false;
        this.cdr.detectChanges();
      }
    });
  }

  // ==========================
  // Refuser - Staff
  // ==========================

  refuser(id: number): void {

    if (!this.auth.isStaff() || this.decisionEnCours) return;

    const candidature = this.candidatures.find(
      c => c.idCandidature === id
    );

    if (candidature?.statut !== 'EN_ATTENTE') return;

    if (!confirm('Refuser cette candidature ?')) return;

    this.erreur = '';
    this.succes = '';
    this.decisionEnCours = true;

    this.api.refuserCandidature(id).subscribe({
      next: () => {
        this.succes = 'Candidature refusée avec succès.';
        this.candidatureSelectionnee = null;
        this.decisionEnCours = false;
        this.chargerCandidatures();
        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Impossible de refuser cette candidature.';
        this.decisionEnCours = false;
        this.cdr.detectChanges();
      }
    });
  }

  fermerFormulaire(): void {
    this.afficherFormulaire = false;
    this.erreur = '';
  }
}