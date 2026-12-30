# Dossier de preuves du 30 décembre 2026

> Historique avant extension de la supervision. Pour la pile actuelle, voir [09](09_VALEUR_AJOUTEE.md). Blackbox porte le total à 17 services actifs, et la suite Analytics compte désormais 13 tests Python.

Environnement Windows, Docker Desktop, Compose **eduaudit**, Java 21, Maven 3.9.16, Node 24 et Chromium. Les données de cette pile sont synthétiques. Les identifiants ci-dessous viennent de la dernière passe et changent à chaque répétition. Aucun secret ni jeton n’est nécessaire dans ce rapport.

## Confrontation aux rapports précédents

Rapport dans Documentation | Résultat de la nouvelle vérification
---|---
TEST_REPORT.md | Avant intervention, 84 Java, 10 Python et 3 Angular confirmés. Deux parcours API et formulaires rejoués avant. Le test d’interruption a été rejoué après. Les décomptes historiques de fichiers, corrections et requêtes Postman ne servent pas à noter
AUDIT_REPORT.md | Les bases H2 de domaine utilisent bien des fichiers en Compose. Redémarrage Exam et relecture vérifiés. Le profil de test reste en mémoire
ARCHITECTURE.md | Cinq domaines dont FastAPI, deux interfaces, sept inscriptions. Ajouter deux processus de supervision et une initialisation ponctuelle
MICROSERVICES_COMMUNICATION.md | La version initiale indiquait bien une URL Docker pour Exam. Le tableau a été actualisé. Club était déjà par nom
KEYCLOAK_SECURITY.md | Export JSON lisible, deux clients S256, quatre comptes exercés sur le realm persistant. Contrôle des codes et audience. Un volume existant ne garantit pas que toute édition du JSON ait été réimportée
RABBITMQ.md | Messages revendiqués retrouvés via les trois clés en base. Interruption spécifique Exam, réémission et rediffusion vérifiées
CONFIG_SERVER.md | Six clients avec deux sources chacun après centralisation. Valeur Exam de relance 10 000 ms
DOCKER_GUIDE.md | La sonde Club insuffisante pendant un redémarrage à chaud a effectivement laissé passer un appel prématuré. Attente explicite dans campus.cjs
GUIDE_DEMONSTRATION.md | La fiche 1 et son dossier GL3-A restent nécessaires. Le [nouveau guide](05_GUIDE_DEMONSTRATION.md) inclut Swagger interactif, panne, CI et supervision

## Exécuter les contrôles

Depuis la racine, sur une machine préparée avec Docker et les ports libres. eduaudit doit être réservé aux essais, sans données métier. Les tests créent des données, redémarrent ou remplacent des conteneurs de cette pile et conservent les volumes. Ne jamais les pointer vers une base partagée.

```powershell
docker compose -p eduaudit config --quiet
docker compose -p eduaudit up -d --build --wait --wait-timeout 200
docker compose -p eduaudit ps -a
$registry = Invoke-RestMethod -Headers @{Accept='application/json'} http://localhost:8761/eureka/apps
$registry.applications.application | ForEach-Object { "$($_.name) $($_.instance.status)" }
foreach ($name in 'student-service','club-service','exam-service','internship-service','analytics-service','api-gateway') {
  $cfg = Invoke-RestMethod "http://localhost:8888/$name/default"
  "$name $($cfg.propertySources.Count)"
}
```

Attendu et observé en fin de reprise, **16 services en cours d’exécution**, six sondes saines (Eureka, Config, Gateway, MySQL, PostgreSQL, RabbitMQ). metrics-init terminé avec le code 0. Ne pas appeler les autres healthy sans sonde. Sept UP, STUDENT-SERVICE, CLUB-SERVICE, EXAM-SERVICE, INTERNSHIP-SERVICE, ANALYTICS-SERVICE, API-GATEWAY, CONFIG-SERVER. Réseau Compose par projet, résolution DNS interne, ports hôtes liés à 127.0.0.1. Utiliser localhost pour les redirections navigateur. H2 séparées pour Exam, Student et Club, MySQL Stages, PostgreSQL Analytics. Volumes nommés pour les données, Keycloak, RabbitMQ, Grafana, Prometheus et la clé technique.

### Tests applicatifs

Avec Maven sur le PATH ou son exécutable dans le cache du wrapper, Python dans un environnement virtuel isolé, npm dans chaque application. Les dépendances des deux interfaces étaient installées avec leurs lockfiles. La séquence ci-dessous reproduit les vérifications, y compris l’installation pour une copie neuve.

