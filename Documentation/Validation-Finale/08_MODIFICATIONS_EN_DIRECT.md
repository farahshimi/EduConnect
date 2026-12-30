# Dix exercices corrigés pour le jour de validation

Répéter dans une copie de travail jetable avec les tests H2. Chaque exercice est indépendant. Les extraits montrent le changement à faire, ils ne sont pas installés dans l’application. Les imports sont à résoudre dans l’IDE. Repères de fichiers dans [06](06_EXPLICATION_CODE_EXAM.md).

Démarche en direct en trois minutes. Reformuler le contrat, montrer le test qui manque, changer le minimum, relancer le test puis expliquer la portée. Depuis la racine avec Maven et Java 21, par exemple `mvn -f Backend/exam-service/pom.xml "-Dtest=ExamenServiceTest" test`. Finir par `mvn -f Backend/exam-service/pom.xml verify`.

## 1. Ajouter un surveillant facultatif

Dans entity/Examen.java, ajouter une colonne nullable pour les anciennes lignes. Dans dto/ExamenRequest.java, ajouter en dernier `@Size(max = 80) String surveillant`. Terminer ExamenResponse par `String surveillant`.

```java
@Column(length = 80)
private String surveillant;
```

Dans ExamenMapper, ajouter `examen.setSurveillant(nettoyer(request.surveillant()))` à la méthode appliquer, commune à la création et à l’édition, et `examen.getSurveillant()` à la fin de toResponse. Adapter les constructeurs des fixtures et les modèles Angular. Contrôler insertion sans champ, lecture après édition et refus de 81 caractères. Une migration explicite est requise sur une base à schéma géré manuellement.

## 2. Exposer le nombre d’examens visibles

Dans ExamenController, réutiliser la liste autorisée. Une lecture directe par count() divulguerait le total général à l’étudiant.

```java
@GetMapping("/nombre")
@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','ETUDIANT','RESPONSABLE_UNIVERSITAIRE')")
public int nombre() {
    return examenService.lister(null, null, null, null, null).size();
}
```

Avec deux classes et un examen par classe, attendre 2 pour le personnel, 1 pour l’étudiant et 401 sans JWT. Cette solution pédagogique charge la liste. Pour un volume important, factoriser la Specification autorisée et appeler count(spec).

## 3. Exiger des créneaux de quinze minutes

Dans ExamenService.validerRequete après validation de la durée, appliquer la règle aux créations et modifications.

```java
if (request.dureeMinutes() % 15 != 0) {
    throw new BadRequestException("PAS_INVALIDE", "Durée multiple de 15 requise.");
}
```

Accepter 90 et 105. Refuser 100 avec 400. L’ancienne fixture PUT à 100 dans campus.cjs doit devenir 105 seulement si cette nouvelle règle est adoptée. Aligner le pas du formulaire et l’exemple Swagger.

## 4. Rechercher par matière exacte

Commencer par montrer que `GET /exam-service/api/examens?matiere=arch` existe déjà en recherche partielle. Pour un nouveau chemin exact, conserver les restrictions de classe du service.

```java
@GetMapping("/par-matiere")
@PreAuthorize("hasAnyRole('ETUDIANT','ENSEIGNANT','ADMIN','RESPONSABLE_UNIVERSITAIRE')")
public List<ExamenResponse> parMatiere(@RequestParam String matiere) {
    if (matiere.isBlank()) throw new BadRequestException("MATIERE_VIDE", "Matière requise.");
    return examenService.lister(matiere, null, null, null, null).stream()
            .filter(e -> e.matiere().equalsIgnoreCase(matiere.trim())).toList();
}
```

Dans ExamenController, vérifier que « Java » exclut « Java avancé » et les autres classes pour l’étudiant. À grande échelle, déplacer l’égalité en base dans ExamenSpecifications et garder le calcul de classeEffective.

## 5. Réserver une suppression à ADMIN

Dans SecurityConfig, ajouter la règle avant celle des écritures. Dans ExamenController, remplacer @PreAuthorize de supprimer.

```java
auth.requestMatchers(HttpMethod.DELETE, "/api/examens/*").hasRole("ADMIN");
```
```java
@PreAuthorize("hasRole('ADMIN')")
```

