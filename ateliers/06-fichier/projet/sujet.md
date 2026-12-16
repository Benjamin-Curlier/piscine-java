# Mon gestionnaire en console

Votre projet utilise vos fichiers Java de l’atelier 6. Les classes du menu et du
service sont dans un dossier séparé. Vous pouvez les modifier librement. Les **Consignes** donnent le sujet d’origine. En autonomie, utilisez le bouton
**Vérifier mon projet** pour faire contrôler votre travail.

## 1. Essayez le menu

Cliquez sur **Exécuter le scénario**. Les lignes de `scenario.txt` arrivent dans
`Scanner` comme si vous les aviez tapées. Pour voir la liste des fichiers, cliquez
sur la liste au-dessus du code. Modifiez le titre dans `scenario.txt` puis rejouez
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

## 3. Vérifier mon projet

Le bouton **Vérifier mon projet** compile une copie de vos fichiers dans un dossier
temporaire. Il conserve votre fichier CSV et votre scénario. Ces quatre contrôles sont indépendants
de la simple exécution du scénario.

1. Deux ajouts du titre `Marée` donnent deux numéros positifs distincts. `sauver` écrit
   les deux lignes même si la saisie se termine sans `quitter`.
2. Un fichier contient les numéros 2 et 7 avec le même titre et une ligne incorrecte
   entre eux. Signalez « Ligne 2 ignorée ». Affichez le numéro 999 s’il manque puis continuez le menu.
3. `fait 7` laisse la première tâche à faire. La suivante porte un numéro supérieur à 7.
   `quitter` enregistre les trois tâches au format `id,titre,statut`.
4. Après relance, `lister` affiche le numéro, le titre et le statut `A_FAIRE` ou `FAITE` sur chaque ligne.

En cas d’erreur, ouvrez **Correction** après une vérification. Complétez `README.md`
en racontant une erreur corrigée et la manière de la reproduire.
