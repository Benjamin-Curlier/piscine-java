# Le carnet après la pluie

La pluie a brouillé un relevé d’énergie. Chaque ligne du fichier UTF-8 contient normalement un entier de 0 à 20 inclus.
Acceptez les espaces autour du nombre. Ignorez une ligne vide, illisible ou hors limites.
Continuez jusqu’à la fin et renvoyez la somme. Le fichier ne doit jamais changer.

Les lignes `4`, `brume`, `-2` et ` 7 ` donnent 11.
Si le fichier lui-même est absent, laissez remonter `IOException`.
Les relevés valides sont assez peu nombreux pour que la somme tienne dans un `int`.
