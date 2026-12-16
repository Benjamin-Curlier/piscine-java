---
id: parcours
slug: /parcours
sidebar_position: 1.75
title: "Votre parcours en neuf étapes"
description: "Neuf étapes pour passer d’une tâche affichée dans la console à une API Spring Boot qui la conserve en base, avec les ateliers, les exercices et les lectures associées."
---

{/* Généré par scripts/sync-parcours.py depuis ateliers/parcours.json. */}

# Votre parcours en neuf étapes

Vous allez transformer une tâche affichée dans la console en une tâche enregistrée dans une base et accessible depuis un navigateur. À chaque étape, alternez un essai, une courte lecture et une modification personnelle.

Commencez par [le premier essai](demarrage-rapide.md). Dans l’application, cliquez sur **Mon parcours** pour ouvrir les ateliers et les exercices. Les chapitres sont des ressources à consulter au fil des besoins. Vous pouvez revenir sur une étape à tout moment.

Vous apprenez seul ? **Mon guide** propose une prochaine action. Lisez le conseil de Lumi dans la fiche, puis essayez de prévoir deux résultats de suite et passez l’épreuve de l’étape. Si vous bloquez, reprenez l’exemple proposé et relancez vos tests. Pour les démonstrations, expliquez la modification à voix haute et testez une variante sans rouvrir le corrigé.

Pour essayer le jeu, ouvrez **Cap Luciole → Jouer en découverte**. Retrouvez la même escale après chaque atelier. Les missions font évoluer un seul jeu. Les enquêtes vous proposent une panne à expliquer et les défis une nouvelle règle à tester.

Dans une fiche, **Indices** donne un coup de pouce à la fois. Dans **Révisions**, quatre cartes préparent le prochain essai. Le défi de la semaine se termine par une démonstration au clavier.

## 1. Mon premier programme

Retrouver la ligne qui produit un message et savoir la modifier.

**Dans `MesTaches.java`** — Ouvrez MesTaches.java et prévoyez les quatre lignes. Lancez le programme, changez le titre et la durée, puis enregistrez avant de relancer.

Après l’essai sur les tâches, passez à 1.1.1. Lisez le chapitre sur les variables avant 1.1.2 et celui sur le clavier avant 1.1.3.

**Entraînement** — `1.1.1` · `1.1.2` · `1.1.3`

**Cap Luciole · escale 1** · Baptême du bateau. Enquête « Le nom fantôme ». Défi « Un billet pour le large ».

**À lire selon vos besoins** — [Comprendre son premier programme Java](module-1-fondamentaux/1-1-installer-java.md) · [Lire une erreur et déboguer](module-1-fondamentaux/1-8-lire-une-erreur.md) · [Variables et types primitifs](module-1-fondamentaux/1-2-variables-types-primitifs.md) · [Entrées clavier](module-1-fondamentaux/1-4-entrees-clavier.md)

> Je peux changer le titre sans toucher aux instructions d’affichage. Je sais retrouver le fichier et la ligne d’une erreur de compilation.

**Pour aller plus loin** — Ajoutez le nom du responsable sur une cinquième ligne.

## 2. Conditions et boucles

Expliquer comment le programme choisit une action et à quel moment il s’arrête.

**Dans `Durees.java`** — Refusez les durées nulles ou négatives. Classez les durées de 1 à 15 minutes comme courtes et les autres comme longues.

Essayez une condition avant d’ajouter une boucle. Pour Fibonacci, suivez les deux valeurs précédentes sur papier.

**Entraînement** — `1.2.1` · `1.2.2` · `1.2.3` · `1.3.1` · `1.3.2` · `1.3.3` · `1.3.4`

**Cap Luciole · escale 2** · Tenir le cap. Enquête « La victoire disparue ». Défi « Le dernier bidon ».

