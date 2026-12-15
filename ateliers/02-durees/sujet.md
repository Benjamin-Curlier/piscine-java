# Combien de temps prendra la tâche ?

Ouvrez `Durees.java`. Lisez `main` comme une recette. Les lignes qui appellent
`lireDuree` et `categorie` déclenchent les deux blocs du même nom plus bas dans le fichier.
Chaque `return` rend une valeur au bloc qui l’a appelé. Modifiez seulement les deux `TODO`.

1. Travaillez d’abord dans `categorie`. De 1 à 15 minutes incluses, renvoyez `"courte"`.
   Au-delà, renvoyez `"longue"`. Préparez un exemple de chaque côté de la limite.
2. Dans `lireDuree`, le premier `nextInt()` lit un entier. Tant que la valeur lue est
   inférieure ou égale à zéro, demandez un nouvel entier et remplacez la valeur de `minutes`.
   Les saisies sont des entiers. Arrêtez la lecture dès le premier nombre positif.
3. Vérifiez le scénario `0 -2 1 4`. La réponse doit être `1` et le `4` doit rester disponible.

Vous pouvez lancer `main` dans l’éditeur pour essayer au clavier.
**À montrer** — Suivez sur papier la valeur de `minutes` à chaque lecture.
Changez le seuil à 20, proposez deux nouveaux exemples, puis remettez 15.
