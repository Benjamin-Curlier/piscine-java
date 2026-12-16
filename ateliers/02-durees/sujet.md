# Combien de temps prendra la tâche ?

Ouvrez `Durees.java`. Lisez `main` comme une recette. Deux de ses lignes appellent les
méthodes `lireDuree` et `categorie`, écrites plus bas dans le fichier. Chaque `return`
renvoie une valeur à `main`, qui a appelé la méthode. Modifiez seulement les deux `TODO`.

1. Travaillez d’abord dans `categorie`. De 1 à 15 minutes incluses, renvoyez `"courte"`.
   Au-delà, renvoyez `"longue"`. Préparez un exemple de chaque côté de la limite.
2. Dans `lireDuree`, le premier `nextInt()` lit un entier. Tant que la valeur lue est
   inférieure ou égale à zéro, demandez un nouvel entier et remplacez la valeur de `minutes`.
   Les saisies sont des entiers. Arrêtez la lecture dès le premier nombre positif.
3. Vérifiez le scénario `0 -2 1 4`. La réponse doit être `1` et le `4` doit rester disponible.

Ouvrez **Essai libre avec mes saisies** sous l’éditeur. Entrez `0`, `-2` et `16`,
un nombre par ligne, puis cliquez sur **Essayer mon programme**. Après correction,
le programme classe 16 dans la catégorie `longue`. Lancez aussi les tests. Ils vérifient
`categorie` et `lireDuree`. L’étape 3 explique comment ils sont écrits.
**À montrer** — Suivez sur papier la valeur de `minutes` à chaque lecture.
Changez le seuil à 20, proposez deux nouveaux exemples, puis remettez 15.
