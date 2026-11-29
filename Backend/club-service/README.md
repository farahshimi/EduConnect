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
