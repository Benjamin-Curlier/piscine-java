# Tous les quais sont occupés

Le port réserve un quai. La base annonce que tous sont occupés.

## Votre enquête

Réparez `reserver`. Seul le numéro demandé doit passer de libre à occupé. La méthode renvoie le nombre de lignes modifiées. Un numéro absent ou déjà occupé ne change rien.

## Exemple

Avec les quais 2 et 7 libres, réserver le 7 rend 1. Une deuxième demande pour le 7 rend 0. Le 2 reste libre.

## Démarche

Lancez les tests avant toute modification. Reproduisez le premier échec, formulez une hypothèse puis changez une seule chose. Relancez les tests et expliquez votre réparation.

## À démontrer

Montrez quelle ligne est encore disponible après réservation. Rejouez la même demande.
