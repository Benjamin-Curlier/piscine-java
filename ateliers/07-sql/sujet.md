# Du fichier à une table SQL

Vous reprenez le travail du gestionnaire. Chaque tâche occupe une ligne dans une
table. Le test ouvre une base H2 vide en mémoire et exécute `src/main/resources/schema.sql`.
Chaque test repart de zéro.

1. Lisez le schéma. Distinguez l’identifiant généré par la base, le titre obligatoire
   et les deux valeurs de statut autorisées. Dessinez la table après deux ajouts.
2. Suivez `ajouter` dans `DepotJdbc.java`. Les `?` réservent les emplacements des valeurs.
   Le premier paramètre porte le numéro 1. Essayez le titre `Lire l'article`.
3. Complétez `lister`. Demandez les colonnes `id`, `titre` et `statut` de la table
   `tache`, filtrez sur le statut souhaité et triez par identifiant croissant.
   Préparez la requête, renseignez le paramètre et lisez chaque ligne avec `lire`.
4. Complétez `terminer` avec une mise à jour paramétrée. Le numéro identifie la
   ligne à changer. Renvoyez le compteur de `executeUpdate()`. Fermez les ressources
   avec `try` comme dans `ajouter`. Le test se charge de fermer la connexion.

**À montrer** — Créez deux tâches, terminez la seconde, puis essayez le numéro 999.
Comparez le nombre de lignes modifiées dans les deux cas. Expliquez à quoi sert
la clause `WHERE` et pourquoi le titre n’est pas concaténé au texte SQL.
