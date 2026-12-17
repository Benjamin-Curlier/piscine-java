---
id: livrer
sidebar_position: 8
title: "Ajouter un filtre et présenter son travail"
---

# Ajouter un filtre et présenter son travail

## Pourquoi ce chapitre

Une utilisatrice vient de terminer une dizaine de tâches. Elle veut contrôler son
travail et demande « Pouvez-vous me montrer seulement les tâches terminées ? ».
Vous allez partir de cette demande, préciser le résultat, écrire un test puis
vérifier le résultat sur une autre liste de tâches.

## Ce que vous saurez faire

- Décrire le comportement d’une évolution avec des exemples.
- Transmettre un paramètre facultatif depuis HTTP jusqu’à la base.
- Vérifier que les utilisateurs actuels conservent le même résultat.

## 1. Poser les exemples avant de coder

Une demande en langage courant laisse des questions ouvertes. Faut-il garder l’ordre ?
Que répondre à un statut inconnu ? Des exemples chiffrés fixent ces réponses avant
la première ligne de code.

### Exemple

Supposez trois tâches portant les numéros 2, 7 et 11. Les tâches 2 et 11 sont
terminées. Les résultats restent triés par numéro croissant.

| Requête | Code HTTP | Résultat |
|---|---|---|
| `GET /taches` | 200 | 2, 7, 11 |
| `GET /taches?statut=FAITE` | 200 | 2, 11 |
| `GET /taches?statut=A_FAIRE` | 200 | 7 |
| `GET /taches?statut=INCONNU` | 400 | Explication du statut accepté |

Ajoutez un cas. En présence d’une seule tâche à faire, la demande des tâches
terminées doit renvoyer `[]`. Ce cas distingue une lecture filtrée d’une simple
liste de toutes les tâches.

## 2. Commencer par un test rouge

Ouvrez `FiltreTest`. Reprenez la structure du premier test. Insérez une tâche
à faire. Envoyez la requête pour `FAITE`. Vérifiez le code 200 et une taille zéro
avec `jsonPath("$", hasSize(0))`. Exécutez le test. Expliquez pourquoi vous recevez
une tâche. Conservez une trace de ce résultat dans vos notes.

Si le test était déjà vert, vérifiez que le jeu de données contient réellement une
tâche et que le compteur de tests a augmenté.

### Exemple

Le chapitre JPA écrit un test rouge dans un autre projet, qui prête du matériel.
Lisez-le dans la partie [Filtrer dans la base](jpa.md#5-filtrer-dans-la-base).
Le test demande le matériel prêté alors que la table contient aussi un matériel
disponible. Avant toute modification, la réponse contient ce matériel et l’attente
`hasSize(2)` échoue. C’est l’échec prévu. Il prouve que le test observe bien le
filtre et pas seulement le code 200.

Votre test vérifie un autre cas : un filtre valide qui ne trouve aucune tâche.
Partez du premier test de `FiltreTest` plutôt que de l’exemple : il utilise déjà
vos classes et vos valeurs.

## 3. Faire circuler une information

Suivez un paramètre en partant du contrôleur. Chaque couche a un seul rôle.

1. **Contrôleur.** Il lit l’adresse HTTP. Déclarez le paramètre `statut` avec
   `@RequestParam(required = false)`. Choisissez le type `Statut`. Spring saura
   convertir les deux noms valides.
2. **Service.** Il choisit la lecture à faire. En l’absence du paramètre, reprenez
   le chemin qui lit toutes les tâches. Avec un statut, demandez une recherche
   ciblée au dépôt.
3. **Interface et dépôt.** L’interface annonce ce que le service peut demander.
   Déclarez l’opération dans `DepotTaches`. Implémentez-la dans `DepotJpa` et
   transformez les entités reçues en objets `Tache`.
4. **Table.** Elle interroge la base. Spring Data écrit la requête à partir du nom
   de la méthode : `findBy`, puis la propriété cherchée, puis `OrderBy` et la
   propriété de tri suivie de `Asc`. Construisez ce nom sur papier, morceau par
   morceau, puis ajoutez sa signature dans `TableTaches`.

Relancez la suite complète. L’ancien test de création et de relecture doit rester vert.
Montrez ensuite les quatre requêtes dans le client HTTP.

### Exemple

Le même chapitre JPA suit un filtre par état à travers ces quatre couches, dans le
projet de prêt de matériel. Il décompose aussi le nom de sa recherche. Relisez
[cet exemple](jpa.md#5-filtrer-dans-la-base), puis répondez à ces questions avant
d’écrire votre code.

- Que doit renvoyer `ServiceTaches` quand le paramètre `statut` manque ?
- Quelle méthode de `DepotJpa` transforme déjà une liste d’entités en liste de tâches ?
- Quelle propriété de `EntiteTache` cherchez-vous ? Quel nom de recherche en déduisez-vous ?
- L’exemple range le matériel par nom. Quel test de `FiltreTest` échoue si votre
  recherche ne trie pas les tâches par numéro ?

Pour le statut, le paramètre a le type `Statut`. Spring convertit `FAITE` en
constante de l’`enum`. Une valeur inconnue lève `MethodArgumentTypeMismatchException`,
que `ErreursHttp` transforme déjà en réponse 400.

### À retenir

> - `@RequestParam(required = false)` rend le paramètre facultatif : `null` signifie « pas de filtre ».
> - Une méthode dérivée comme `findBy…OrderBy…Asc` confie la sélection et le tri à la base.
> - Le test rouge du début doit passer au vert sans changer les autres tests.

## Erreurs fréquentes

- Rendre le paramètre obligatoire et casser `GET /taches`.
- Ignorer une valeur inconnue et renvoyer toute la liste.
- Charger toutes les lignes pour les filtrer ensuite en Java. Ici, l’objectif
  est de confier la sélection à la base, comme dans l’atelier SQL.

## Exercice guidé

Préparez un commit qui décrit le besoin. Dans le terminal système de votre espace
de travail, vérifiez les changements avec `git status` et `git diff`. Relisez
uniquement les fichiers de l’atelier 9 avant de les inclure dans le commit.
Notez le résultat attendu, le premier échec observé, les changements effectués et la façon
de relancer l’application. Rejouez votre exemple en suivant uniquement vos notes.

## Livrer le bilan du port

Dans **Mon guide**, ouvrez le projet final de l’étape 9. Vous allez ajouter
`GET /taches/bilan` à votre API. Prévoyez le résultat après deux créations et
deux changements de statut sur la même tâche. Gardez cette prévision pour la suite.

Le bouton **Évaluer mon API** lance les tests sur une copie de votre code.
Pour voir la nouvelle route, démarrez le serveur **depuis le projet final** et
ouvrez le client HTTP. Essayez **Bilan du port**, réalisez vos deux créations puis
vos deux modifications. Qu’est-ce qui a changé ? Arrêtez puis relancez le serveur
et vérifiez les nombres une dernière fois. Le projet utilise sa propre base H2.

## Points de contrôle

- Pouvez-vous changer les données de départ et prévoir le nouveau résultat ?
- Pouvez-vous montrer où une valeur inconnue devient une réponse 400 ?
- La modification fonctionne-t-elle toujours si le serveur est redémarré ?
- Si une personne demande un tri par titre, par quel exemple commenceriez-vous ?

## Ressources

Consultez [les méthodes de requête de Spring Data JPA](https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html)
et [le chapitre sur les revues Git](../module-6-tests-git/6-8-git-workflow-pr.md).

## Étape suivante

[Faire le bilan du parcours](../parcours.md)
