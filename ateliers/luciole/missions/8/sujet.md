# Piloter le bateau avec Spring Boot

Le navigateur envoie une demande de partie, puis un cap à chaque tour. Spring Boot relie ces requêtes aux méthodes Java.

## Votre mission

Dans `Capitainerie.java`, complétez la création par `POST /api/parties` et les déplacements par `PATCH /api/parties/{id}`. À la création, renvoyez le statut 201, l’adresse de lecture dans `Location` et la vue créée. Transmettez le cap et l’énergie connue au service.

## Exemple à reproduire

La demande `{"pseudo":"Nova"}` crée une partie. Un premier mouvement `{"cap":"N","energie":20}` rend la position 17 avec 19 unités.

## Repères

La lecture et les contrôles sont fournis. Un état dépassé rend 409. Un cap impossible sur la carte rend 422. Après validation, démarrez le serveur et jouez une partie. Les données de cette étape sont en mémoire.

## Comment le vérifier

Commencez par les tests de la mission 8. Les missions précédentes sont vérifiées avec elle. Les fichiers des neuf missions composent un seul projet.

## À essayer ensuite

1. Partez vers le nord. Dans **Journal HTTP**, ouvrez le dernier envoi `PATCH`.
   Comparez la valeur de `energie` dans la requête et dans la réponse.
2. Prévoyez la case et le statut du second envoi. Cliquez sur **Renvoyer le même coup**.
   Fermez la fenêtre, puis choisissez **Relire ma partie** pour vérifier votre prévision.
3. Appuyez à nouveau sur la flèche nord. Pourquoi ce second appui sur la flèche
   donne-t-il un résultat différent du renvoi à l’identique ?