```powershell
foreach ($pom in Get-ChildItem Backend/*/pom.xml) {
  mvn -B -ntp -f $pom.FullName verify
  if ($LASTEXITCODE) { throw $pom.FullName }
}
Push-Location Backend/analytics-service
python -m pip install -r requirements.txt pytest
python -m pytest -q
Pop-Location
$env:NG_CLI_ANALYTICS='false'
Push-Location Frontend/educonnect-web
npm.cmd ci --no-audit --no-fund
npm.cmd run build
npm.cmd test -- --watch=false
Pop-Location
Push-Location Frontend/educonnect-club
npm.cmd ci --no-audit --no-fund
npm.cmd run build
npm.cmd run lint
Pop-Location
```

Module | Résultat final | Pièce contrôlable
---|---|---
Exam | 77, aucun échec, aucune erreur, aucun ignoré | Backend/exam-service/target/surefire-reports, tests unitaires et intégration MockMvc
Club, Student | 9 et 2 | target/surefire-reports de chaque module
Gateway, Eureka, Internship | 1 chacun | mêmes rapports par module
Config | verify réussi, aucun test compté | construction du JAR et cinq lectures du dépôt
Analytics | 11 réussis | test_analytics.py, avertissement de dépréciation Starlette TestClient avec httpx
Angular | 3 réussis, build réussi | Vitest et compilation
React | build et lint réussis | Vite et ESLint

Total de la dernière version, **91 Java, 11 Python, 3 Angular**. Aucun cumul des relances. Les six parcours suivants sont comptés séparément.

### Six scénarios réels

Les scripts utilisent @playwright/test et Chromium installés sur le poste. Sur cette machine NODE_PATH est le chemin partagé ci-dessous. Ailleurs fournir ces dépendances localement. Vérifier les comptes de tests de l’export et leur état sur la pile isolée. Le script login.cjs passe par le navigateur, sans grant direct. Aucun mot de passe n’est écrit dans la console.

```powershell
$env:NODE_PATH="$HOME/.codex/tools/app-checks/node_modules"
$env:EDU_RECOVERY_TEST='eduaudit'
foreach ($test in 'campus','forms','swagger','discovery','publication','recovery') {
  node "tests/$test.cjs"
  if ($LASTEXITCODE) { throw $test }
  Start-Sleep -Seconds 6
}
Remove-Item Env:EDU_RECOVERY_TEST
```

Exécuter en série. Ne pas faire d’autres écritures pendant le comptage d’événements. Sur base neuve campus prépare la fiche de démonstration. Vérifier son identité au préalable sur une pile déjà utilisée. Si une interruption manuelle empêche le finally, rétablir avec `docker compose -p eduaudit up -d --wait` et contrôler Eureka avant de continuer.

Script | Observation finale, code processus 0
---|---
[campus](../../tests/campus.cjs) | Quatre comptes, CRUD multi-domaines, GET des deux Location, examen 18 puis suppression, examen 19 et résultat 13, trois clés fraîches, rapports et PDF
[forms](../../tests/forms.cjs) | Parcours navigateur Angular, note publiée, déconnexion, club React et adhésion acceptée, SSO étudiant et lecture
[swagger](../../tests/swagger.cjs) | Sélection Exam, six schémas, Authorize, en-tête Bearer identique en mémoire, GET http://localhost:8090/exam-service/api/examens 200
[discovery](../../tests/discovery.cjs) | 8082 → 503 contrôlé → retrait du registre → 18082 → 200 → 8082 → 200, même conteneur Exam
[publication](../../tests/publication.cjs) | Enseignant, 404 et 400, saisie, deux PATCH parallèles, panne et redémarrage, une ligne reçue, doublon sans effet et UUID dans la page
[recovery](../../tests/recovery.cjs) | Stages 24 et 25 pendant les deux interruptions, reprise, déduplication et quarantaine du JSON invalide

## Preuve de résolution et erreurs

```powershell
docker compose -p eduaudit logs exam-service | Select-String 'load-balancing|cf598970'
docker compose -p eduaudit exec -T rabbitmq rabbitmqctl list_queues name messages_ready consumers
```

Un second essai ciblé ajoute une pause du processus Student avant son arrêt. Après le premier 200, Docker suspend le processus en conservant son adresse. Le GET étudiant reçoit le 503 métier en **5 028 ms** pour une lecture configurée à 5 000 ms. Le bloc finally reprend le processus et le même GET revient à 200. Si le terminal a été tué pendant la pause, exécuter `docker compose -p eduaudit unpause student-service` avant la remise en route.

