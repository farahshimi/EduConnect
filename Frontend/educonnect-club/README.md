# EduConnect Club Frontend

Application React/Vite pour consulter les clubs et envoyer une demande d'adhesion.

```bash
npm install
npm run dev
npm run build
```

Le front utilise le même shell visuel qu'EduConnect Web et reste disponible sur
`http://localhost:5173` afin de coexister avec EduConnect Web sur
`http://localhost:4200`. Les deux fronts utilisent Keycloak sur
`http://localhost:8180` et la Gateway API sur `http://localhost:8090`.

Les URLs peuvent être remplacées localement avec `VITE_API_URL`,
`VITE_KEYCLOAK_URL`, `VITE_KEYCLOAK_REALM` et `VITE_KEYCLOAK_CLIENT_ID`.
Les valeurs par défaut correspondent aux services locaux définis dans
`docker-compose.yml`.
