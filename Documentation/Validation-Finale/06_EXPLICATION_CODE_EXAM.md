# Expliquer Exam en suivant une requête

Point de repère pour chaque fichier Java ci-dessous, `Backend/exam-service/src/main/java/tn/esprit/educonnect/examservice/`. Les fichiers de configuration du module sont sous `Backend/exam-service/src/main/resources/`. Commencer avec une demande concrète, par exemple « publier le résultat 9 », et suivre le chemin dans l’IDE.

Notion et fichier | Définition et raison du choix | Exemple effectif | Question probable | Réponse courte
---|---|---|---|---
Démarrage · ExamServiceApplication.java | Spring Boot assemble les composants et configure le serveur | @SpringBootApplication démarre le contexte, @EnableFeignClients détecte StudentClient et @EnableScheduling active la relance | Qui lance le worker ? | Spring programme la méthode @Scheduled sur le bean actif
Injection · service/ExamenService.java | Le conteneur fournit les dépendances au constructeur pour séparer les responsabilités | @Service et @RequiredArgsConstructor injectent les champs final, dont ExamenRepository | Pourquoi éviter new ? | Je peux remplacer les collaborateurs par des doublures et Spring gère les transactions
HTTP · controller/ExamenController.java | Le contrôleur traduit HTTP en appel Java | @RestController, @RequestMapping et @PostMapping sélectionnent POST /api/examens, @RequestBody lit le JSON et @Valid lance la validation | Qui choisit 201 ? | ResponseEntity.created construit le statut et Location
HTTP · controller/ResultatController.java | La couche Web protège et adapte les commandes de notation | @PathVariable reçoit l’id, @PatchMapping déclenche publier et @PreAuthorize vérifie le rôle | Pourquoi PATCH ? | Seul l’état de publication évolue
Règles · service/ExamenService.java | Un service métier arbitre les invariants communs à tous les clients | verifierConflitSalle compare les intervalles en excluant l’examen modifié | 10 h–11 h puis 11 h–12 h ? | Les bornes strictes permettent cet enchaînement
Règles · service/ResultatService.java | Le service coordonne dossier, contrôle de note et publication | saisir vérifie l’étudiant, modifier rejette une note publiée, publier rend le second appel sans effet | Qui décide de la classe ? | Student fournit le dossier, Exam le compare à la classe planifiée
Calcul · service/StatistiquesService.java | Agréger en base limite les objets chargés | Deux publications 8 et 14, un brouillon 20 donnent 50 % de réussite et une moyenne publiée de 11 | Moyenne générale ? | 14 pour les trois notes
JPA et Hibernate · entity/Examen.java | JPA décrit la persistance et Hibernate réalise le SQL | @Entity et @Table relient à la table, @Id et @GeneratedValue délèguent la clé, @Enumerated STRING conserve le libellé | Pourquoi un enum ? | enumeration/TypeExamen.java fixe PARTIEL, FINAL et RATTRAPAGE
Relation · entity/ResultatExamen.java | Plusieurs notes appartiennent à un examen local | @ManyToOne LAZY et @JoinColumn portent la FK. etudiantId reste un scalaire. enumeration/StatutPublication.java distingue brouillon et publication | Pourquoi aucune FK vers Student ? | Chaque domaine possède sa base
Contrats · dto/ExamenRequest.java et dto/ExamenResponse.java | Un DTO limite les données reçues ou retournées | Le client fournit durée et début, le serveur produit idExamen et heureFin. @NotNull rejette une date manquante | Pourquoi deux records ? | Le client ne choisit pas les champs calculés
Contrats · dto/ResultatRequest.java, dto/ResultatUpdateRequest.java et dto/ResultatResponse.java | Les entrées sont adaptées à chaque commande | Une correction contient note seule, la réponse ajoute statut et date de publication | Peut-on changer l’étudiant par PUT ? | Le contrat de mise à jour ne le prévoit pas
Projection · mapper/ExamenMapper.java et mapper/ResultatMapper.java | Conversion explicite entre entité et DTO pour découpler SQL et JSON | trim sur salle, plusMinutes sur heureDebut, matière de l’examen incluse dans le résultat | Pourquoi en transaction ? | Le mapper peut lire l’examen lié en chargement différé
Accès · repository/ExamenRepository.java et repository/ExamenSpecifications.java | Spring Data fournit les opérations usuelles et les prédicats composables | findAll combine classe, type et recherche. @Repository identifie la couche de données | Pourquoi une spécification ? | Les paramètres sont facultatifs et combinables
Accès · repository/ResultatExamenRepository.java | Les méthodes dérivées produisent des requêtes et @Query précise le JPQL | avg, min, max et nombre de publiés alimentent dto/StatistiquesExamenResponse.java | Comment sérialiser deux PATCH ? | @Lock PESSIMISTIC_WRITE verrouille le résultat jusqu’à la fin de transaction
Transactions · service/ResultatService.java | @Transactional garantit une unité locale de travail | État PUBLIE et événement sont validés ensemble. Une exception non contrôlée provoque le rollback. readOnly signale une lecture | RabbitMQ participe-t-il au commit SQL ? | Non, l’envoi est différé
Exceptions · exception/GlobalExceptionHandler.java | @RestControllerAdvice et @ExceptionHandler centralisent la traduction | exception/BusinessException.java porte statut, code et détails. BadRequestException, ForbiddenException, ResourceNotFoundException et ConflictException correspondent à 400, 403, 404, 409. dto/ApiErrorResponse.java structure le retour | Où va un JSON invalide ? | Une erreur de lecture produit 400, sans pile Java au client
Authentification · config/JwtDecoderConfig.java | Keycloak émet un JWT signé. Le décodeur contrôle signature, validité, émetteur et audience | Le JWKS donne les clés publiques, educonnect-api est exigée | Pourquoi localhost et keycloak ? | L’issuer doit rester celui du jeton, le téléchargement des clés emprunte le DNS Docker
Autorisation · config/SecurityConfig.java et security/KeycloakJwtAuthenticationConverter.java | La chaîne HTTP et les annotations limitent les opérations | Les rôles deviennent des autorités ROLE_. security/RestAuthenticationEntryPoint.java traite 401 et security/RestAccessDeniedHandler.java 403 | Un jeton valide suffit-il ? | Il faut aussi le rôle et l’autorisation sur l’objet
Identité · security/CurrentUserService.java et security/StudentIdentityService.java | Relier le principal connecté à la fiche métier protège les notes | Lecture de etudiantId ou studentId puis classe signée ou dossier distant, contrôle de propriété | Pourquoi ignorer la classe du filtre étudiant ? | Le serveur impose la classe de son identité
Feign · feign/StudentClient.java et config/FeignSecurityConfig.java | Une interface HTTP déclarative évite le code de transport manuel | @FeignClient désigne student-service. RequestInterceptor reprend le Bearer du JwtAuthenticationToken | Qui fabrique le jeton ? | Keycloak. Exam transmet le jeton reçu
Contrôle distant · service/StudentDirectoryService.java | Un adaptateur transforme les réponses distantes en décisions métier | dto/EtudiantDto.java et DossierAcademiqueDto.java alimentent dto/StudentInfo.java. exception/StudentServiceUnavailableException.java porte 503 | Pourquoi pas de données par défaut ? | Une classe inventée autoriserait une note injustifiée
Eureka et LoadBalancer · application.yml et Backend/exam-service/pom.xml | Le registre publie des instances et le client en sélectionne une | Le port 18082 a fonctionné sans reconfigurer Exam | Une seule instance prouve-t-elle une répartition ? | Elle démontre la résolution, pas la répartition entre répliques
Gateway · Backend/api-gateway/src/main/resources/application.properties | Point d’entrée commun, route à destination dynamique | lb://exam-service et StripPrefix=1 transforment /exam-service/api/examens en /api/examens | Pourquoi Feign ne repasse pas ici ? | Il réalise un appel interne découvert indépendamment
OpenAPI · config/OpenApiConfig.java | Description lisible par machine utilisée par Swagger UI | @Bean configure le serveur relatif et bearerAuth, le customizer complète les erreurs | Le cadenas protège-t-il le service ? | Il documente la sécurité, Spring Security l’applique
RabbitMQ · config/RabbitConfig.java | Un exchange distribue les messages vers les files liées | Topic durable educonnect.exchange et clé resultat.publie. event/ResultatPublieEvent.java fixe les champs | Qui reçoit ? | Backend/analytics-service/rabbitmq_consumer.py
Outbox · entity/OutboxEvent.java et repository/OutboxEventRepository.java | Journal SQL des publications à livrer pour résister aux pannes | id, payload, createdAt, sentAt, attempts, lastError. Lecture des 50 plus anciennes en attente | Pourquoi le même UUID ? | Le consommateur peut ignorer une rediffusion
Émission · event/ResultatEventPublisher.java et event/RabbitResultatEventPublisher.java | Contrat d’enregistrement puis relance après commit | @ConditionalOnProperty sélectionne le vrai producteur. event/NoOpResultatEventPublisher.java sert lorsque la messagerie est explicitement désactivée | Comment prouver le vrai chemin ? | Relier le log d’envoi, la file et la ligne PostgreSQL
Profils · application-dev.yml et application-test.yml | Isoler les environnements évite les effets de bord | config/DevTokenController.java et config/DevDataSeeder.java concernent le développement, les tests emploient des doublures | Quel profil devant le jury ? | La pile Compose avec Keycloak
Docker · Backend/exam-service/Dockerfile et docker-compose.yml | Une image décrit le programme et un volume conserve l’état | Compilation Maven puis JRE 21 non root, H2 fichier sous /app/data | Pourquoi un volume ? | La couche du conteneur est remplaçable
Config · Backend/config-repo/exam-service.properties | Centraliser les valeurs partagées ou propres à une application | La valeur distante de 10 000 ms remplace la valeur locale de 30 000 ms | Une édition recharge-t-elle tout ? | Aucun rafraîchissement à chaud n’est supposé. Redémarrer puis vérifier
Prometheus et Grafana · infrastructure/monitoring/prometheus.yml et dashboards/exam.json | Collecter des séries puis les interroger graphiquement | Actuator et Micrometer exposent exam_outbox_pending. Grafana lit Prometheus | Que mesure up ? | Le succès de la collecte, pas le succès d’un parcours
Actions · .github/workflows/validation.yml | Un workflow décrit des vérifications répétables sur push et PR | Matrices Maven et interfaces, Python et images locales | Quelle preuve de CI verte ? | Une exécution GitHub liée au SHA. Ici seules les étapes locales sont prouvées