**À lire selon vos besoins** — [Opérateurs](module-1-fondamentaux/1-3-operateurs.md) · [Conditions](module-1-fondamentaux/1-5-conditions.md) · [Boucles](module-1-fondamentaux/1-6-boucles.md) · [Bonnes pratiques de lisibilité](module-1-fondamentaux/1-7-bonnes-pratiques-lisibilite.md) · [Méthodes](module-2-tableaux-chaines-methodes/2-4-methodes.md) · [Pourquoi tester](module-6-tests-git/6-1-pourquoi-tester.md)

> Je peux prévoir ce qui se passe pour 0, 15 et 16, puis expliquer pourquoi la boucle se termine.

**Pour aller plus loin** — Changez le seuil à 20 et proposez deux exemples qui encadrent la limite.

## 3. Méthodes et premier test

Séparer le calcul, la saisie et l’affichage. Vérifier une règle sans retaper toutes les données.

**Dans `Titres.java`** — Prévoyez le résultat de titreValide pour trois chaînes. Expliquez le premier test en échec et corrigez la méthode. Ajoutez ensuite votre propre test dans TitresTest.java, pour un titre entouré d’espaces.

Commencez avec des titres non nuls. Comparez une chaîne vide à trois espaces. Repérez le compteur de tests avant de modifier le code.

**Entraînement** — `2.1.1` · `2.1.2` · `2.1.3` · `2.2.1` · `2.3.1` · `2.3.2` · `2.3.3`

**Cap Luciole · escale 3** · Trois phares dans la brume. Enquête « La dernière lampe ». Défi « Le premier passage ».

**À lire selon vos besoins** — [Tableaux 1D](module-2-tableaux-chaines-methodes/2-1-tableaux-1d.md) · [Chaînes de caractères](module-2-tableaux-chaines-methodes/2-3-chaines-de-caracteres.md) · [Méthodes](module-2-tableaux-chaines-methodes/2-4-methodes.md) · [Comprendre le pom.xml (Maven)](module-1-fondamentaux/1-9-comprendre-le-pom-maven.md) · [Pourquoi tester](module-6-tests-git/6-1-pourquoi-tester.md) · [JUnit 5 — les bases](module-6-tests-git/6-2-junit5-bases.md) · [Git — les fondamentaux](module-6-tests-git/6-6-git-fondamentaux.md)

> Un test échoue si j’accepte un titre uniquement composé d’espaces. Après correction, ce test et le cas normal passent.

**Pour aller plus loin** — Retrouvez avec une boucle le premier titre lisible dans un tableau de trois titres. Décidez du résultat si aucun titre n’est lisible.

## 4. Une tâche avec un état

Distinguer ce que représente une tâche des actions que l’on peut effectuer dessus.

**Dans `Tache.java`** — Construisez deux tâches de même titre avec des numéros différents. Terminez une tâche et vérifiez que l’autre est intacte.

Étudiez une classe ordinaire puis la partie sur les records du chapitre 3-10. Dans 6.1.1, vous écrivez les tests. Gardez 3.1.4 pour l’étape suivante.

**Entraînement** — `3.1.1` · `3.1.2` · `3.1.3` · `3.2.1` · `3.2.2` · `3.4.1` · `3.4.2` · `6.1.1`

**Cap Luciole · escale 4** · Le voyage complet. Enquête « Le numéro perdu ». Défi « Le pont à capacité limitée ».

**À lire selon vos besoins** — [Classes et objets](module-3-poo/3-1-classes-et-objets.md) · [Encapsulation](module-3-poo/3-2-encapsulation.md) · [Constructeurs](module-3-poo/3-3-constructeurs.md) · [this et static](module-3-poo/3-4-this-et-static.md) · [Héritage](module-3-poo/3-5-heritage.md) · [Enums](module-3-poo/3-9-enums.md) · [Records et sealed](module-3-poo/3-10-records-et-sealed.md) · [AssertJ](module-6-tests-git/6-4-assertj.md)

> Je montre que terminer deux fois la même tâche donne une valeur égale. Je peux tester cette règle sans saisir de texte au clavier.

**Pour aller plus loin** — Ajoutez temporairement un état EN_COURS. Repérez les règles et les tests à reprendre.

## 5. Un gestionnaire en mémoire

