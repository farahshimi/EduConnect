# Accès et identité

Le realm de démonstration educonnect fournit deux clients publics pour les interfaces, educonnect-web et educonnect-frontend. Origines autorisées respectives http://localhost:4200 et http://localhost:5173. Les redirections et retours de déconnexion restent limités à ces origines. Flux standard avec PKCE S256. Flux implicite et direct access grants désactivés. Pas de secret de client dans les SPA.

## Connexion depuis Swagger

Ouvrir [Swagger de la Gateway](http://localhost:8090/swagger-ui/index.html) et choisir Exam, Student, Club, Internship ou Smart Analytics. Dans **Authorize**, utiliser une seule des deux options.

- **keycloak** ouvre la connexion Keycloak. Garder `educonnect-swagger`, laisser le secret vide, garder `openid` coché et cliquer sur **Authorize** dans ce bloc. Autoriser la fenêtre contextuelle et se connecter. Une session Keycloak active peut éviter une nouvelle saisie.
- **bearerAuth** accepte un jeton d’accès dans **Value**, sans le préfixe `Bearer`. Cliquer sur **Authorize** dans ce bloc.

Fermer la fenêtre et lancer **Try it out** puis **Execute**. Un 401 après expiration nécessite une nouvelle autorisation. Utiliser **Logout**, fermer la fenêtre avec **Close**, puis rouvrir **Authorize**. Cette fermeture évite de réutiliser un code déjà consommé. On peut aussi actualiser la page Swagger avant de se reconnecter. Le bouton efface l’autorisation Swagger et laisse la session Keycloak active. Pour changer de compte, terminer la session Keycloak ou ouvrir une fenêtre privée. Un 403 signale des droits insuffisants.

Le client public `educonnect-swagger` utilise le flux Authorization Code avec PKCE S256. Son unique origine est `GATEWAY_PUBLIC_URL` et le retour exact est `/swagger-ui/oauth2-redirect.html` sur cette origine. Le jeton contient l’audience `educonnect-api` et conserve les rôles de l’utilisateur. Les redirections ne couvrent pas les ports internes des microservices.

Une installation locale neuve importe ce client. Pour un realm local déjà initialisé, exécuter une seule fois `node --env-file=.env scripts/register-swagger.cjs` depuis la racine avec le mot de passe administrateur local actuel. Le script vérifie un client existant sans le remplacer. Pour un autre environnement, provisionner le client avec sa propre origine HTTPS.

```mermaid
sequenceDiagram
  participant U as Navigateur
  participant K as Keycloak
  participant G as Gateway
  participant S as API
  U->>K: Autorisation avec challenge PKCE
  K-->>U: Code
  U->>K: Code et vérificateur
  K-->>U: Jetons
  U->>G: Authorization Bearer
  G->>G: Signature, issuer et audience
  G->>S: JWT original
  S->>S: Vérifier JWT, rôles et propriété
  S-->>U: Réponse via Gateway
```

Issuer public `http://localhost:8180/realms/educonnect`. Les conteneurs lisent le JWKS via `http://keycloak:8080/realms/educonnect/protocol/openid-connect/certs`. Les mappers des trois clients ajoutent l'audience educonnect-api aux jetons d'accès. Un ancien realm persistant doit recevoir ces mappers avant bascule. Les API utilisent les rôles du realm. Analytics contrôle aussi azp et le type Bearer. Les JWT Keycloak d'Angular restent en mémoire. Les deux applications renouvellent le jeton avant les requêtes privées. Le mode local HMAC d'Exam est distinct, désactivé en Compose.

## Matrice observée

A = ADMIN, E = ENSEIGNANT, R = RESPONSABLE_UNIVERSITAIRE, S = étudiant de démonstration avec STUDENT et ETUDIANT. Le rôle ETUDIANT est nécessaire pour Exam. Les chemins sont relatifs au service concerné. Les créations avec corps vide attendent 400 lorsque le rôle est accepté, 403 sinon.

|Endpoint|Méthode|Rôles autorisés|Attendu|Obtenu|
|---|---|---|---|---|
|Student /api/etudiants|GET|A E R|Sans JWT ou invalide 401, S 403, personnel 200|401, 403, 200|
|Student /api/etudiants/{id} et dossier|GET|A E R, S propriétaire|1 pour S 200, fiche 2 interdite 403|200, 403 via Gateway et 403 direct pour fiche 2|
|Student /api/etudiants|POST|A R|A 201, E 403, R corps vide 400|201, 403, 400|
|Student /api/dossiers/{id}|PUT DELETE|A R|200 puis 204|A 200 puis 204|
|Club /api/clubs|GET|Public|200|200|
|Club /api/clubs|POST|A|201, S 403|201, 403|
|Club /api/adhesions|POST|A ou S propriétaire|201, autre étudiant 403, doublon 409|201, 403, 409|
|Club /api/adhesions|GET|A|200, E R 403|200, 403|
|Club /api/adhesions/{id}/statut|PATCH|A|200|200|
|Club /api/clubs/stats|GET|A E R|200, S 403|200, 403|
|Exam /api/examens|GET|A E R S, classe filtrée|200|200 A et S avec dossier|
|Exam /api/examens|POST|A E|201, R S 403, E corps vide 400|201, 403, 400|
|Exam /api/resultats|POST|A E|201|201 A|
|Exam /api/resultats/{id}/publier|PATCH|A E|200|200 A|
|Exam /api/resultats/etudiant/{id}|GET|A E R ou S propriétaire après publication|S 200 ou 403|200, 403|
|Internship /api/offres/{id}|GET|Authentifié, brouillon réservé au personnel|S brouillon 403|403|
|Internship /api/offres|POST|A R|A 200, S 403|200, 403|
|Internship /api/candidatures|GET|A R, S propriétaire|R 200, E 403|200, 403|
|Internship /api/candidatures/offre/{id}|POST|S|200, doublon 409|200, 409|
|Analytics /api/analytics/dashboard|GET|A E R|200, S 403, anonyme 401|200, 403, 401|
|Analytics /api/analytics/reports|GET|A E R|200|200 A|

Les comptes et mots de passe du fichier d'import sont des exemples publics. Les utilisateurs enseignant et responsable sont marqués temporaires dans le JSON. Tester les comptes sur un realm de démo isolé. Le compte student reçoit studentId=1, sans création automatique de fiche. Cette association fixe est impropre à la production. Vérifier la correspondance d'identité avant toute ouverture.

## Limites

Le mode start-dev, HTTP, les valeurs de repli Compose, les consoles locales, OpenAPI et la base embarquée de Keycloak sont destinés à une machine de démonstration. Pour une exploitation réelle, remplacer les comptes et secrets de démo, utiliser TLS, un stockage Keycloak adapté, un réseau privé et contrôler l'accès à Eureka et Config. La vérification n'inclut ni rotation JWKS, ni expiration forcée en navigateur, ni examen exhaustif de tous les couples ressource/rôle. Les tests ne consignent pas les JWT.
