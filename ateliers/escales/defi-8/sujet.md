# Le courrier des îles

Le port publie de courts messages radio. Chaque message accepté prend le numéro suivant.

## Votre défi

Implémentez `POST /messages`. Le corps est un texte brut. Retirez les blancs extérieurs, refusez un texte vide ou de plus de 40 caractères par un statut 400. Sinon rendez 201, le texte nettoyé et l’en-tête `Location` avec l’adresse de lecture. Le premier numéro est 1.

## Exemple

Un corps contenant `  Brise  ` donne `Brise`. Le client peut ensuite lire ce texte par `GET /messages/1`.

## Démarche

Travaillez d’abord sans indice. Vérifiez le cas proposé sur papier, complétez le code et lancez les tests. Choisissez ensuite un autre exemple pour votre démonstration.

## À démontrer

Envoyez un message vide entre deux textes corrects. Prévoyez l’adresse du second.
