# Exam Service (MS3) — EduConnect

Microservice de gestion des **examens** et des **résultats d'examens** du projet
EduConnect.

- **Port** : `8083`
- **Base de données** : **H2** sur volume en Docker, en mémoire pour les tests
- **Stack** : Java 21 / Spring Boot 4.1.3 / Spring Cloud 2025.1.5 / Spring Security 7.1.3 / OpenFeign / Spring Cloud Gateway / RabbitMQ / OpenAPI (springdoc 3.2.1) / JUnit 5 + Mockito + Spring Boot Test

## Organisation du code

Dans src/main/java/tn/esprit/educonnect/examservice, chaque couche a une responsabilité.

- **feign/StudentClient.java** déclare les appels HTTP vers le nom logique student-service.
- **dto/EtudiantDto.java** et **dto/DossierAcademiqueDto.java** ne lisent que les champs nécessaires. **dto/StudentInfo.java** représente l’identité métier vérifiée.
- **service/StudentDirectoryService.java** vérifie les classes et traduit les erreurs distantes. Les règles restent dans la couche service.
- **config/FeignSecurityConfig.java** transmet le JWT. Les DTO distants ne sont pas des entités JPA.
- **controller**, **service**, **repository**, **entity** et **mapper** conservent leurs rôles pour Exam et Résultat.

L’ancien package client regroupait le contrat réseau, des projections de données et un service métier. La séparation demandée permet d’identifier ces responsabilités directement dans l’arborescence. Spring permet les deux organisations.

## Fonctionnalités

- Création, consultation, modification, suppression d'un examen.
- Filtres de recherche : `matiere`, `classe`, `date`, `type`, `q` / `recherche`.
- Accès restreint : un étudiant ne voit que les examens de **sa propre classe**.
- Détection de **conflit de salle** (chevauchement d'intervalles, durée prise en
  compte, examen en cours de modification exclu) → **HTTP 409** (`CONFLIT_SALLE`).

- Saisie, modification, publication des notes (`POST/PUT /api/resultats`,
  `PATCH /api/resultats/{id}/publier`).
- Publication **par résultat** : un résultat déjà publié est idempotent
  (pas de second événement).
- Modification d'un résultat **publié** → **409** (`RESULTAT_DEJA_PUBLIE`).
- Résultat non publié → invisible pour l'étudiant (**403** `RESULTAT_NON_PUBLIE`).
- Doublon étudiant/examen → **409** (`RESULTAT_DUPLIQUE`).

- Statistiques **par examen** : `GET /api/examens/{id}/statistiques`.

- Émission de l'événement `ResultatPublie` vers RabbitMQ (topic
  `educonnect.exchange`, routing key `resultat.publie`, queue
  `analytics.resultat-publie.queue`) via un pattern **outbox + retry** : la
  publication ne bloque jamais la réponse HTTP et reste idempotent
  (clé `eventId`).

## API — endpoints MS3 (surface exacte)

Base : `/api`

### Examens

| Méthode | Chemin | Rôles | Description |
|---|---|---|---|
| GET | `/api/examens` | ETUDIANT, ENSEIGNANT, ADMIN, RESPONSABLE_UNIVERSITAIRE | Liste / filtres |
| GET | `/api/examens/{id}` | ETUDIANT, ENSEIGNANT, ADMIN, RESPONSABLE_UNIVERSITAIRE | Consultation |
| POST | `/api/examens` | ENSEIGNANT, ADMIN | Planification |
| PUT | `/api/examens/{id}` | ENSEIGNANT, ADMIN | Modification |
| DELETE | `/api/examens/{id}` | ENSEIGNANT, ADMIN | Suppression (cascade locale des résultats) |
| GET | `/api/examens/{id}/statistiques` | ENSEIGNANT, ADMIN, RESPONSABLE_UNIVERSITAIRE | Statistiques |

### Résultats

| Méthode | Chemin | Rôles | Description |
|---|---|---|---|
| POST | `/api/resultats` | ENSEIGNANT, ADMIN | Saisir une note |
| PUT | `/api/resultats/{id}` | ENSEIGNANT, ADMIN | Modifier une note non publiée |
| PATCH | `/api/resultats/{id}/publier` | ENSEIGNANT, ADMIN | Publier un résultat |
| GET | `/api/resultats/etudiant/{id}` | ETUDIANT, ENSEIGNANT, ADMIN, RESPONSABLE_UNIVERSITAIRE | Résultats d'un étudiant |
| GET | `/api/resultats/{id}` | ETUDIANT, ENSEIGNANT, ADMIN, RESPONSABLE_UNIVERSITAIRE | Consulter un résultat |

> **Note** : il n'existe pas d'endpoint « publier tous les résultats d'un
> examen » ; la publication est réalisée examen par examen (résultat par
> résultat).

## Exemples

### Token de développement (profil `dev`)

```
POST /api/dev/token
Content-Type: application/json

{
  "username": "prof.dev",
  "role": "ENSEIGNANT",
  "etudiantId": 10,
  "classe": "GL3-A"
}
```

Réponse :

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "role": "ENSEIGNANT",
  "etudiantId": 10,
  "classe": "GL3-A"
}
```

### Création d'examen

```
POST /api/examens
Authorization: Bearer <token>
Content-Type: application/json

{
  "matiere": "Architecture des microservices",
  "dateExamen": "2026-12-15",
  "heureDebut": "09:00:00",
  "dureeMinutes": 120,
  "salle": "Amphi A",
  "classe": "GL3-A",
  "typeExamen": "PARTIEL"
}
```

### Saisie d'une note

```
POST /api/resultats
Authorization: Bearer <token>
Content-Type: application/json

{
  "examenId": 1,
  "etudiantId": 10,
  "note": 14.5
}
```

### Publication d'un résultat

```
PATCH /api/resultats/1/publier
Authorization: Bearer <token>
```

### Statistiques d'un examen

```
GET /api/examens/1/statistiques
Authorization: Bearer <token>
```

## Lancement et tests

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev   # mode dev (H2 + JWT HMAC)
mvn spring-boot:run                                  # après Config Server, mode Keycloak
mvn test                                             # tests unitaires + intégration
```

## Documentation complémentaire

- `postman/ExamService.postman_collection.json` : collection Postman avec
  exemples de requêtes (token dev, examens, résultats, statistiques, conflit).
- `Dockerfile` : image Docker du service.
- [Configuration distante Exam](../config-repo/exam-service.properties) et [guide Config Server et Swagger](../../Documentation/CONFIG_SERVER.md).
- `src/main/resources/application.yml` conserve le nom, l’import et les paramètres locaux de démarrage.
- `src/main/resources/application-dev.yml` : configuration développement.
- `src/main/resources/application-test.yml` : configuration tests.

## Tests

- Unitaires : `ExamenServiceTest`, `ResultatServiceTest`, `StatistiquesServiceTest`, `StudentIdentityServiceTest`, `StudentDirectoryServiceTest`, `RabbitResultatEventPublisherTest`.
- Intégration : `ExamenControllerIntegrationTest`, `ResultatControllerIntegrationTest`, `StatistiquesControllerIntegrationTest`, `AbstractIntegrationTest`.

Résultat : **77 tests, 0 échec, 0 erreur**.
