# Le bulletin qui s’efface

Le service indique qu’un avis a été publié. Une nouvelle lecture de la base le montre encore en brouillon.

## Votre enquête

Réparez `publier` pour qu’un avis retrouvé soit effectivement enregistré. Si le numéro manque, renvoyez faux sans créer d’avis. La réparation tient en une ligne, sans compter un éventuel import.

## Exemple

Un premier appel sur un brouillon rend vrai. Une lecture séparée du même identifiant doit obtenir `isPublie()` vrai.

## Démarche

Lancez les tests avant toute modification. Reproduisez le premier échec, formulez une hypothèse puis changez une seule chose. Relancez les tests et expliquez votre réparation.

## À démontrer

Expliquez pourquoi vérifier uniquement la valeur de retour ne suffit pas. Relisez une deuxième fois le même enregistrement.
