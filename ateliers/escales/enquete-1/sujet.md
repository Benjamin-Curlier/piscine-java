# Le nom fantôme

La caisse de bord affiche le mot bateau. Le pilote attend Lune.

## Votre enquête

Réparez la ligne d’affichage de `Etiquette.java`. Elle doit suivre le contenu de la variable `bateau`, même si ce nom change. Un test remplace Lune par un autre nom pour le vérifier.

En haut de la classe, `bateau` est une valeur partagée, comme `NOM` dans la mission 1. Laissez le mot `static` qui la précède.

## Exemple

Avec `static String bateau = "Lune";`, la console doit écrire `Lune` puis revenir à la ligne. Si la variable contient `Marin`, elle écrit `Marin`.

## Démarche

Lancez les tests avant toute modification. Reproduisez le premier échec, formulez une hypothèse puis changez une seule chose. Relancez les tests et expliquez votre réparation.

## À démontrer

Remplacez provisoirement Lune par Marin. Quelle ligne doit changer à l’écran ? Rétablissez Lune pour les tests.
