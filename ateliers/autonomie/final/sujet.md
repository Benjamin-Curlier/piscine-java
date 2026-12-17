# La relève du port

L’équipe du matin veut connaître les tâches restantes sans relire toute la liste.
Livrez `GET /taches/bilan` dans l’API de l’atelier 9. Vous travaillez sur votre propre code de l’atelier,
complété par le contrôleur `BilanTaches.java` de cette fiche.

## Votre contrat

La nouvelle adresse renvoie 200 et un objet JSON avec trois entiers.
Après trois créations suivies d’une seule tâche terminée, on attend ce résultat.

```json
{"aFaire":2,"faites":1,"total":3}
```

- Avec une liste vide, les trois compteurs valent 0.
- Comptez les tâches, même si deux titres sont identiques. Terminer deux fois une tâche ne compte qu’une fois.
- Une tâche rouverte retrouve sa place dans `aFaire`. Le total reste la somme des deux groupes.
- Les adresses de l’atelier 9, la validation des titres, les filtres et la conservation des statuts doivent continuer à fonctionner.

## Livrer sans aide

1. Si nécessaire, terminez l’atelier 9. Votre service peut désormais lister les tâches avec ou sans filtre.
2. Sur papier, prévoyez le bilan après deux créations, un changement de statut puis un redémarrage.
3. Complétez `lire` et cliquez sur **Évaluer mon API**. La première exécution prend du temps.
4. Si une vérification reprise de l’atelier 9 échoue, retournez modifier l’atelier 9 puis relancez l’évaluation ici.

L’évaluateur assemble une copie temporaire, ouvre de vrais serveurs HTTP locaux sur des ports libres et redémarre Spring avec une base H2 de test.
Il laisse vos fichiers et vos données de travail en place. Le serveur de l’atelier 9 utilisé séparément ne contient pas cette extension.

## Essayer votre API dans le navigateur

1. Cliquez sur **Démarrer le serveur** puis sur **Ouvrir le client HTTP**. L’exemple **Bilan du port** est sélectionné.
2. Envoyez la requête. Notez le total. Essayez **Création**, puis **Changement de statut**. Revenez au bilan et vérifiez les trois nombres.
3. Arrêtez puis relancez le serveur de cette fiche. Rouvrez le client et comparez le bilan. Arrêtez le serveur en fin d’essai.

Vos tâches de démonstration sont conservées dans `ateliers/autonomie/final/donnees`, à part de celles de l’atelier 9.
Cet essai manuel ne modifie pas votre évaluation. Après un changement dans le code, redémarrez le serveur pour le voir.
