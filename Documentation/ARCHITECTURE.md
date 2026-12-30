# Architecture vérifiée

Le dépôt contient sept projets Maven, une API Python et deux applications web. Il ne comporte pas de POM agrégateur. Les numéros ci-dessous proviennent des manifestes, des fichiers de verrouillage et des images utilisées.

|Composant|Version et responsabilité|
|---|---|
|Java|21, Spring Boot 4.1.3 et Spring Cloud 2025.1.5 après alignement de Stages|
|Spring Cloud|Eureka pour le registre, Config en profil native, Gateway WebFlux et LoadBalancer, OpenFeign pour Student|
|Applications métier|Spring MVC, JPA/Hibernate, JWT, AMQP pour Club, Exam et Internship|
|Analytics|Python 3.13, FastAPI 0.168.4, Uvicorn 0.58.0, SQLAlchemy 2.1.10, psycopg 3.3.11, HTTPX 0.29.0, aio-pika 10.2.8, PyJWT 2.15.1|
|Portail|Angular 21.2.26, TypeScript 5.9, RxJS, keycloak-js 26.2.0, Node 24 dans le build|
|Clubs|React 19.3.1, Vite 8.4.6, Axios 1.23.0, keycloak-js 26.2.5, Node 22 dans le build|
|Infrastructure|Keycloak 26.4, RabbitMQ 4 management, MySQL 8.4 et PostgreSQL 17|

```mermaid
flowchart TB
  UI[Angular et React] -->|OIDC| KC[Keycloak]
  UI -->|Bearer| GW[Gateway]
  GW --> S[Student]
  GW --> C[Club]
  GW --> E[Exam]
  GW --> I[Internship]
  GW --> A[Analytics]
  C -->|Feign| S
  E -->|Feign| S
  A -->|HTTP agrégation| GW
  C & E & I --> Q[RabbitMQ]
  Q --> A
  I --> M[(MySQL)]
  A --> P[(PostgreSQL)]
  C --> HC[(H2 clubs)]
  S --> HS[(H2 étudiants)]
  E --> HE[(H2 examens)]
  GW -. découverte .-> R[Eureka]
  CFG[Config Server] -. propriétés .-> GW & C & S & E & I & A
```

## Propriété des données

- Student conserve les étudiants, matricule et courriel uniques, et un dossier par étudiant. La suppression d'une fiche entraîne celle du dossier. Supprimer le seul dossier conserve la fiche.
- Club conserve clubs et adhésions, avec unicité par club et étudiant. Le contrôle de version porte sur les changements d'adhésion. Exam associe chaque résultat à un examen et un étudiant, avec index étudiant et publication. Le numéro étudiant est une référence externe.
- Internship possède les offres, les candidatures et les événements en attente. Une offre ne peut recevoir deux candidatures du même étudiant. Vérifier les doublons existants avant migration.
- Analytics conserve rapports, indicateurs et événements. La clé primaire de l'événement protège les livraisons répétées. Aucun accès SQL direct d'un domaine à la base d'un autre.

Les volumes H2 rendent les redémarrages locaux reproductibles. Une seule instance peut écrire dans un fichier H2. L'architecture ne valide donc pas la réplication des services H2. Hibernate utilise `update` et Analytics `create_all`. Il manque des migrations versionnées pour les bases déjà peuplées. Prévoir sauvegarde et essai sur copie avant mise à niveau.
