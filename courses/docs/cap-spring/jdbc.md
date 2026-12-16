---
id: jdbc
sidebar_position: 3
title: "Utiliser JDBC depuis Java"
---

# Utiliser JDBC depuis Java

## Pourquoi ce chapitre

Vous savez décrire une demande en SQL. Pour l’envoyer depuis un programme Java,
vous disposez de **JDBC**, un ensemble d’interfaces Java qui permettent de communiquer
avec une base. Le pilote H2 de l’atelier fournit les implémentations nécessaires.

## Ce que vous saurez faire

- Séparer le texte SQL des valeurs fournies par l’utilisateur.
- Lire les lignes d’un résultat et fermer les ressources.
- Distinguer une liste vide, un compteur nul et une erreur d’accès.

## 1. Préparer une demande

La connexion `Connection` représente la session avec la base.

### Exemple

Le code suivant
demande combien de tâches portent un statut donné. Il se compile avec le JDK.
Pour l’exécuter, vous devez lui fournir une connexion ouverte sur la table de l’atelier.

```java compile
import java.sql.Connection;
import java.sql.SQLException;

public class Compteur {
    public static long compter(Connection connexion, String statut) throws SQLException {
        String sql = "SELECT COUNT(*) FROM tache WHERE statut = ?";
        try (var requete = connexion.prepareStatement(sql)) {
            requete.setString(1, statut);
            try (var resultat = requete.executeQuery()) {
                resultat.next();
                return resultat.getLong(1);
            }
        }
    }
}
```

Le `?` réserve une place. `setString(1, statut)` renseigne le premier paramètre.
Les numéros de paramètres JDBC commencent à 1. Le pilote transmet correctement
le texte, même si le titre contient une apostrophe. Gardez cette séparation entre
les instructions SQL et les valeurs chaque fois que vous utilisez une entrée.

## 2. Parcourir les résultats

Une requête avec `COUNT(*)` sans regroupement fournit une ligne, même si elle
contient le nombre zéro. Une liste ordinaire peut fournir zéro, une ou plusieurs
lignes. À l’ouverture, le curseur du `ResultSet` est placé avant la première.
À chaque appel, `next()` avance et indique si une ligne est disponible.

### Exemple

L’extrait suivant affiche chaque ligne d’un résultat déjà obtenu avec `executeQuery()`.

```java
while (resultat.next()) {
    long id = resultat.getLong("id");
    String titre = resultat.getString("titre");
    System.out.println(id + " " + titre);
}
```

Le `try` avec ressources ferme d’abord le résultat, puis la requête.
Dans l’atelier, le test ouvre et ferme la connexion. Le dépôt l’utilise pendant
les opérations et laisse le test la fermer.

## 3. Vérifier une modification

`executeQuery()` renvoie les résultats de la lecture. `executeUpdate()` fournit
un compteur pour une mise à jour. Pour terminer une tâche, donnez le nouveau
statut avec `setString` et le numéro avec `setLong`. Un zéro signale ici
l’absence du numéro. Une `SQLException` indique un problème d’exécution.

### Exemple

Cette méthode renomme une tâche. Elle suit le même schéma que la modification du
statut demandée par l’atelier, avec une autre colonne.

```java compile
import java.sql.Connection;
import java.sql.SQLException;

public class Renommage {
    public static int renommer(Connection connexion, long id, String titre) throws SQLException {
        String sql = "UPDATE tache SET titre = ? WHERE id = ?";
        try (var requete = connexion.prepareStatement(sql)) {
            requete.setString(1, titre);  // premier ? : la nouvelle valeur
            requete.setLong(2, id);       // second ? : la ligne visée
            return requete.executeUpdate();
        }
    }
}
```

Sur la table du chapitre précédent, `renommer(connexion, 7, "Écrire le bilan")`
renvoie 1. `renommer(connexion, 99, "Test")` renvoie 0 et ne modifie aucune ligne.

### À retenir

> - `executeQuery()` lit des lignes, `executeUpdate()` renvoie le nombre de lignes modifiées.
> - Chaque valeur passe par un `?` et un `setXxx`, numéroté à partir de 1.

## Erreurs fréquentes

- `setString(0, ...)` vise un paramètre inexistant.
- Lire une colonne avant le premier `next()` donne une erreur de position du curseur.
- Entourer le `?` de guillemets SQL transforme le paramètre en texte littéral.

## Exercice guidé

Ouvrez l’atelier 7 et commencez par `DepotJdbc.ajouter`, déjà écrit. Suivez la
récupération du numéro généré. Complétez la lecture des tâches, puis la modification.
Le test sur `Lire l'article` doit restituer l’apostrophe sans changement. Terminez par
le cas d’un numéro absent. Les cinq tests doivent réussir.

## Points de contrôle

- Quel objet a la responsabilité de fermer la connexion de cet atelier ?
- Que fait le programme s’il n’y a aucun résultat ?
- À quelle méthode Java confierez-vous le compteur de lignes modifiées ?

## Ressources

Consultez les interfaces Java 25 [PreparedStatement](https://docs.oracle.com/en/java/javase/25/docs/api/java.sql/java/sql/PreparedStatement.html)
et [ResultSet](https://docs.oracle.com/en/java/javase/25/docs/api/java.sql/java/sql/ResultSet.html).
Reprenez [la fermeture automatique des ressources](../module-5-exceptions-io/5-3-try-with-resources.md) si nécessaire.

## Étape suivante

[Comprendre HTTP et JSON](http.md)
