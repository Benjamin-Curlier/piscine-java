---
id: demarrage-rapide
sidebar_position: 1.5
title: Mon premier essai
slug: /demarrage-rapide
---

# Mon premier essai

## 1. Repérez le programme

Dans **Piscine Java**, ouvrez **Mon parcours**, puis **Lire et modifier** et
**Ouvrir l’atelier**. Si vous avez déjà essayé, le bouton peut afficher **Reprendre l’atelier**
ou **Revoir l’atelier**. Vous pouvez aussi utiliser le lien vers l’atelier de cette étape.

Lisez le fichier `MesTaches.java`. Les lignes qui commencent par `System.out.println`
affichent chacune une ligne. Repérez les valeurs affectées à `titre` et `minutes`.

```java compile
public class MesTaches {
    public static void main(String[] args) {
        String titre = "Lire le premier chapitre";
        int minutes = 15;

        System.out.println("Tâche du jour");
        System.out.println(titre);
        System.out.println("Durée prévue en minutes");
        System.out.println(minutes);
    }
}
```

Avant de cliquer sur **Exécuter**, cachez la suite de cette page et notez les quatre lignes
attendues. Cliquez, puis comparez.

<details>
<summary>Vérifier mon premier affichage</summary>

```text
Tâche du jour
Lire le premier chapitre
Durée prévue en minutes
15
```

Le programme retrouve le texte grâce au nom `titre` et le nombre grâce au nom `minutes`.
Une telle boîte nommée est une **variable**. Les guillemets délimitent le texte dans le code.
Ils ne sont pas affichés.

</details>

## 2. Faites votre propre version

Remplacez `Lire le premier chapitre` par `Préparer la réunion`. Gardez les guillemets.
Remplacez `15` par `20`. Cliquez sur **Enregistrer** puis **Exécuter**.
Quelles sont les deux lignes qui ont changé ? Pourquoi les deux autres sont-elles identiques ?

## 3. Provoquez une erreur et réparez-la

Enlevez le point-virgule à la fin de `int minutes = 20;`. Exécutez.
Lisez le premier message qui contient `MesTaches.java`. Le nombre après le nom du fichier
indique la ligne. Le signe `^` pointe vers l’endroit où le compilateur a rencontré le problème.

Rétablissez le point-virgule et exécutez à nouveau. Si vous restez bloqué, consultez
[Lire une erreur et déboguer](module-1-fondamentaux/1-8-lire-une-erreur.md).

## 4. Passez au premier exercice

Ajoutez le nom du responsable sur une cinquième ligne. Prévoyez le résultat, puis vérifiez-le.
Revenez à **Mon parcours** et ouvrez **1.1.1 · Hello World**. Lisez le **Sujet**,
remplacez le commentaire `TODO` par votre instruction, puis cliquez sur
**Vérifier le groupe 1.1**. Le retour porte sur votre fichier. Consultez **Mes résultats**
pour retrouver le détail du groupe. Les exercices encore intacts restent à faire.

**Un doute ?** Ouvrez **Lumi** dans la fiche. Si un message signale un point-virgule
absent, retrouvez la ligne, vérifiez aussi la fin de la ligne précédente et relancez.
Dans **Mon guide**, retrouvez votre prochaine action et l’épreuve de la première étape.
Les questions d’entraînement ne modifient pas votre programme.

## 5. Donnez un nom au bateau

Vous pouvez aussi appliquer la même idée à un jeu. Dans **Cap Luciole**, faites
une traversée en découverte. Essayez le sud au départ. Le bateau reste dans le
port et sa réserve ne change pas. Pourquoi ?

Revenez dans l’application et ouvrez **Baptême du bateau**. Repérez le `"?"` et
le `0` dans `Depart.java`. Donnez un nom au bateau et une réserve de vingt unités.
Lancez les tests puis choisissez **Jouer avec mon Java**. Sur la carte, retrouvez
le nom que vous avez choisi. La suite du [parcours](parcours.md) vous permettra
de programmer les déplacements.
