# La station muette

Le client HTTP reçoit le statut 200 pour une station qui n’existe pas et croit que le relevé est disponible.

## Votre enquête

Réparez `GET /stations/{id}` dans le contrôleur. La station 7 existe. Elle annonce `Calme` avec le statut 200. Un numéro absent doit rendre 404 avec un corps vide.

## Exemple

`GET /stations/71` doit donner 404. `GET /stations/7` continue de rendre 200.

## Démarche

Lancez les tests avant toute modification. Reproduisez le premier échec, formulez une hypothèse puis changez une seule chose. Relancez les tests et expliquez votre réparation.

## À démontrer

Comparez un numéro absent et le texte abc à la place du numéro. Qui rejette le texte ?