## Sept diagrammes à reproduire au tableau

### 1. Architecture
```mermaid
flowchart LR
  U[Angular 4200 et React 5173] --> K[Keycloak 8180]
  U --> G[Gateway 8090]
  G --> E[Exam]
  G --> S[Student]
  G --> C[Club]
  G --> I[Internship]
  G --> A[Analytics FastAPI]
  E -->|Feign| S
  C -->|Feign| S
  E --> H[(H2 Exam)]
  S --> HS[(H2 Student)]
  C --> HC[(H2 Club)]
  I --> M[(MySQL)]
  E & C & I --> R[RabbitMQ]
  R --> A
  A --> P[(PostgreSQL)]
  A -->|agrégats HTTP| G
  G & E & S & C & I & A & F[Config] -.-> D[Eureka]
  G & E & S & C & I & A -.-> F
  F --> N[config-repo]
  V[Grafana] --> T[Prometheus]
  T --> E & S & C & I & G & A & D & F & K & R
  T --> B[Blackbox]
  B --> U & M & P
```

### 2. Classes
```mermaid
classDiagram
  Examen "1" <-- "0..*" ResultatExamen : examen
  class Examen {
    Long idExamen
    String matiere
    LocalDate dateExamen
    LocalTime heureDebut
    Integer dureeMinutes
    String salle
    String classe
    TypeExamen typeExamen
  }
  class ResultatExamen {
    Long idResultat
    Long etudiantId
    Double note
    StatutPublication statutPublication
    LocalDate datePublication
  }
  ExamenController --> ExamenService
  ExamenController --> StatistiquesService
  ExamenService --> ExamenRepository
  ResultatController --> ResultatService
  ResultatService --> StudentDirectoryService
  ResultatService --> ResultatExamenRepository
  ResultatService --> ResultatEventPublisher
  ResultatEventPublisher <|.. RabbitResultatEventPublisher
  RabbitResultatEventPublisher --> OutboxEventRepository
  OutboxEventRepository ..> OutboxEvent
```

