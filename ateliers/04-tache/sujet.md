# Une tâche change de statut

Créez d’abord avec le formateur une classe ordinaire à trois champs. Comparez son
constructeur avec la déclaration de `Tache`. Le `record` fourni mémorise un numéro,
un titre et un statut. `Statut` donne la liste des états autorisés.

1. Dessinez deux tâches de même titre avec les numéros 2 et 7. Barrez « à faire » sur la seconde.
2. Ouvrez `Tache.java`. Complétez `terminer()`. Construisez une nouvelle tâche avec
   le même identifiant et le même titre. Le statut obtenu doit être `FAITE`.
3. Vérifiez que la version initiale est intacte et que terminer une tâche déjà faite
   donne une valeur égale. Lisez `TacheTest.java` pour retrouver ces deux exigences.

**À montrer** — Expliquez la différence entre `tache.terminer();` et
`tache = tache.terminer();`. Où se trouve le résultat dans chaque cas ?
