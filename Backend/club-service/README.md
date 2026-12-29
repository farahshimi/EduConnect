# Club Service

Microservice EduConnect MS1 pour la gestion des clubs universitaires et des adhesions.

## Demarrage

```bash
cd Backend/club-service
./mvnw spring-boot:run
```

## API

- `GET /api/clubs`
- `GET /api/clubs/{id}`
- `POST /api/clubs`
- `PUT /api/clubs/{id}`
- `DELETE /api/clubs/{id}`
- `GET /api/clubs/categorie/{categorie}`
- `GET /api/clubs/{id}/adhesions`
- `GET /api/clubs/stats`
- `GET /api/adhesions`
- `POST /api/adhesions`
- `PATCH /api/adhesions/{id}/statut`

Port: `8081`

## Keycloak

Les endpoints `GET /api/**` sont publics. Les adhesions necessitent un utilisateur
authentifie; les modifications administratives et le changement de statut necessitent
le role realm `ADMIN`.

Configuration locale :

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8180/realms/educonnect
spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/educonnect/protocol/openid-connect/certs
```

En mode Compose, les proprietes externes du service sont fournies par le
Config Server global depuis `Backend/config-repo/club-service.properties`.

## RabbitMQ

RabbitMQ tourne comme infrastructure partagee, definie dans le `docker-compose.yml`
a la racine. Le service club conserve son client RabbitMQ car il publie
l'evenement d'adhesion acceptee.

Lorsqu'une adhesion est acceptee, le microservice publie
`AdhesionAcceptedEvent` sur l'echange `educonnect.events` avec la cle
`adhesion.acceptee`.

La publication utilise un outbox transactionnel dans la table `club_outbox`.
L'evenement est sauvegarde dans la meme transaction que le changement de statut,
puis envoye apres validation de la transaction. RabbitMQ doit confirmer l'envoi;
en cas d'indisponibilite, l'evenement reste en attente et est reessaie
periodiquement. Apres le nombre maximal de tentatives, il passe en statut
`FAILED`.

La queue `club.adhesion.accepted` est durable et utilise une DLQ
`club.adhesion.accepted.dlq` via l'echange `educonnect.dlx`.
Le consommateur Analytics utilise sa propre queue durable
`analytics.club.adhesion.accepted` (avec sa DLQ dédiée), afin d'éviter une
redéclaration de la queue du club avec des arguments RabbitMQ incompatibles.