ADMIN existe déjà dans le realm, aucune création de rôle nécessaire. Masquer Supprimer côté Angular pour l’enseignant, conserver le contrôle serveur. Tester sur une fixture dédiée, enseignant 403, administrateur 204, lecture suivante 404. Mettre à jour tout test qui supposait le droit précédent.

## 6. Calculer les résultats encore en brouillon

Dans StatistiquesService.statistiquesExamen, après les deux count, calculer le complément. Ajouter le champ en dernière position dans StatistiquesExamenResponse et son constructeur.

```java
long nombreBrouillons = nombreResultats - nombrePublies;
```

Tester trois notes dont une publiée, donc deux brouillons. La moyenne publiée ne change pas. Ajouter la propriété dans le DTO Angular et l’afficher sur la page Statistiques si le jury demande le parcours complet.

## 7. Introduire une exception métier dédiée

Supposer une salle réservée à l’administration. Ajouter exception/SalleReserveeException.java.

```java
public class SalleReserveeException extends BusinessException {
    public SalleReserveeException() {
        super(HttpStatus.CONFLICT, "SALLE_RESERVEE", "Salle indisponible pour les examens.");
    }
}
```

Après le contrôle de présence de salle, `if ("CONSEIL".equalsIgnoreCase(request.salle().trim())) throw new SalleReserveeException();`. GlobalExceptionHandler traite déjà BusinessException. Vérifier le code JSON et le statut 409 pour POST et PUT.

## 8. Ajouter un événement de planification

Créer un record `ExamenPlanifieEvent(String eventId, Long idExamen)`. Après save dans creer, enregistrer dans la même transaction une OutboxEvent dont id correspond à eventId, type à ExamenPlanifie, payload à la sérialisation du record et createdAt à maintenant. Générer l’UUID une seule fois. Introduire un composant d’écriture local pour mutualiser les deux types. Dans envoyer, remplacer la clé fixe par une sélection explicite.

```java
String cle = switch (outbox.getType()) {
    case "ResultatPublie" -> routingKey;
    case "ExamenPlanifie" -> "examen.planifie";
    default -> throw new IllegalArgumentException("Type inconnu");
};
```

Employer cle dans convertAndSend. Déclarer une file durable `analytics.examen-planifie.queue` et son binding sur le même exchange dans RabbitConfig et rabbitmq_consumer.py. Ajouter `"examen.planifie": ("idExamen",)` à fields, abonner process_message et conserver la déduplication. Filtrer les compteurs par type ou renommer les jauges. Tester arrêt du broker, livraison, rediffusion du même UUID et absence de confusion avec resultat.publie. Ne pas envoyer directement depuis le contrôleur.

## 9. Ajouter une lecture OpenFeign par matricule

Vérifier d’abord la route dans Student, EtudiantController.getByMatricule. Ajouter dans feign/StudentClient.java le contrat suivant.

```java
@GetMapping("/api/etudiants/matricule/{matricule}")
EtudiantDto parMatricule(@PathVariable("matricule") String matricule);
```

Dans StudentDirectoryService, contrôler que la valeur est non vide, traduire une absence en ResourceNotFoundException et réutiliser traduire(ex) pour 401, 403 et panne. Si le corps est vide, retourner une erreur 503. Appeler depuis un parcours du personnel autorisé. Tester le matricule existant, l’inconnu et le refus, sans modifier FeignSecurityConfig ou introduire une URL.

## 10. Ajouter une régression sur le franchissement de minuit

Dans ExamenServiceTest, réutiliser date, examenService et examenRepository.

```java
@Test
void refuseLaFinLeLendemain() {
    var demande = new ExamenRequest("Réseaux", date, LocalTime.of(23, 45),
            30, "B12", "GL3-A", TypeExamen.FINAL);
    assertThatThrownBy(() -> examenService.creer(demande))
            .isInstanceOf(BadRequestException.class);
    org.mockito.Mockito.verifyNoInteractions(examenRepository);
}
```

La fin tombe à 00 h 15. Le contrôle s’exécute avant la recherche de conflit. Ajouter le cas adjacent à un créneau existant pour montrer que le rejet ne concerne pas deux intervalles qui se touchent.
