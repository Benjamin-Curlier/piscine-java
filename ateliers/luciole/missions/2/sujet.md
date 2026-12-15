# Tenir le cap

Votre bateau part de la case 22 sur une carte de cinq lignes et cinq colonnes. Une instruction le déplace d’une case.

## Votre mission

Dans `Navigation.java`, complétez le sud `S`, l’est `E` et l’ouest `O`. Le nord `N` est fourni. Une direction inconnue, un récif ou le bord de la carte laissent le bateau sur sa case.

## Exemple à reproduire

Depuis 22, essayez séparément `N`, `E`, `S` et `O`. Vous devez obtenir 17, 23, 22 et 21. Depuis 4, aller à l’est doit rendre 4.

## Repères

Les cases 11 et 13 sont des récifs. La première ligne va de 0 à 4, la dernière de 20 à 24. Le reste de la division par cinq indique la colonne. Pour tester une lettre, reprenez le modèle du nord.

## Comment le vérifier

Lancez les tests des deux premières missions. Ouvrez **Jouer avec mon Java** et essayez le sud au port, puis deux fois le nord et une fois l’ouest. Le dernier mouvement tente d’entrer sur le récif 11. Vérifiez que le bateau reste sur la case 12.

## À essayer ensuite

Vérifiez les quatre coins sur une feuille quadrillée.
