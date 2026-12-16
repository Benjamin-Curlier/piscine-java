# Le voyage complet

Vous reliez le déplacement, la lumière des phares et la réserve. Le bouton de jeu pourra ensuite appeler votre code Java.

## Votre mission

Dans `Traversee.java`, complétez `avancer`. Si le jeu est fini ou le déplacement impossible, rendez la traversée actuelle. Sinon, créez un nouvel état, déduisez une unité et mettez à jour les phares avec la position d’arrivée.

## Exemple à reproduire

Depuis 20 avec 10 unités et C allumé, le nord doit donner 15, 9 unités et CA. L’ancien état reste inchangé.

## Repères

Le port est en 22. Le retour après les trois phares vaut 100 points, plus 5 par unité restante. L’arrivée à zéro est une victoire si ces conditions sont réunies. Une partie terminée ne bouge plus.

## Comment le vérifier

Commencez par les tests de la mission 4. Les missions précédentes sont vérifiées avec elle. Les fichiers des neuf missions composent un seul projet.

## À essayer ensuite

Gagnez une traversée. Dans **Relire mon trajet**, retrouvez votre suite de caps.
Recopiez la commande dans le terminal de la Piscine et comparez la position,
l’énergie, l’ordre des trois phares et le score. Essayez ensuite une deuxième
route qui commence par un autre phare.

Jouez avec votre propre moteur. Parvenez-vous à rentrer avec au moins deux unités ?
