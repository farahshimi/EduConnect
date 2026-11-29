import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { environment } from '../../../environments/environment';
import { messageErreur } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { Role } from '../../core/models';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class LoginPage {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  protected readonly environment = environment;
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    username: ['prof.dev', [Validators.required, Validators.minLength(2)]],
    role: ['ENSEIGNANT' as Role, [Validators.required]],
    etudiantId: ['10'],
    classe: ['GL3-A']
  });

  constructor() {
    if (this.auth.isAuthenticated()) {
      void this.router.navigate(['/dashboard']);
    }
  }

  protected isStudentRole(): boolean {
    return this.form.controls.role.value === 'ETUDIANT';
  }

  protected useAccount(role: Role, username: string, etudiantId?: number, classe?: string): void {
    this.form.patchValue({
      role,
      username,
      etudiantId: etudiantId !== undefined ? String(etudiantId) : '',
      classe: classe ?? ''
    });
    this.error.set(null);
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    let etudiantId: number | undefined;
    if (value.role === 'ETUDIANT') {
      etudiantId = Number(value.etudiantId);
      if (!Number.isInteger(etudiantId) || etudiantId <= 0) {
        this.error.set("L'identifiant étudiant doit être un entier positif.");
        return;
      }
      if (!value.classe.trim()) {
        this.error.set('La classe est obligatoire pour un étudiant.');
        return;
      }
    }

    this.loading.set(true);
    this.error.set(null);

    this.auth
      .loginDev({
        username: value.username.trim(),
        role: value.role,
        etudiantId,
        classe: value.role === 'ETUDIANT' ? value.classe.trim() : undefined
      })
      .subscribe({
        next: () => {
          this.loading.set(false);
          void this.router.navigate(['/dashboard']);
        },
        error: (error: unknown) => {
          this.loading.set(false);
          this.error.set(messageErreur(error, 'Connexion impossible.'));
        }
      });
  }

  protected async loginKeycloak(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      await this.auth.loginKeycloak();
    } catch (error: unknown) {
      this.loading.set(false);
      this.error.set(messageErreur(error, 'Connexion Keycloak impossible.'));
    }
  }
}