Organiser une liste de tâches et retrouver la bonne tâche à partir de son identifiant.

**Dans `ServiceTaches.java`** — Ajoutez, listez et terminez des tâches par numéro. Séparez les décisions du service des opérations de stockage et du menu.

Lisez 4-2 avant 3.1.4. Un dépôt est ici un objet chargé de ranger les tâches. L’interface décrit ce que le service peut lui demander.

**Entraînement** — `3.1.4` · `4.1.1` · `4.1.2` · `4.1.3` · `4.3.1`

**Cap Luciole · escale 5** · Un record par pilote. Enquête « Le passager introuvable ». Défi « La cale des doublons ».

**À lire selon vos besoins** — [Polymorphisme](module-3-poo/3-6-polymorphisme.md) · [Interfaces](module-3-poo/3-8-interfaces.md) · [List et ArrayList](module-4-collections-generiques-lambdas/4-1-list-arraylist.md) · [Set, HashSet, equals et hashCode](module-4-collections-generiques-lambdas/4-2-set-hashset-equals-hashcode.md) · [Map et HashMap](module-4-collections-generiques-lambdas/4-3-map-hashmap.md) · [Itération moderne](module-4-collections-generiques-lambdas/4-4-iteration-moderne.md) · [Génériques](module-4-collections-generiques-lambdas/4-5-generiques.md) · [Lambdas et interfaces fonctionnelles](module-4-collections-generiques-lambdas/4-7-lambdas-interfaces-fonctionnelles.md) · [Streams et Optional](module-4-collections-generiques-lambdas/4-8-streams-optional.md)

> Je peux terminer la deuxième tâche sans modifier la première. Je sais expliquer ce qui se passe si l’identifiant est inconnu.

**Pour aller plus loin** — Ajoutez une liste des tâches à faire, d’abord avec une boucle puis avec un stream.

## 6. Des tâches enregistrées

Conserver les tâches dans un fichier et aider l’utilisateur lorsqu’une donnée est incorrecte.

**Dans `FichierTaches.java`** — Lisez un fichier de tâches. Repérez les lignes incorrectes et gardez les autres. Réunissez ensuite les éléments dans le projet 2 individuel.

Le projet 2 continue après une ligne incorrecte. L’exercice 5.3.1 demande au contraire d’arrêter l’import. Relisez les deux contrats.

**Entraînement** — `5.1.1` · `5.1.2` · `5.1.3` · `5.2.1` · `5.2.2` · `5.3.1` · `5.3.2` · `6.1.2` · `6.1.3` · `6.1.4`

**Cap Luciole · escale 6** · Le journal de bord. Enquête « La colonne invisible ». Défi « La station après l’averse ».

**À lire selon vos besoins** — [Hiérarchie des exceptions](module-5-exceptions-io/5-1-hierarchie-exceptions.md) · [try, catch, finally](module-5-exceptions-io/5-2-try-catch-finally.md) · [try-with-resources](module-5-exceptions-io/5-3-try-with-resources.md) · [Exceptions personnalisées](module-5-exceptions-io/5-4-exceptions-personnalisees.md) · [NIO.2 : Path et Files](module-5-exceptions-io/5-6-nio2.md) · [Formats texte : CSV et properties](module-5-exceptions-io/5-7-formats-texte.md) · [Comparable et Comparator](module-4-collections-generiques-lambdas/4-6-comparable-comparator.md) · [JUnit 5 — avancé](module-6-tests-git/6-3-junit5-avance.md) · [TDD en pratique](module-6-tests-git/6-5-tdd-en-pratique.md) · [Git — branches et collaboration](module-6-tests-git/6-7-git-branches-collaboration.md) · [Git — le workflow Pull Request](module-6-tests-git/6-8-git-workflow-pr.md) · [Le projet de tâches en individuel](cap-spring/projet.md)

> Je relance le programme avec les identifiants 2 et 7 et une ligne incorrecte. Les deux tâches sont là. La tâche suivante reçoit un identifiant supérieur à 7.

