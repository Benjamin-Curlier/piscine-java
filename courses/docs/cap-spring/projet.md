---
id: projet
sidebar_position: 1
title: "Le projet de tâches en individuel"
---

# Le projet de tâches en individuel

## Pourquoi ce chapitre

Votre programme sait lister des tâches. Une collègue ferme la fenêtre avant sa pause.
À son retour, elle retrouve une liste vide. Vous allez faire évoluer votre programme
pour qu’elle retrouve son travail et qu’une mauvaise ligne du fichier ne lui fasse
pas perdre les autres.

## Ce que vous saurez faire

- Réunir le menu, les règles de gestion et la lecture d’un fichier.
- Décrire un défaut par un exemple reproductible.
- Faire relire une modification lorsque vous travaillez seul.

## 1. Dessiner le chemin d’une commande

Dessinez trois cases sur papier. Le **menu** lit `fait 7`. Le **service** cherche
le numéro 7 et remplace la tâche par sa version terminée. Le **stockage** écrit
les tâches lorsque l’utilisateur tape `sauver` ou `quitter`.

Le menu doit rester utilisable si le numéro manque. Créez une exception
`TacheIntrouvableException` qui indique le numéro reçu. Le menu intercepte cette
exception et affiche son message. Gardez les `println` dans le menu. Le service
pourra alors être réutilisé depuis un serveur web.

## 2. Donner des responsabilités précises aux fichiers

| Élément | Rôle | Exemple de vérification |
|---|---|---|
| `Tache` et `Statut` | Décrire un état | Terminer ne change ni le numéro ni le titre |
| `ServiceTaches` | Ajouter, lister et terminer | Deux titres identiques ont deux numéros |
| `FichierTaches` | Charger et sauvegarder le CSV | Une mauvaise ligne est signalée |
| `Main` | Lire et afficher | Après un numéro absent, le menu reste ouvert |

Les sources des ateliers 4 à 6 sont des points de départ indépendants. Pour assembler
votre projet, créez un dossier à part. Choisissez une seule version de chaque classe.
Conservez les mêmes noms de paquet au sein d’un dossier. Si vous reprenez le service
de l’atelier 5, remplacez son compteur initial fixe par la valeur issue du chargement.

## 3. Protéger les données valides

Dans cet atelier, un titre est obligatoire et tient sur une ligne sans virgule. Nous
utilisons un format réduit pour pouvoir le relire à la main.

```text
7,Écrire,FAITE
8,Relire,
2,Tester,A_FAIRE
```

Le `-1` de `split(",", -1)` conserve le dernier champ vide. La ligne 2 ne contient
aucun statut valable. Signalez-la et gardez les lignes 1 et 3. Le prochain numéro
vaut 8. Si vous avez choisi le nombre de tâches plus un, le résultat aurait été 3.

Travaillez sur une copie de votre fichier. En cas d’échec de lecture du fichier
entier, signalez le problème et évitez d’écraser l’original avec une liste vide.

## Erreurs fréquentes

- Un `catch` autour de toute la boucle arrête le chargement à la première erreur.
- Réutiliser le dernier numéro lu pose problème si les lignes sont dans le désordre.
- Déclarer une nouvelle liste à chaque passage dans le menu efface le travail en cours.

## Exercice guidé

Dans l’atelier 6, terminez la lecture. Puis ouvrez le projet individuel de l’étape 6.
Essayez `ajouter`, `lister`, `fait 2`, `sauver` et `quitter`. Redémarrez sur un autre
fichier que celui des tests. Notez le résultat avant et après le redémarrage.

Pour pratiquer le développement piloté par les tests, choisissez une fonctionnalité
absente. Écrivez un test qui demande la liste des tâches restantes après une validation.
Faites-le échouer pour la raison prévue. Implémentez uniquement le comportement nécessaire.
Simplifiez ensuite le code sans modifier le résultat du test.

## Points de contrôle

- Pouvez-vous retrouver le numéro de la ligne refusée et expliquer le prochain identifiant ?
- Si le formateur clone votre travail, dispose-t-il d’une commande de lancement et d’un exemple ?
- Quelle remarque du formateur avez-vous prise en compte dans votre dernier commit ?

## Ressources

Relisez [les exceptions personnalisées](../module-5-exceptions-io/5-4-exceptions-personnalisees.md),
[la lecture de fichiers](../module-5-exceptions-io/5-6-nio2.md)
et [le cycle du TDD](../module-6-tests-git/6-5-tdd-en-pratique.md).

## Étape suivante

[Lire et modifier une table avec SQL](sql.md)
