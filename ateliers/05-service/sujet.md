# Choisir la bonne tâche

`ServiceTaches` porte les actions de l’utilisateur. `DepotTaches` annonce les
opérations de stockage. `DepotMemoire` les réalise avec une table dont les clés
sont des identifiants. Le constructeur du service reçoit le dépôt à utiliser.

1. Dans `ServiceTachesTest`, suivez l’ajout de deux tâches de même titre.
   Notez le numéro de chacune. Les identifiants commencent à 1 dans un dépôt vide.
2. Complétez `ServiceTaches.terminer` en parcourant les tâches avec une boucle.
   Cherchez le numéro demandé. Enregistrez la tâche terminée sous le même numéro et
   renvoyez `true`. Si le numéro manque, renvoyez `false` et gardez la liste intacte.
3. Dessinez la table après deux appels avec le même numéro. Relancez les tests.

**À montrer** — Branchez un menu avec `Scanner` qui appelle le service. Essayez
`ajouter`, `lister` et `fait 2`. Le service peut être testé sans saisir de texte.
