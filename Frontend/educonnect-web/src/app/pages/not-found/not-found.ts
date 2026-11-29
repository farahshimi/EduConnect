import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <div class="page">
      <div class="card card-pad empty">
        <span class="badge badge-danger">404</span>
        <h1>Page introuvable</h1>
        <p class="muted">Cette page n'existe pas ou a été déplacée.</p>
        <a class="btn btn-primary" routerLink="/dashboard">Retour au tableau de bord</a>
      </div>
    </div>
  `
})
export class NotFoundPage {}
