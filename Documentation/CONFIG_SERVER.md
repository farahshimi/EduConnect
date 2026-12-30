# Configuration centralisée et Swagger

Les cinq services métier et la Gateway lisent leur configuration au démarrage dans [Backend/config-repo](../Backend/config-repo). Le serveur Spring Cloud Config en profil native monte le répertoire en lecture seule dans /repo. Eureka démarre en premier et Config Server se lance ensuite. Ces deux composants gardent leurs propres paramètres de démarrage pour éviter une dépendance circulaire.

## Ce qui a changé

Club disposait déjà d’un fichier distant contenant des paramètres réellement utilisés pour la messagerie et Keycloak. Les autres clients Spring importaient eux aussi Config Server, mais plusieurs fichiers distants se limitaient au port ou à quelques délais. Une partie importante des réglages restait dans les fichiers locaux. Analytics ne consultait pas le serveur.

| Client et URL à montrer | Exemples de réglages lus |
|---|---|
| [Student](http://localhost:8888/student-service/default) | Port 8082, H2, JPA, validation JWT, titre OpenAPI |
| [Club](http://localhost:8888/club-service/default) | Port 8081, stockage, exchange et file des adhésions, JWT |
| [Exam](http://localhost:8888/exam-service/default) | Port 8083, H2, JWT, contrôle de classe, exchange et file des résultats, relance à 10 000 ms |
| [Internship](http://localhost:8888/internship-service/default) | Port 8084, MySQL, confirmations RabbitMQ, JWT |
| [Analytics](http://localhost:8888/analytics-service/default) | Titre OpenAPI, délai des appels Gateway et préchargement RabbitMQ |
| [Gateway](http://localhost:8888/api-gateway/default) | Port 8090, routes lb, circuit breaker, validation JWT, liste Swagger et API Exam par défaut |

Chaque réponse contient le fichier du service et application.properties. Ce dernier centralise notamment les délais Feign, la découverte Eureka et la durée du cache LoadBalancer. La source spécifique est prioritaire. Les mots de passe, la clé de collecte, les adresses propres au réseau Docker et les valeurs de déploiement restent fournis localement. Une variable d’environnement comme SPRING_DATASOURCE_URL peut ainsi sélectionner un stockage persistant en Docker.

## Démarrage

À la racine, lancer `docker compose up -d --build --wait --wait-timeout 210`. Pour la pile de test existante, garder le préfixe `docker compose -p eduaudit` sur les commandes pour retrouver ses volumes. Ne pas démarrer deux piles sur les mêmes ports.

Les clients Spring utilisent spring.config.import et le nom spring.application.name. Compose attend la sonde de Config Server. L’import distant est obligatoire en fonctionnement normal. Les profils de test isolés et le profil dev autonome d’Exam restent utilisables sans serveur. Hors Docker, démarrer Config Server depuis Backend/config-server pour que le chemin relatif de son dépôt soit correct.

Analytics utilise HTTPX au démarrage du lifespan FastAPI. [config_client.py](../Backend/analytics-service/config_client.py) récupère /analytics-service/default, respecte la priorité des sources et valide le nom, le titre, les délais et le prefetch avec Pydantic avant l’inscription Eureka. Un serveur absent ou une configuration invalide empêche un démarrage partiellement configuré. CONFIG_SERVER_URL vaut http://config-server:8888 dans le réseau Compose et http://localhost:8888 par défaut hors Docker.

## Preuve en soutenance

1. Ouvrir [la configuration Exam](http://localhost:8888/exam-service/default). Montrer les deux sources, puis educonnect.openapi.title et educonnect.rabbitmq.retry-delay-ms.
2. Ouvrir [Swagger Gateway](http://localhost:8090/swagger-ui/index.html). La sélection initiale Exam Service vient de la propriété springdoc.swagger-ui.urls-primary-name de la Gateway. Comparer le titre affiché à celui de la source distante.
3. Choisir **Authorize**. Dans **Value**, coller uniquement un access token Keycloak valide, sans le préfixe Bearer. Cliquer sur **Authorize**, puis **Close**. Le champ est volontairement vide au départ. Ne jamais projeter le jeton ni la commande curl générée.
4. Développer GET /api/examens, puis **Try it out** et **Execute**. Vérifier le statut 200 et le port 8090. Sans authentification, la même route renvoie 401. Une opération interdite au rôle connecté renvoie 403. Les opérations publiques de Club et le diagnostic /api/instance restent publics.
5. Pour montrer un changement sans toucher aux règles de sécurité, modifier uniquement le titre dans le fichier distant d’un service de démonstration. Redémarrer le client concerné, attendre son retour dans Eureka puis recharger Swagger. Rétablir le titre et redémarrer ce client. Aucun rafraîchissement à chaud n’est supposé.

## Vérification reproductible

Depuis PowerShell avec la pile de test démarrée et Playwright installé, le script suivant vérifie les six réponses de Config Server et les cinq définitions présentées par la Gateway.

```powershell
foreach ($name in 'student-service','club-service','exam-service','internship-service','analytics-service','api-gateway') {
  $config = Invoke-RestMethod "http://localhost:8888/$name/default"
  "$name  $($config.propertySources.name)"
}
docker compose -p eduaudit logs student-service club-service exam-service internship-service api-gateway | Select-String "Located environment"
$env:NODE_PATH="$HOME/.codex/tools/app-checks/node_modules"
node tests/swagger.cjs
```

Le [test navigateur](../tests/swagger.cjs) ouvre une session enseignant via Keycloak, vérifie les titres, l’URL de chaque serveur et le schéma HTTP Bearer. Il contrôle le refus anonyme, le champ de saisie, l’en-tête transmis et la réponse 200 pour les cinq GET protégés, sans imprimer le JWT. Le chemin NODE_PATH correspond aux outils partagés de ce poste.
