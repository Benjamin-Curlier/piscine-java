# Les archives du port

Chaque départ crée une ligne en base. Une partie en cours et une partie perdue doivent rester hors du classement.

## Votre mission

Dans `Journal.java`, modifiez la requête SQL de `victoires`. Lisez les pseudos et points de la table `partie` lorsque le booléen `gagnee` est vrai. Gardez les résultats dans l’ordre des identifiants croissants.

## Exemple à reproduire

Deux victoires du même pilote produisent deux lignes. La classe `Palmares` s’occupera ensuite de retenir le meilleur score.

## Repères

La connexion et la fermeture des ressources sont fournies. Le tri est déjà en place. Utilisez `gagnee` pour exprimer le critère métier.

## Comment le vérifier

Commencez par les tests de la mission 7. Les missions précédentes sont vérifiées avec elle. Les fichiers des neuf missions composent un seul projet.

## À essayer ensuite

Ajoutez au test une partie en cours du même pseudo qu’un vainqueur.
