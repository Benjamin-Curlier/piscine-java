# Mon gestionnaire en console

Votre projet utilise vos fichiers Java de l’atelier 6. Les classes du menu et du
service sont dans un dossier séparé. Vous pouvez les modifier librement. Le formateur
évalue votre démonstration à l’aide du sujet complet accessible dans **Consignes**.

## 1. Essayez le menu

Cliquez sur **Exécuter le scénario**. Les lignes de `scenario.txt` arrivent dans
`Scanner` comme si vous les aviez tapées. Pour voir la liste des fichiers, cliquez
sur `Main.java` au-dessus du code. Modifiez le titre dans `scenario.txt` puis rejouez
le scénario. Le premier programme lit le titre sans le mémoriser.

## 2. Avancez par petites étapes

1. Dans `ServiceTaches.java`, ajoutez les méthodes pour créer et lister. Appelez-les
   depuis le menu. Vérifiez que deux tâches avec le même titre reçoivent deux numéros.
2. Implémentez `fait 1`. Pour un numéro absent, levez votre exception et interceptez-la
   dans le menu. Après `fait 999`, la commande `lister` doit encore fonctionner.
3. Reliez `FichierTaches` et `Chargement` au service. Enregistrez dans
   `donnees/taches.csv` avec `sauver` et `quitter`. Le dossier `donnees` est préparé
   à chaque lancement. Gérez les problèmes de lecture avant de permettre une sauvegarde.
4. Remplacez `scenario.txt` par les deux lignes suivantes, puis relancez.

```text
lister
quitter
```

Votre tâche doit réapparaître avec le bon statut. Depuis **Mes fichiers**, retrouvez
`ateliers/06-fichier/projet/donnees/taches.csv`. Sur une copie de travail, ajoutez
une ligne incorrecte entre deux lignes valides. Quelle ligne est signalée ?

## 3. Faites une démonstration

Complétez `README.md`, montrez une erreur corrigée puis faites essayer un autre scénario
au formateur. Un programme qui se termine normalement a fini de s’exécuter.
Le résultat fonctionnel est à vérifier ensemble.
