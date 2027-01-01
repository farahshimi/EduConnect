export type TypeExamen = 'PARTIEL' | 'FINAL' | 'RATTRAPAGE';
export type StatutPublication = 'NON_PUBLIE' | 'PUBLIE';
export type Role = 'ETUDIANT' | 'ENSEIGNANT' | 'ADMIN' | 'RESPONSABLE_UNIVERSITAIRE';

export interface Examen {
  idExamen: number;
  matiere: string;
  dateExamen: string;
  heureDebut: string;
  dureeMinutes: number;
  heureFin: string;
  salle: string;
  classe: string;
  typeExamen: TypeExamen;
}

export interface EtudiantExamensResponse {
  etudiantId: number;
  classe: string;
  examens: Examen[];
}

export interface AdhesionClubAcceptee {
  eventId: string;
  adhesionId: number;
  clubId: number;
  etudiantId: number;
  dateAcceptation: string;
}

export interface ExamenRequest {
  matiere: string;
  dateExamen: string;
  heureDebut: string;
  dureeMinutes: number;
  salle: string;
  classe: string;
  typeExamen: TypeExamen;
}

export interface Resultat {
  idResultat: number;
  examenId: number;
  matiere: string;
  classe: string;
  dateExamen: string;
  etudiantId: number;
  note: number;
  statutPublication: StatutPublication;
  datePublication: string | null;
}

export interface ResultatRequest {
  examenId: number;
  etudiantId: number;
  note: number;
}

export interface StatistiquesExamen {
  examenId: number;
  matiere: string;
  classe: string;
  dateExamen: string;
  typeExamen: TypeExamen;
  nombreResultats: number;
  nombreResultatsPublies: number;
  moyenne: number | null;
  moyennePubliee: number | null;
  nombreReussis: number;
  nombreEchoues: number;
  tauxReussite: number | null;
  noteMin: number | null;
  noteMax: number | null;
}

export interface StatistiquesGlobales {
  nombreExamens: number;
  nombreExamensAVenir: number;
  nombreResultats: number;
  nombreResultatsPublies: number;
  moyenneGlobale: number | null;
  moyennePubliee: number | null;
  nombreReussis: number;
  tauxReussiteGlobal: number | null;
  repartitionParType: Record<TypeExamen, number>;
}

export interface ApiError {
  timestamp?: string;
  status?: number;
  code?: string;
  message?: string;
  path?: string;
  details?: Record<string, unknown>;
}

export interface ExamenFilters {
  matiere?: string;
  classe?: string;
  date?: string;
  type?: TypeExamen | '';
  q?: string;
}

export type StatutDossier = 'ACTIF' | 'SUSPENDU' | 'DIPLOME';

export interface Etudiant {
  idEtudiant: number;
  matricule: string;
  nom: string;
  prenom: string;
  email: string;
  telephone: string | null;
  dateNaissance: string | null;
  keycloakId: string | null;
  dossierAcademique?: DossierAcademique | null;
}

export interface EtudiantRequest {
  matricule: string;
  nom: string;
  prenom: string;
  email: string;
  telephone: string | null;
  dateNaissance: string | null;
  keycloakId: string | null;
}

export interface DossierAcademique {
  idDossier: number;
  niveau: string;
  specialite: string;
  classe: string;
  anneeUniversitaire: string;
  statut: StatutDossier;
  etudiant?: Etudiant;
}

export interface DossierAcademiqueRequest {
  niveau: string;
  specialite: string;
  classe: string;
  anneeUniversitaire: string;
  statut: StatutDossier;
}
