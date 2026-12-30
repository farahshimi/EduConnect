# Exploitation locale

Utiliser Docker Desktop en mode Linux avec Compose récent. Sur une **nouvelle installation sans volumes**, exécuter `python scripts/init-env.py` une seule fois. Le script refuse d’écraser `.env`. Il choisit le nom de projet `educonnect`, charge les deux fichiers de développement et génère des mots de passe locaux. On peut aussi compléter manuellement une copie de `.env.example`.

Pour une installation existante, conserver le nom de projet Compose et les identifiants déjà utilisés. Avant toute recréation, relever le nom d’hôte avec `docker compose exec -T rabbitmq hostname` et conserver cette valeur dans `RABBITMQ_HOSTNAME`. RabbitMQ rattache ses données au nom de nœud. Vérifier les volumes via `docker volume ls` et sauvegarder les données à froid ainsi que le fichier d’environnement dans un emplacement privé.

À la racine du dépôt

```sh
docker compose config --quiet
docker compose up -d --build --wait --wait-timeout 280
docker compose ps
docker compose logs --tail 100
```

Le fichier `.env` sélectionne `docker-compose.yml` et `docker-compose.dev.yml` via `COMPOSE_FILE`. Les options explicites `-f` remplacent cette sélection. Pour une autre pile, utiliser un nom de projet distinct et des volumes séparés. Les ports restent communs sur la machine. Arrêter la première pile avec `docker compose stop` avant de lancer la seconde.

```mermaid
flowchart TB
  subgraph H[Hôte local]
    B[Navigateur]
    subgraph D[Réseau Compose]
      N[Nginx 4200 et 5173] --> G[Gateway 8090]
      G --> J[API Java 8081 à 8084]
      G --> A[Analytics 8086]
      K[Keycloak 8180 vers 8080]
      R[Eureka 8761] --> C[Config 8888]
      J --> Q[RabbitMQ 5672 et 15672]
      J --> M[MySQL 3306 interne]
      A --> P[PostgreSQL 5432 interne]
      Q --> A
      J --> V[(3 volumes H2)]
    end
    B --> N & K & G
  end
```

Les ports publiés écoutent sur 127.0.0.1. Les SPA chargées dans le navigateur utilisent localhost. Les serveurs emploient les noms DNS Compose. Club 8081, Student 8082, Exam 8083, Internship 8084. L'URL publique de l'issuer est conservée pour comparer les jetons. Les images Java et web sont multi-étapes, les applications Java et Python tournent sous UID 10001. Le build Maven utilise un cache BuildKit. Les tests Maven sont exécutés séparément du packaging des images.

Les 17 services permanents ont une sonde et une politique de reprise. Le conteneur `metrics-init` doit se terminer avec le code 0. La Gateway vérifie sa propre santé sur `/actuator/health`. La découverte des routes peut prendre quelques secondes supplémentaires. Son cache DNS est limité à cinq secondes pour suivre les réattributions d’adresses Docker.

Les frontends utilisent le réseau `frontend`, les services applicatifs `backend` et les collecteurs `monitoring`. Seuls Analytics, Internship et les sondes Blackbox rejoignent le réseau interne `database` avec les deux bases. Les ressources sont plafonnées par conteneur. Surveiller les pics dans Grafana avant d’ajuster les limites.

Les quatre URL publiques de `.env` sont des origines sans barre oblique finale. Après une modification, reconstruire les deux interfaces et mettre à jour les origines, redirections et déconnexions des clients dans un realm déjà importé. Keycloak importe le fichier en développement à la création du realm. L’émetteur public doit correspondre à `iss`, les clés sont lues sur le réseau interne.

## Vérification de la variante de production

`python tests/compose.py` valide les deux modèles sans démarrer de service. La production utilise un projet distinct, un fichier d’environnement privé et un proxy HTTPS sur l’hôte. Pour vérifier le modèle avec vos paramètres sans le déployer, utiliser

```sh
docker compose --env-file .env.prod -p educonnect-prod -f docker-compose.yml -f docker-compose.prod.yml config --quiet
```

Créer `.env.prod` avec les URL HTTPS et les identifiants propres à la production, sans les trois lignes `COMPOSE_*` du développement. Ajouter `KC_DB_PASSWORD` et `TRUSTED_PROXY_CIDR` limité au proxy de confiance. Le proxy doit remplacer les en-têtes de transfert et desservir les deux interfaces, la Gateway et Keycloak sur les quatre ports liés à la boucle locale. Keycloak fonctionne en mode `start` sur PostgreSQL dédié. Provisionner le realm `educonnect`, ses clients, rôles et utilisateurs sans les comptes de démonstration. Ne pas réutiliser le volume Keycloak de développement. Les secrets des bases PostgreSQL, de l’administrateur MySQL et de Grafana sont montés sous forme de fichiers en production. Certains clients lisent toujours leurs paramètres sensibles dans leur environnement. Restreindre l’accès à Docker et aux fichiers locaux.

## Persistance

Les volumes nommés conservent les trois fichiers H2 sous /app/data, MySQL, PostgreSQL, RabbitMQ et Keycloak. Hors Docker les configurations de développement H2 restent en mémoire. Ne pas partager un même fichier H2 entre répliques. Le fichier .env.example indique les paramètres à définir avant le premier démarrage. Une modification de variable ne remplace pas les identifiants déjà initialisés dans les volumes. Conserver .env hors Git. Les données initiales de Keycloak sont importées quand le realm est absent.

Les tests de panne et de création de données sont réservés à une pile jetable. Ne jamais les lancer sur une pile contenant des données à conserver, même si elle porte le nom eduaudit. Les conteneurs sont arrêtés sans suppression de volume. Les journaux complets ne sont pas joints aux documents car ils peuvent contenir des informations métier.
