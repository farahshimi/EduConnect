# EduConnect

[Validation finale](Documentation/Validation-Finale/02_EVALUATION_APRES.md) · [Démonstration](Documentation/Validation-Finale/05_GUIDE_DEMONSTRATION.md) · [Supervision et CI](Documentation/Validation-Finale/09_VALEUR_AJOUTEE.md)

Portail universitaire pour les dossiers étudiants, les clubs, les examens et les stages. Les indicateurs agrègent les API métier. Les événements alimentent un journal distinct.

## Démarrage local

Avec Docker Desktop en mode Linux, se placer à la racine. **Nouvelle installation uniquement**, lancer `python scripts/init-env.py` pour créer le fichier local `.env`. Pour réutiliser des volumes, garder le fichier existant et le même nom de projet. Voir le [guide Docker](Documentation/DOCKER_GUIDE.md) avant toute migration.

```sh
docker compose up -d --build --wait --wait-timeout 280
```

Attendre le démarrage des deux frontends. Utiliser **localhost** pour conserver les redirections Keycloak.

|Accès|URL|
|---|---|
|Portail Angular|http://localhost:4200|
|Clubs React|http://localhost:5173|
|Grafana · vue globale|http://localhost:3000/d/edu-global/educonnect-e28094-global-monitoring|
|Grafana · Exam|http://localhost:3000/d/edu-exam/exam-service-e28094-advanced-monitoring|
|Gateway et Swagger|http://localhost:8090/swagger-ui.html|
|Eureka|http://localhost:8761|
|Config|http://localhost:8888/student-service/default|
|Keycloak|http://localhost:8180|
|RabbitMQ|http://localhost:15672|

**Démo locale uniquement.** Les comptes `admin` et `student` utilisent leur identifiant comme mot de passe initial. Le compte étudiant est associé à la fiche **1**. Sur base vide, créer cette fiche et son dossier avec le compte administrateur avant de tester les examens. Ne saisir aucune donnée personnelle réelle. Les comptes, ports et valeurs de développement sont décrits dans [Sécurité](Documentation/KEYCLOAK_SECURITY.md).

## Dossier de soutenance

- [Démonstration pas à pas](Documentation/GUIDE_DEMONSTRATION.md) et [guide Docker](Documentation/DOCKER_GUIDE.md)
- [Architecture](Documentation/ARCHITECTURE.md), [communications](Documentation/MICROSERVICES_COMMUNICATION.md), [RabbitMQ](Documentation/RABBITMQ.md) et [Config Server](Documentation/CONFIG_SERVER.md)
- [Audit initial](Documentation/AUDIT_REPORT.md), [correctifs](Documentation/CHANGELOG.md) et [résultats vérifiés](Documentation/TEST_REPORT.md)
- [Collection Postman](Documentation/EduConnect.postman_collection.json) générée depuis les cinq descriptions OpenAPI locales. Définir `token` localement et adapter les identifiants. Ne pas exécuter la collection entière sur des données à conserver, car elle contient des suppressions.