### 3. Création
```mermaid
sequenceDiagram
  Angular->>Gateway: POST avec JWT
  Gateway->>ExamenController: /api/examens après contrôle
  ExamenController->>ExamenService: creer(request validée)
  ExamenService->>H2: rechercher salle et date
  alt intersection
    ExamenService-->>ExamenController: ConflictException
    ExamenController-->>Angular: 409 via advice et Gateway
  else disponible
    ExamenService->>H2: INSERT
    ExamenService-->>ExamenController: ExamenResponse
    ExamenController-->>Angular: 201 via Gateway
  end
```

### 4. Publication
```mermaid
sequenceDiagram
  Enseignant->>Exam: PATCH publier via Gateway
  Exam->>H2: verrouiller le résultat
  alt déjà publié
    Exam-->>Enseignant: 200 sans nouvel événement
  else brouillon
    Exam->>H2: statut, date et outbox dans la transaction
    alt commit
      Exam-->>Enseignant: 200
    else écriture impossible
      H2-->>Exam: rollback
      Exam-->>Enseignant: erreur, brouillon conservé
    end
  end
```

### 5. OpenFeign
```mermaid
sequenceDiagram
  Eureka-->>DiscoveryClient: registre rafraîchi périodiquement
  Exam->>StudentClient: getEtudiant et getDossier
  StudentClient->>LoadBalancer: student-service
  LoadBalancer->>DiscoveryClient: instances connues
  DiscoveryClient-->>LoadBalancer: hôte et port
  LoadBalancer->>Student: GET avec JWT
  Student-->>Exam: fiche et classe ou erreur traduite
```

### 6. RabbitMQ
```mermaid
sequenceDiagram
  Worker->>H2: lot en attente
  Worker->>RabbitMQ: JSON persistant, même eventId
  alt confirmation et routage
    RabbitMQ-->>Worker: ACK sans retour
    Worker->>H2: sentAt
    RabbitMQ->>Analytics: livraison
    Analytics->>PostgreSQL: INSERT ON CONFLICT DO NOTHING
    Analytics-->>RabbitMQ: ACK après traitement
    Angular->>Analytics: GET via Gateway, dernier UUID
  else panne
    Worker->>H2: attempts et lastError, nouvel essai
  end
```

### 7. Keycloak
```mermaid
sequenceDiagram
  SPA->>Keycloak: demande de code, challenge S256
  Utilisateur->>Keycloak: authentification
  Keycloak-->>SPA: code
  SPA->>Keycloak: code et verifier PKCE
  Keycloak-->>SPA: access token
  SPA->>Gateway: Bearer
  Gateway->>Keycloak: JWKS si nécessaire
  Gateway->>Exam: requête authentifiée
  Exam->>Keycloak: JWKS si nécessaire
  Exam->>Exam: issuer, audience, rôle puis propriété
  Exam-->>SPA: réponse via Gateway
```
