# Lire une nouvelle valeur

La condition `minutes <= 0` décide de refaire un tour. Sans une nouvelle lecture à
l’intérieur du `while`, la condition resterait vraie après un zéro. Le test de
`lireDuree` abandonne alors au bout de deux secondes. Le choix de la
catégorie vient après cette boucle. Dans `categorie`, une seule comparaison
`minutes > 15` suffit puisque le bloc précédent garantit déjà une durée positive.
