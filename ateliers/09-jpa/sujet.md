# Retrouver les tâches après redémarrage

`DepotJpa` remplace le rangement en mémoire. La base H2 de l’application utilise
`donnees/taches.mv.db` sous le dossier de lancement. Les tests travaillent sur
une base temporaire séparée. Ouvrez `EntiteTache` et repérez la clé générée,
le statut enregistré par son nom et la conversion vers le `record Tache`.

## 1. Conserver un changement de statut

Créez une tâche, terminez-la, relisez-la. Le premier résultat du `PATCH` semble
correct. La lecture suivante révèle l’oubli dans `DepotJpa.enregistrer`.

Retrouvez la ligne avec `findById`. Si le numéro manque, levez `TacheIntrouvable`.
Modifiez l’entité dans la transaction et renvoyez sa représentation métier.
Relancez `ApiTachesTest`. Démarrez le serveur, créez deux tâches, terminez la seconde.
Arrêtez puis redémarrez le serveur depuis le même dossier. Relisez les deux adresses.

## 2. Livrer un filtre demandé par un utilisateur

Une personne souhaite voir uniquement les tâches terminées. Lisez `FiltreTest`.
Avant de coder, ajoutez un cas qui demande `FAITE` avec une seule tâche à faire.
Attendez 200 et un tableau vide. Observez ce test en échec.

- `GET /taches` garde la liste complète dans l’ordre des identifiants.
- `GET /taches?statut=FAITE` et `GET /taches?statut=A_FAIRE` filtrent dans la base.
- `GET /taches?statut=INCONNU` répond 400 avec une explication.

Faites circuler le paramètre facultatif depuis le contrôleur jusqu’au dépôt.
Ajoutez à `TableTaches` une méthode de recherche dérivée triée par numéro.
Vérifiez aussi l’absence de filtre. Relisez votre modification Git et notez, pour
chaque fichier, ce que votre changement apporte au filtre. Dans **Mon guide**,
ouvrez ensuite le projet **La relève du port**.
Il réutilise votre API pour calculer un bilan et contrôle les données après redémarrage.

**À montrer** — Expliquez le trajet complet de la requête et reproduisez la
démonstration après redémarrage. Présentez le test ajouté et son premier échec.
