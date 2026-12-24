import { Routes } from '@angular/router';
import { authGuard, staffGuard } from './core/auth.guards';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./pages/login/login').then((m) => m.LoginPage)
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/shell/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        loadComponent: () => import('./pages/dashboard/dashboard').then((m) => m.DashboardPage)
      },
      {
        path: 'etudiants',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./pages/etudiants/etudiants-list').then((m) => m.EtudiantsListPage)
      },
      {
        path: 'etudiants/nouveau',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./pages/etudiants/etudiant-form').then((m) => m.EtudiantFormPage)
      },
      {
        path: 'etudiants/:id/modifier',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./pages/etudiants/etudiant-form').then((m) => m.EtudiantFormPage)
      },
      {
        path: 'etudiants/:id',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./pages/etudiants/etudiant-detail').then((m) => m.EtudiantDetailPage)
      },
      {
        path: 'examens',
        loadComponent: () =>
          import('./pages/examens/examens-list').then((m) => m.ExamensListPage)
      },
      {
        path: 'examens/nouveau',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./pages/examens/examen-form').then((m) => m.ExamenFormPage)
      },
      {
        path: 'examens/:id',
        loadComponent: () =>
          import('./pages/examens/examen-detail').then((m) => m.ExamenDetailPage)
      },
      {
        path: 'examens/:id/modifier',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./pages/examens/examen-form').then((m) => m.ExamenFormPage)
      },
      {
        path: 'resultats',
        loadComponent: () =>
          import('./pages/resultats/resultats').then((m) => m.ResultatsPage)
      },
      {
        path: 'statistiques',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./pages/statistiques/statistiques').then((m) => m.StatistiquesPage)
      },
      {
        path: '**',
        loadComponent: () =>
          import('./pages/not-found/not-found').then((m) => m.NotFoundPage)
      }
    ]
  },
  { path: '**', redirectTo: '' }
];
