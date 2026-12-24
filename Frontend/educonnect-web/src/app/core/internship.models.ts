export interface OffreStage {
  idOffre?: number;
  titre: string;
  entreprise: string;
  description: string;
  domaine: string;
  localisation: string;
  dureeMois: number;
  dateLimite: string;
  statut?: string;
}

export interface CandidatureStage {
  idCandidature?: number;
  etudiantId: number;
  dateCandidature?: string;
  cvUrl: string;
  statut?: string;
  offreStage?: OffreStage;
}