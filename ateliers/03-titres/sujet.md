# Mon premier test rouge

Ouvrez côte à côte `Titres.java` et `TitresTest.java`. Un test demande à la méthode
un résultat pour une entrée précise et vérifie ce résultat. `assertTrue` exige la
valeur `true` et `assertFalse` exige la valeur `false`.

1. Prévoyez le résultat de `titreValide` pour `"Lire"`, `""` et `"   "`.
   Les titres de cet atelier sont toujours non nuls.
2. Lancez les tests avant toute modification. Trois tests doivent s’exécuter.
   Relevez le nom de celui qui échoue et expliquez pourquoi les deux autres passent.
3. Comparez `isEmpty()` et `isBlank()`. Corrigez la méthode et relancez.
4. Ajoutez votre propre méthode annotée `@Test`. Un titre entouré d’espaces comme
   `"  Lire  "` reste valide. Vérifiez que le nombre de tests est passé de trois à quatre.

**À montrer** — Sur un tableau de trois titres, retrouvez avec une boucle le premier
titre valide. Décidez du résultat lorsque le tableau ne contient aucun titre lisible.
