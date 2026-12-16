# Le nom fantôme

La caisse de bord affiche le mot bateau. Le pilote attend Lune.

## Votre enquête

Réparez la ligne d’affichage de `Etiquette.java`. Elle doit suivre la valeur de la variable `bateau`, même quand cette valeur change. Un test remplace Lune par un autre nom pour le vérifier.

En haut de la classe, `bateau` est une variable partagée. Le test lit et modifie lui-même sa valeur. Gardez le mot `static` qui la précède. N’ajoutez ni `final` ni `private` : le test ne pourrait plus la modifier.

## Exemple

Avec `static String bateau = "Lune";`, la console doit écrire `Lune` puis revenir à la ligne.

## Démarche

Lancez les tests avant toute modification. Reproduisez le premier échec, formulez une hypothèse puis changez une seule chose. Relancez les tests et expliquez votre réparation.

## À démontrer

Remplacez provisoirement Lune par Marin. Quelle ligne doit changer à l’écran ? Rétablissez Lune pour les tests.