Le journal Feign contient `For 'student-service' URL not provided. Will try picking an instance via load-balancing.` La preuve décisive est [student-port.yml](../../tests/student-port.yml) qui change uniquement le port serveur de Student. Le test attend l’unique instance UP du port demandé. GET étudiant a besoin du dossier, contrairement au GET personnel. L’arrêt produit le code JSON SERVICE_ETUDIANT_INDISPONIBLE, différent d’un 503 de routage Gateway. La lecture repart sans intervention sur Exam. Club possède aussi @FeignClient par nom et ses adhésions ont été exercées. Pas de troisième client Feign métier détecté.

Statut | Identité et opération, base http://localhost:8090/exam-service/api
---|---
401 | Anonyme, GET /examens
403 | student ou responsable, POST /examens. student, GET /resultats/etudiant/2
200 | Quatre comptes en lecture autorisée. Étudiant limité à sa classe et à ses résultats publiés
201 | enseignant ou admin, POST /examens puis /resultats. Location préfixé et consultable
400 | enseignant, horaire 23 h 30 avec durée 90 ou note 21
404 | enseignant, GET /examens/999999999 ou saisie pour un étudiant absent
409 | Chevauchement, doublon de note ou modification après publication
503 | student, GET /examens pendant l’arrêt isolé de Student

### Preuve RabbitMQ et Analytics

L’examen **21** et le résultat **15** ont produit ce JSON relu dans PostgreSQL sur la dernière passe.

```json
{"eventId":"cf598970-5c18-469e-901e-2f3831fec4be","idResultat":15,"idExamen":21,"etudiantId":1,"matiere":"Validation","classe":"GL3-A","note":15.0,"datePublication":"2026-12-30","occurredAt":"2026-12-30T01:40:35.16738402"}
```

```powershell
docker compose -p eduaudit exec -T postgres-analytics psql -U analytics -d educonnect_analytics -Atc "select event_id,event_type,routing_key,donnees from evenements_recus where event_id='cf598970-5c18-469e-901e-2f3831fec4be'"
```

1. À 01 h 40 min 35 UTC, publication enregistrée avec UUID, deux PATCH à 200 et exactement une entrée en attente. La tentative de modification à 19 donne 409. Le broker est coupé, PostgreSQL ne contient pas encore la ligne.
2. Échecs d’envoi visibles à 01 h 40 min 39 et après redémarrage à 01 h 41 min 07. La fiche reste PUBLIE. Le producteur RabbitResultatEventPublisher relit au maximum 50 lignes par lot. Le message persistant porte le même messageId, le type ResultatPublie et la clé resultat.publie sur educonnect.exchange.
3. Analytics arrêté, redémarrage du broker, confirmation sans retour à 01 h 41 min 17. Vérification de la file durable analytics.resultat-publie.queue non vide avant reprise du consommateur. Une confirmation du courtier ne prouve pas à elle seule l’insertion SQL.
4. Après reprise, rabbitmq_consumer.py valide et insère par event_id. Trois essais SQL espacés de 1 puis 2 secondes. Échecs persistants ou JSON invalide vers educonnect.dlx et analytics.invalid.dlq. Le test réémet le même corps via aio-pika et vérifie qu’une seule ligne correspond au résultat. Le GET /analytics-service/api/analytics/events/resultats puis Actualiser montrent le même UUID côté Angular.
5. Les journaux d’Analytics et de Stages contiennent des erreurs de connexion et un avertissement de quarantaine pendant les coupures volontaires. Au contrôle final, chaque file métier avait un consommateur et zéro message prêt. Ce scénario démontre une reprise sur une instance, sans garantie de livraison exactement une fois au niveau réseau.

## Incidents, interface et limites de la preuve

- Une passe intermédiaire Maven comptait un échec sur 77. Le test assimilait une erreur de sauvegarde locale à une panne distante. Le contrat et les tests ont été corrigés avec assertion de rollback et test réel du broker arrêté.
- Une passe campus a obtenu 503 au lieu de 400 pendant un redémarrage à chaud. Le précontrôle attend seulement les routes OpenAPI avant d’engager les écritures. Relance seule puis suite complète réussies.
- browser-check.mjs sur http://localhost:4200/ et revue des captures 390, 768, 1440 px. Même contrôle en session enseignant, zéro débordement horizontal, aucune erreur console avant injection. Focus puis Entrée sur Actualiser. Chargement, état vide et erreur 503 ont été provoqués par interception dans le navigateur uniquement pour tester l’affichage. Retour aux données réelles vérifié. Pas d’audit exhaustif par lecteur d’écran. Les sept blocs Mermaid du document 06 ont produit chacun un SVG dans Chromium avec Mermaid 11.
- Aucune charge, rotation JWKS, exécution GitHub hébergée ou validation de l’oral. La mise en pause de Student teste le délai de lecture. Le délai de connexion seul n’a pas été isolé. [Supervision et CI](09_VALEUR_AJOUTEE.md) détaille les contrôles complémentaires.
