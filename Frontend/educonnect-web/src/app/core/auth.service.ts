import { computed, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map, tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';
import { Role } from './models';

export interface AuthSession {
  accessToken: string;
  username: string;
  roles: string[];
  etudiantId: number | null;
  classe: string | null;
  mode: 'dev' | 'keycloak';
}

export interface DevLoginRequest {
  username: string;
  role: Role;
  etudiantId?: number;
  classe?: string;
}

interface DevTokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  role: string;
  etudiantId?: number;
  classe?: string;
}

interface JwtPayload {
  exp?: number;
  sub?: string;
  preferred_username?: string;
  etudiantId?: number | string;
  studentId?: number | string;
  classe?: string;
  roles?: string[];
  realm_access?: { roles?: string[] };
}

const STORAGE_KEY = 'educonnect.exam.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly _session = signal<AuthSession | null>(this.loadSession());
  private keycloak: Keycloak | null = null;
  private keycloakInitialized = false;

  readonly session = this._session.asReadonly();
  readonly token = computed(() => this._session()?.accessToken ?? null);
  readonly username = computed(() => this._session()?.username ?? '');
  readonly roles = computed(() => this._session()?.roles ?? []);
  readonly etudiantId = computed(() => this._session()?.etudiantId ?? null);
  readonly classe = computed(() => this._session()?.classe ?? null);
  readonly mode = computed(() => this._session()?.mode ?? environment.authMode);
  readonly isAuthenticated = computed(() => this._session() !== null);
  readonly isStaff = computed(() =>
    this.roles().some((role) =>
      ['ENSEIGNANT', 'ADMIN', 'RESPONSABLE_UNIVERSITAIRE'].includes(role)
    )
  );
  readonly isStudent = computed(() => this.roles().includes('ETUDIANT') && !this.isStaff());

  constructor(private readonly http: HttpClient) {}

  /**
   * Initialise Keycloak au démarrage lorsque le mode d'authentification est
   * "keycloak". En mode dev, la méthode ne fait rien.
   */
  async initialize(): Promise<void> {
    if (environment.authMode !== 'keycloak' || this.keycloakInitialized) {
      return;
    }
    this.keycloakInitialized = true;
    const keycloak = new Keycloak(environment.keycloak);
    this.keycloak = keycloak;
    try {
      const authenticated = await keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false
      });
      if (authenticated && keycloak.token) {
        this.setSession(this.sessionFromKeycloak(keycloak));
      }
    } catch (error) {
      console.error('Initialisation Keycloak impossible', error);
    }
  }

  loginDev(request: DevLoginRequest): Observable<AuthSession> {
    return this.http
      .post<DevTokenResponse>(`${environment.apiBaseUrl}/api/dev/token`, request)
      .pipe(
        map((response) => this.sessionFromToken(response.accessToken, 'dev')),
        tap((session) => this.setSession(session))
      );
  }

  async loginKeycloak(): Promise<void> {
    if (environment.authMode !== 'keycloak') {
      return;
    }
    if (!this.keycloak) {
      await this.initialize();
    }
    await this.keycloak?.login({ redirectUri: window.location.origin });
  }

  logout(): void {
    if (environment.authMode === 'keycloak' && this.keycloak) {
      void this.keycloak.logout({ redirectUri: window.location.origin });
    }
    this.clearSession();
  }

  hasRole(role: Role | string): boolean {
    const normalise = role.startsWith('ROLE_') ? role.substring(5) : role;
    return this.roles().includes(normalise.toUpperCase());
  }

  clearSession(): void {
    this._session.set(null);
    localStorage.removeItem(STORAGE_KEY);
  }

  private setSession(session: AuthSession): void {
    this._session.set(session);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  }

  private loadSession(): AuthSession | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return null;
    }
    try {
      const session = JSON.parse(raw) as AuthSession;
      const payload = this.decodePayload(session.accessToken);
      if (payload.exp && payload.exp * 1000 <= Date.now()) {
        localStorage.removeItem(STORAGE_KEY);
        return null;
      }
      return session;
    } catch {
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }
  }

  private sessionFromKeycloak(keycloak: Keycloak): AuthSession {
    const token = keycloak.token ?? '';
    return this.sessionFromToken(token, 'keycloak');
  }

  private sessionFromToken(token: string, mode: 'dev' | 'keycloak'): AuthSession {
    const payload = this.decodePayload(token);
    const realmRoles = payload.realm_access?.roles ?? [];
    const directRoles = payload.roles ?? [];
    const roles = [...new Set([...realmRoles, ...directRoles])]
      .map((role) => role.replace(/^ROLE_/i, '').toUpperCase())
      .filter((role) => role.length > 0);

    return {
      accessToken: token,
      username: payload.preferred_username ?? payload.sub ?? 'utilisateur',
      roles,
      etudiantId: this.toNumber(payload.etudiantId ?? payload.studentId),
      classe: payload.classe ?? null,
      mode
    };
  }

  private decodePayload(token: string): JwtPayload {
    const segment = token.split('.')[1];
    if (!segment) {
      return {};
    }
    const base64 = segment.replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
    const decoded = decodeURIComponent(
      Array.from(atob(padded))
        .map((char) => `%${char.charCodeAt(0).toString(16).padStart(2, '0')}`)
        .join('')
    );
    return JSON.parse(decoded) as JwtPayload;
  }

  private toNumber(value: number | string | undefined): number | null {
    if (value === undefined || value === null || value === '') {
      return null;
    }
    const parsed = Number(value);
    return Number.isFinite(parsed) ? parsed : null;
  }
}
