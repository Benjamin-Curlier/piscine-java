## Distinguer une valeur et un calcul

`phare` désigne un texte et `reserve` un entier. `reserve - 3` est calculé avant l’affichage.
Avec 12 au départ, il reste 9. Un `17` écrit directement passerait le premier test, pas le second.
Celui-ci place 12 dans `reserve` et attend 9. Les tests observent les lignes produites, sans imposer une façon de les calculer.
