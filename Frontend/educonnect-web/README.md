# EduConnect Web (Frontend Angular)

Frontend Angular du projet **EduConnect** — application web portail étudiant /
personnel pour le domaine **Examens (MS3)**.

- **Stack** : Angular 21, TypeScript, Angular Material-free UI custom (CSS),
  Reactive Forms, Signals, Angular Router, RxJS HTTP (via `HttpClient`).
- **Build** : `npm run build` → bundle de production dans `dist/educonnect-web`.

## Démarrage

```bash
npm install
npm start        # ng serve -> http://localhost:4200
```

## Configuration

`src/environments/environment.ts` :

- `apiBaseUrl` : `http://localhost:8083` (base URL du Exam Service derrière le
  gateway ou en direct).

Modes d'authentification disponibles dans `AuthService` :

- **Dev** : jeton HMAC via le backend (`POST /api/dev/token`) avec le profil dev.
- **Keycloak** : authentification via `keycloak-js` (`keycloak-js@26.2.0`).

## Fonctionnalités

- Connexion / déconnexion.
- Tableau de bord (examens, résultats, indicateurs).
- Gestion des examens : liste, création, modification, suppression, détail, statistiques.
- Gestion des résultats : saisie des notes, modification (pré-publication),
  publication, consultation (étudiant : ses propres résultats publiés uniquement).
- Affichage des statistiques par examen (agrégation côté client des indicateurs
  globaux à partir de `/api/examens/{id}/statistiques`).

## API backend consommée

L'application n'utilise que les endpoints suivants du Exam Service (MS3) :

- `GET /api/examens`
- `GET /api/examens/{id}`
- `POST /api/examens`
- `PUT /api/examens/{id}`
- `DELETE /api/examens/{id}`
- `GET /api/examens/{id}/statistiques`
- `POST /api/resultats`
- `PUT /api/resultats/{id}`
- `PATCH /api/resultats/{id}/publier`
- `GET /api/resultats/etudiant/{id}`
- `GET /api/resultats/{id}`

## Tests et build

```bash
npm run test      # tests unitaires (Vitest via Angular)
npm run build     # build de production
```
