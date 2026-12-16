## Relire le même ensemble une seule fois

Le contrôleur demande toutes les tâches au service de l’atelier 9.
Une seule lecture donne une liste cohérente. Un passage compte celles au statut `FAITE`.
Il reste exactement deux statuts possibles, donc `total - faites` donne le nombre à faire.

Si le total est correct mais que la tâche redevient `A_FAIRE` au redémarrage, examinez la transaction de `DepotJpa.enregistrer` à l’atelier 9.
Si l’adresse de bilan renvoie 400, vérifiez l’orthographe de la route et les annotations du contrôleur.

Fermez le corrigé. Comment testeriez-vous une relance avec une seule tâche déjà terminée ?
