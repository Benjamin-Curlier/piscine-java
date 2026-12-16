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
- Relire une modification et contrôler son effet lorsque vous travaillez seul.

## 1. Dessiner le chemin d’une commande

Dessinez trois cases sur papier. Le **menu** lit `fait 7`. Le **service** cherche
le numéro 7 et remplace la tâche par sa version terminée. Le **stockage** écrit
les tâches lorsque l’utilisateur tape `sauver` ou `quitter`.

Le menu doit rester utilisable si le numéro manque. Créez une exception
`TacheIntrouvableException` qui indique le numéro reçu. Le menu intercepte cette
exception et affiche son message. Gardez les `println` dans le menu. Le service
pourra alors être réutilisé depuis un serveur web.

### Exemple

Voici le même principe dans un annuaire de membres. Le service signale l’absence,
le menu choisit le message et continue.

```java
public class MembreIntrouvableException extends RuntimeException {
    public MembreIntrouvableException(long id) {
        super("Membre introuvable pour le numéro " + id + ".");
    }
}
```

```java
// Dans la boucle du menu, pour la commande « desactiver 12 »
try {
    annuaire.desactiver(numero);
    System.out.println("Membre " + numero + " désactivé.");
} catch (MembreIntrouvableException e) {
    System.out.println(e.getMessage());  // le menu passe à la commande suivante
}
```

Le service ne contient aucun `println`. Un serveur web pourrait réutiliser
`desactiver` et transformer la même exception en réponse 404.

## 2. Donner des responsabilités précises aux fichiers

| Élément | Rôle | Exemple de vérification |
|---|---|---|
| `Tache` et `Statut` | Décrire un état | Terminer ne change ni le numéro ni le titre |
| `ServiceTaches` | Ajouter, lister et terminer | Deux titres identiques ont deux numéros |
| `FichierTaches` | Charger et sauvegarder le CSV | Une mauvaise ligne est signalée |
| `Main` | Lire et afficher | Après un numéro absent, le menu reste ouvert |

Dans **Mon parcours**, ouvrez le projet individuel de l’étape 6. Le dossier `projet`
contient le début du menu et un fichier de commandes `scenario.txt`. Le lancement
compile vos classes de l’atelier 6 avec celles du menu. Votre code de lecture CSV
est donc partagé. Si vous reprenez les règles de l’atelier 5, remplacez son compteur
initial fixe par le prochain identifiant issu du chargement.

Dans le sélecteur au-dessus du code, choisissez `scenario.txt`. La commande `ajouter`
prend le titre à la ligne suivante. Le bouton **Exécuter le scénario** rejoue les
lignes comme si vous les aviez saisies. Gardez `quitter` sur la dernière ligne.
Vous pouvez aussi concevoir votre propre projet sur un autre support.

## 3. Protéger les données valides

Dans cet atelier, un titre est obligatoire et tient sur une ligne sans virgule. Nous
utilisons un format réduit pour pouvoir le relire à la main.

### Exemple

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
Après avoir implémenté les commandes, essayez le scénario suivant avec un fichier neuf.

```text
ajouter
Lire
ajouter
Relire
fait 2
lister
sauver
quitter
```

Pour le second lancement, gardez uniquement `lister` et `quitter`. Quelles tâches et quels
statuts attendez-vous ? Comparez l’affichage au contenu de `donnees/taches.csv`.

Pour pratiquer le développement piloté par les tests, choisissez une fonctionnalité
absente. Écrivez un test qui demande la liste des tâches restantes après une validation.
Faites-le échouer pour la raison prévue. Implémentez uniquement le comportement nécessaire.
Simplifiez ensuite le code sans modifier le résultat du test.

## Points de contrôle

- Pouvez-vous retrouver le numéro de la ligne refusée et expliquer le prochain identifiant ?
- Pouvez-vous retrouver la commande de lancement et un exemple à partir de votre README ?
- Quel défaut avez-vous corrigé dans votre dernier commit ? Comment le reproduire ?

Dans **Mon guide → Étape 6**, ouvrez le projet console. **Exécuter le scénario**
rejoue votre exemple. **Vérifier mon projet** teste le menu sur des fichiers séparés.
Si le deuxième contrôle échoue, reprenez le cas de la ligne refusée avant d’écrire
une autre méthode.

## Ressources

Relisez [les exceptions personnalisées](../module-5-exceptions-io/5-4-exceptions-personnalisees.md),
[la lecture de fichiers](../module-5-exceptions-io/5-6-nio2.md)
et [le cycle du TDD](../module-6-tests-git/6-5-tdd-en-pratique.md).

## Étape suivante

[Lire et modifier une table avec SQL](sql.md)
