# Exposer le service Java en HTTP

Lancez les tests. La liste vide répond déjà. Ouvrez `ControleurTaches.java` et
suivez `lister()` jusqu’à `DepotMemoire`. Spring construit le service et le transmet
au constructeur du contrôleur. Votre travail se concentre sur les trois méthodes
incomplètes du contrôleur. Les erreurs sont traduites dans `ErreursHttp`.

| Demande | Réponse à obtenir |
|---|---|
| `GET /taches` | 200 avec un tableau JSON, éventuellement vide |
| `POST /taches` et `{"titre":"Lire"}` | 201, tâche créée et en-tête `Location` qui donne son adresse |
| `GET /taches/{id}` | 200 et la tâche, ou 404 si le numéro manque |
| `PATCH /taches/{id}` et `{"statut":"FAITE"}` | 200 et le nouveau statut, ou 404 |
| Titre absent, blanc ou trop long, statut manquant ou inconnu | 400 avec une explication |

1. Commencez par la création. Utilisez `@PostMapping`. `@RequestBody` lit le JSON
   dans `CreationTache`. `@Valid` demande la vérification des contraintes.
   Le service crée la tâche. `ResponseEntity.created(adresse).body(tache)`
   prépare le code 201, l’en-tête et le corps de la réponse.
2. Implémentez la lecture par numéro avec `@GetMapping("/{id}")` et `@PathVariable`.
   Laissez le service gérer le cas du numéro inconnu.
3. Pour `@PatchMapping`, combinez le numéro du chemin et la demande de changement.
   Relisez la même adresse après deux mises à jour identiques.
4. Utilisez `essai.http` ou la démonstration du cours. Le serveur écoute sur
   `http://127.0.0.1:8080`. Arrêtez-le avant l’atelier 9.

**À montrer** — Dans `ApiTachesTest`, expliquez une attente sur le statut HTTP
et une autre sur le JSON. Redémarrez l’application. Pourquoi la liste est-elle vide ?
