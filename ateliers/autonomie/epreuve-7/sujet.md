# L’inventaire du quai

La table `stock(quai VARCHAR, quantite INT, disponible BOOLEAN)` contient un lot par ligne.
Renvoyez la somme des quantités disponibles pour le quai demandé. Renvoyez 0 quand aucun lot ne convient.
Le nom du quai peut contenir une apostrophe. Utilisez un `PreparedStatement` avec un paramètre `?`.
La connexion est utilisée ensuite par l’appelant et doit rester ouverte.

Au quai `Est`, deux lots disponibles de 4 et 7 unités et un lot indisponible de 9 donnent 11.
En SQL, `SUM(quantite)` additionne une colonne. `COALESCE(SUM(quantite), 0)` donne zéro quand la somme est absente.
