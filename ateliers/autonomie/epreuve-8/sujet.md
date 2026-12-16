# Le feu de départ

Le poste de contrôle reçoit `GET /passage?energie=…`. Une réserve valide va de 0 à 20 inclus.
Le bateau peut partir à partir de 4 unités.

| Demande | Code HTTP | Corps exact |
| --- | --- | --- |
| Réserve de 0 à 3 | 200 | `attente` |
| Réserve de 4 à 20 | 200 | `départ` |
| Nombre hors limites | 400 | `réserve invalide` |

Conservez le paramètre `energie` obligatoire. Spring doit refuser un paramètre absent ou non numérique.
Le contrôleur lit la demande sans modifier le bateau.