**Pour aller plus loin** — Reproduisez un défaut de lecture avec un test. Corrigez-le et comparez les sorties avant et après la modification.

## 7. SQL et JDBC

Savoir expliquer comment une tâche devient une ligne de table et comment retrouver cette ligne.

**Dans `DepotJdbc.java`** — Lisez le schéma H2 puis les tâches ajoutées par chaque test. Complétez la requête de lecture et la mise à jour par numéro.

Commencez avec le schéma et deux lignes sur papier. Repérez quelle valeur remplace chaque point d’interrogation.

**Cap Luciole · escale 7** · Les archives du port. Enquête « Tous les quais sont occupés ». Défi « Les départs de la baie ».

**À lire selon vos besoins** — [Découverte : la persistance](module-7-pour-aller-plus-loin/7-2-persistance.md) · [Lire et modifier une table avec SQL](cap-spring/sql.md) · [Utiliser JDBC depuis Java](cap-spring/jdbc.md)

> Je retrouve une tâche par son identifiant et je peux montrer la ligne correspondante avec une requête SQL. Le titre L’équipe d’Ana et un titre avec une apostrophe simple restent lisibles.

**Pour aller plus loin** — Mettez à jour un numéro absent et expliquez le compteur de lignes modifiées.

## 8. Première API Spring Boot

Envoyer une demande à un serveur et expliquer sa réponse.

**Dans `ControleurTaches.java`** — Lancez l’API en mémoire. Reliez la création, la lecture et le changement de statut au service Java. Vérifiez les réponses HTTP.

Prenez une seule requête à la fois. Le contrôleur traduit la demande, le service applique les règles et le dépôt conserve les tâches.

**Cap Luciole · escale 8** · Piloter le bateau avec Spring Boot. Enquête « La station muette ». Défi « Le courrier des îles ».

**À lire selon vos besoins** — [Comprendre HTTP et JSON](cap-spring/http.md) · [Relier Spring Boot au service Java](cap-spring/spring.md) · [Vérifier une API avec MockMvc](cap-spring/mockmvc.md)

> Une création renvoie 201 et un identifiant. Je relis la tâche avec 200. Un titre vide donne 400 et une tâche absente donne 404. Je sais trouver le test de chaque cas.

**Pour aller plus loin** — Envoyez deux fois la même modification. Relisez l’adresse renvoyée lors de la création.

## 9. Persistance et évolution

Remplacer le stockage en mémoire et réaliser une petite évolution de bout en bout.

**Dans `DepotJpa.java`** — Conservez les tâches après redémarrage avec Spring Data JPA. Ajoutez le filtre GET /taches?statut=FAITE et vérifiez les statuts renvoyés.

Testez une règle Java, une réponse HTTP puis une opération sur les données. Terminez par une démonstration reproductible.

**Cap Luciole · escale 9** · Retrouver sa traversée. Enquête « Le bulletin qui s’efface ». Défi « Les nouvelles du quai ».

**À lire selon vos besoins** — [Conserver les tâches avec Spring Data JPA](cap-spring/jpa.md) · [Ajouter un filtre et présenter son travail](cap-spring/livrer.md)

> Une tâche créée avant le redémarrage est encore lisible après. Le filtre renvoie uniquement les tâches demandées. Sans filtre, la liste complète reste disponible. Je peux suivre une demande de l’entrée HTTP à la base.

**Pour aller plus loin** — Ajoutez un second filtre facultatif, par exemple un mot du titre. Décidez de la réponse quand les deux paramètres sont présents.

## Bilan

Le parcours recommande 40 des 66 exercices du catalogue. Montrez une modification que vous avez choisie, expliquez le résultat d’un test puis retrouvez une tâche après redémarrage. Notez un point à retravailler.

Dans **Mon guide**, vérifiez le menu de l’étape 6 et livrez **La relève du port** à l’étape 9. Le contrôle final utilise vos classes Spring Boot et redémarre le serveur sur une base d’essai. Consultez ensuite **Mes compétences** pour reprendre un essai ou imprimer votre bilan.
