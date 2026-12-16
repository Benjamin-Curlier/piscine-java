# Référentiel pédagogique · Piscine Java

## 1. Objectif

Amener une personne qui débute en programmation à effectuer une petite modification
encadrée dans une API Java. Le parcours de référence utilise Java 25 et aboutit à un
service Spring Boot testé. Le stagiaire doit pouvoir expliquer une règle, reproduire
une anomalie et montrer une solution sur un autre exemple.

## 2. Principe de progression

- L’apprenant commence par lire, prévoir et modifier un programme exécutable.
- La première erreur de compilation est provoquée puis réparée à l’aide du numéro de ligne.
- Le premier test JUnit arrive au moment où une règle devient vérifiable. Les tests
  avancés et Git sont répartis selon les besoins du projet.
- Les ateliers utilisent un même domaine, avec un dossier indépendant à chaque étape.
  Le [projet individuel](../ateliers/06-fichier/projet/sujet.md) réutilise le lecteur CSV de l’atelier 6.
- Le jeu [Cap Luciole](../ateliers/luciole/README.md) se construit dans un seul dossier.
  Chaque mission vérifie les acquis des précédentes. L’enquête oblige à reproduire une panne.
  Le défi de fin d’étape propose un changement à réaliser en autonomie.
- Les trois indices de chaque fiche et les cartes de révision aident à choisir le
  prochain essai. Les quatre mini-jeux et les fanions n’interviennent pas dans la note.
- En autonomie, une étape validée associe l’atelier, les exercices guidés éventuels,
  deux prévisions justes consécutives et une épreuve de transfert en Java. L’étape 6
  exige aussi les quatre contrôles du menu. Le parcours se termine avec les neuf
  étapes et le [projet Spring Boot](../ateliers/autonomie/final/sujet.md).
- En mode accompagné, l’avancement des étapes repose sur les ateliers et les exercices.
  Le formateur peut demander une démonstration sur une nouvelle entrée. Les épreuves
  restent disponibles. Les tests ne mesurent ni l’aisance orale ni le recours à une aide.

## 3. Deux modes de lecture

Le [parcours accompagné](../courses/docs/parcours.md) rapproche les tâches,
les chapitres, les exercices recommandés et une variante à chaque étape.
Les [consignes des ateliers](../ateliers/README.md) donnent les actions à réaliser.

Le [catalogue détaillé](catalogue.md) regroupe les six modules Java,
les découvertes sur la concurrence et la persistance, puis les huit chapitres
sur le projet, SQL et Spring Boot. Chaque exercice est relié à son sujet et à
l’étape à laquelle il est conseillé. Le catalogue complet sert à approfondir
une difficulté ou à travailler un objectif spécifique.

## 4. Prérequis à observer

| Avant de poursuivre vers… | Ce que le stagiaire sait déjà faire |
| --- | --- |
| Les boucles | Lire une instruction dans l’ordre et changer une variable. |
| Les tests et les objets | Suivre une boucle, passer un paramètre et expliquer une valeur de retour. |
| Les collections | Distinguer l’identité d’une tâche de son titre et de son statut. |
| La persistance | Isoler une règle du clavier et la vérifier en mémoire. |
| SQL puis JDBC | Charger et sauvegarder le CSV, traiter une ligne incorrecte et préserver les autres. |
| Spring Boot | Expliquer le trajet d’une commande du menu au service et au stockage. Lire une requête HTTP avec le chapitre dédié. |
| JPA | Distinguer une règle métier d’une réponse HTTP et tester un contrôleur. |
| Une première contribution encadrée | Décrire la modification, faire échouer un test, corriger, vérifier les cas existants et démontrer la persistance. |

L’application laisse les étapes ouvertes. Dans chaque sous-groupe d’exercices,
les validations suivent l’ordre des positions depuis le premier exercice. Le travail
sur 3.1.4 attend la lecture de 4-2 sur `equals` et `hashCode`. Les chapitres
de tests et de Git peuvent être consultés avant la fin des modules Java.

## 5. Projets et coopération

| Projet | Moment possible | Livrable |
| --- | --- | --- |
| [1 · Mini-domaine](../exercises/projets-binome/projet-1-mini-domaine/) | Après les objets | Domaine modélisé et opérations sur ses membres. |
| [2 · Gestionnaire de tâches](../exercises/projets-binome/projet-2-persistance/) | Étape 6 | Menu, service, CSV et reprise après erreur. La variante individuelle comporte quatre contrôles automatiques. Une relecture peut les compléter. |
| [3 · Mini-moulinette](../exercises/projets-binome/projet-3-mini-moulinette/) | Après les tests et Git | Application complète avec tests, couverture et revue de code. |
| [Projets ludiques](../exercises/projets-jeux/) | En complément | Mise en pratique suivant le sujet choisi. |

Pour un seul apprenant, privilégiez le projet 2 et la réalisation d’une évolution
à l’étape 9. Lors d’une formation collective, le formateur peut faire tourner les
binômes. Les grilles de chaque sujet précisent les attentes.

## 6. Évaluation et maintenance

Le [guide du formateur](guide-formateur.md) propose une première séance, des
démonstrations par étape et un entretien final. La [grille de relecture](grille-evaluation.md)
précise comment justifier une appréciation sur les critères humains.
Le nombre d’exercices résolus peut être confronté à une nouvelle variante faite seul.

La [charte de rédaction](charte-redaction.md) et le [format d’exercice](format-exercice.md)
fixent les conventions. Les données de parcours sont dans
[ateliers/parcours.json](../ateliers/parcours.json). Relancez
`python scripts/sync-parcours.py` après toute modification structurelle. Une revue
par un autre formateur est prévue avant intégration.
