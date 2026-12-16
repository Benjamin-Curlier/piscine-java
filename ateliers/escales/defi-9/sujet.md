# Les nouvelles du quai

Chaque port veut afficher les numéros de ses seules annonces publiées, de la plus récente à la plus ancienne.

## Votre défi

Ajoutez à `TableAvis` une méthode de recherche Spring Data JPA par port et par publication, triée sur l’identifiant décroissant. Dans `numeros`, utilisez-la pour renvoyer les identifiants correspondants. La comparaison du port est exacte. L’entité `Avis` ne révèle ni son port ni sa publication. C’est la requête du dépôt qui sélectionne les avis.

## Exemple

Si les avis 2 et 5 de Brume sont publiés et que le numéro 6 est encore un brouillon, le résultat est `[5, 2]`.

## Démarche

Travaillez d’abord sans indice. Vérifiez le cas proposé sur papier, complétez le code et lancez les tests. Choisissez ensuite un autre exemple pour votre démonstration.

## À démontrer

Ajoutez un avis publié pour un autre port puis montrez qu’il ne figure jamais dans la liste du premier.
