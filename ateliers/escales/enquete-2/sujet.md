# La victoire disparue

Le bateau accoste au dernier coup avec trois phares allumés. L’écran affiche une panne.

## Votre enquête

Corrigez la priorité des règles de `bilan`. Le retour au port avec trois phares est une victoire, même à zéro. Sinon, une réserve vide signifie une panne. Les autres parties continuent.

## Exemple

`bilan(true, 3, 0)` doit rendre `"GAGNÉ"`. En mer, la même réserve donne `"PANNE"`.

## Démarche

Lancez les tests avant toute modification. Reproduisez le premier échec, formulez une hypothèse puis changez une seule chose. Relancez les tests et expliquez votre réparation.

## À démontrer

Justifiez le résultat pour une arrivée avec deux phares et zéro unité.
