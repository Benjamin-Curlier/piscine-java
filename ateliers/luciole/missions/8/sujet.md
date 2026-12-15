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

Envoyez deux fois le même mouvement et expliquez le second résultat.
