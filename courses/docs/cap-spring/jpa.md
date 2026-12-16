---
id: jpa
sidebar_position: 7
title: "Conserver les tâches avec Spring Data JPA"
---

# Conserver les tâches avec Spring Data JPA

## Pourquoi ce chapitre

À l’étape 8, quitter l’application effaçait toutes les tâches. Vous allez garder
les adresses et les règles de l’API et changer le dépôt. À la fin de l’atelier 9,
une tâche terminée aujourd’hui doit être encore terminée au prochain démarrage.

## Ce que vous saurez faire

- Relier les champs d’une entité aux colonnes d’une table.
- Retrouver la ligne gérée par le dépôt, la modifier et la relire.
- Vérifier une conservation de données sur deux démarrages successifs.

## 1. Distinguer une entité de la réponse JSON

**JPA**, pour Jakarta Persistence, est un ensemble de règles et d’interfaces pour
faire correspondre des objets Java à des données persistantes. Hibernate est
l’implémentation utilisée dans ce projet. **Spring Data JPA** permet notamment de
déclarer une interface de dépôt avec des opérations de sauvegarde et de recherche.

Ouvrez `EntiteTache`. L’annotation `@Entity` désigne la classe que JPA sait gérer.
`@Table(name = "tache")` indique le nom de la table. Le champ `id` porte `@Id` et
`@GeneratedValue`. Sa valeur est attribuée lors de l’ajout. Le constructeur sans
argument permet à JPA de recréer une instance depuis la base.

Le statut est un `enum`. `@Enumerated(EnumType.STRING)` stocke le nom, par exemple
`FAITE`. La méthode `versTache()` construit le `record` qui sera renvoyé au client.
Vous pouvez donc faire évoluer les détails du stockage sans exposer l’entité dans
le contrat HTTP.

### Exemple

Voici `EntiteTache`, telle que l’atelier 9 la fournit. Les commentaires indiquent
le rôle de chaque annotation.

```java
@Entity                     // JPA gère les objets de cette classe
@Table(name = "tache")      // une instance correspond à une ligne de la table tache
public class EntiteTache {
    @Id                                                  // clé primaire
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // numéro choisi par la base
    private Long id;

    @Column(nullable = false, length = 120)
    private String titre;

    @Enumerated(EnumType.STRING)  // la colonne contient A_FAIRE ou FAITE
    @Column(nullable = false)
    private Statut statut;

    protected EntiteTache() {     // utilisé par JPA pour recréer l’objet depuis une ligne
    }

    public EntiteTache(String titre) {
        this.titre = titre;
        this.statut = Statut.A_FAIRE;
    }

    public void changerStatut(Statut statut) {
        this.statut = statut;
    }

    public Tache versTache() {    // seule forme envoyée au client HTTP
        return new Tache(id, titre, statut);
    }
}
```

Pour une tâche « Lire » terminée, la ligne de la table contient le numéro 1, le titre
`Lire` et le statut `FAITE`. Le client reçoit `{"id":1,"titre":"Lire","statut":"FAITE"}`. Le `id` vaut `null`
tant que l’entité n’a pas été enregistrée. C’est pourquoi son type est `Long`
et non `long`.

### À retenir

> - Une **entité** (`@Entity`) décrit une ligne de table. Le `record Tache` décrit la réponse JSON.
> - `@Id` et `@GeneratedValue` laissent la base choisir le numéro.
> - `versTache()` sépare le stockage du contrat HTTP.

## 2. Suivre un ajout

`TableTaches` étend `JpaRepository<EntiteTache, Long>`. Le premier type indique
ce qui est enregistré et le deuxième le type de sa clé. Dans `DepotJpa.ajouter`,
`table.save` renvoie une entité avec son identifiant. Le service peut fournir
ce numéro au contrôleur pour construire `Location`.

Au démarrage, Spring trouve ici une seule implémentation de `DepotTaches`,
`DepotJpa`. Ouvrez le dossier de l’atelier 8 pour comparer les deux versions.
Le service reçoit son dépôt de la même façon.

### Exemple

Vous n’écrivez aucune classe qui implémente `TableTaches`. Spring Data la crée au
démarrage. `save`, `findById` ou `deleteAll` viennent de `JpaRepository`.
`findAllByOrderByIdAsc` est construite à partir de son nom : lire toutes les lignes,
triées par `id` croissant.

```java
public interface TableTaches extends JpaRepository<EntiteTache, Long> {
    List<EntiteTache> findAllByOrderByIdAsc();
}
```

Dans `DepotJpa`, l’ajout et la lecture utilisent ces opérations, puis convertissent
chaque entité en `Tache`.

```java
@Override
public Tache ajouter(String titre) {
    // save renvoie l’entité enregistrée, avec le numéro choisi par la base
    return table.save(new EntiteTache(titre)).versTache();
}

@Override
public Optional<Tache> chercher(long id) {
    // Optional vide si aucune ligne ne porte ce numéro
    return table.findById(id).map(EntiteTache::versTache);
}
```

Le service transforme ensuite un `Optional` vide en `TacheIntrouvable`, puis
`ErreursHttp` le traduit en réponse 404, comme à l’atelier 8.

## 3. Comprendre la transaction

Une transaction regroupe des opérations qui doivent être validées ensemble.
Observez `DepotJpa.enregistrer`. Dans cette méthode annotée `@Transactional`,
retrouvez l’entité par son numéro. Si elle existe, changez son statut puis
construisez la réponse. JPA suit les modifications de l’entité pendant la transaction.
À la validation, la mise à jour est transmise à la base.

Le code initial renvoie la nouvelle tâche reçue du service, sans toucher à la ligne.
Le `PATCH` semble réussir. Le `GET` suivant renvoie encore l’ancienne valeur.
C’est le défaut que vous devez reproduire avant de corriger la méthode.

### Exemple

Voici le même mécanisme dans un autre projet, qui prête du matériel. Les classes
`EntiteMateriel`, `TableMateriel` et `MaterielIntrouvable` y jouent le rôle de
`EntiteTache`, `TableTaches` et `TacheIntrouvable`.

```java
@Transactional
public Materiel preter(long id) {
    // 1. Retrouver la ligne gérée par JPA, ou signaler un numéro absent
    EntiteMateriel ligne = table.findById(id)
        .orElseThrow(() -> new MaterielIntrouvable(id));
    // 2. Modifier l’entité : aucun appel à save n’est nécessaire
    ligne.changerEtat(Etat.PRETE);
    // 3. Construire la réponse à partir de la ligne modifiée
    return ligne.versMateriel();
}
```

À la sortie de la méthode, la transaction est validée. JPA compare l’entité avec
l’état lu au début et envoie un `UPDATE` pour la colonne modifiée. Ce suivi des
changements s’appelle le *dirty checking*. Comparez avec la version suivante, qui
reproduit le défaut de l’atelier.

```java
@Transactional
public Materiel preter(Materiel demande) {
    // La réponse annonce PRETE, mais aucune entité n’a été lue ni modifiée
    return new Materiel(demande.id(), demande.nom(), Etat.PRETE);
}
```

Le client reçoit bien `PRETE`. Au prochain `GET`, la base renvoie l’ancien état.
Dans l’atelier 9, transposez les trois étapes de la première version à
`DepotJpa.enregistrer`, avec `tache.id()` et `tache.statut()`.

### À retenir

> - Dans une méthode `@Transactional`, une entité lue avec `findById` est suivie par JPA.
> - Modifier cette entité suffit : la mise à jour part à la validation de la transaction.
> - Renvoyer un objet construit à la main ne modifie pas la base.

## 4. Repérer le fichier de travail

L’application utilise H2 dans `donnees/taches.mv.db`, sous le répertoire où vous
la lancez. La configuration pédagogique `ddl-auto=update` permet de créer le schéma
et de le conserver. Dans les tests, un autre réglage ouvre une base en mémoire
et recrée le schéma. Vous pouvez relancer les tests sans effacer votre démonstration.

## Erreurs fréquentes

- Modifier seulement le `record` envoyé au client et laisser la base intacte. Le
  `PATCH` répond `FAITE`, puis le `GET` suivant répond `A_FAIRE`.
- Appeler `table.findById(id).get()` sans traiter l’absence. Le service contrôle
  déjà le numéro, mais un autre appel direct au dépôt recevrait une
  `NoSuchElementException` peu parlante. Utilisez `orElseThrow` avec `TacheIntrouvable`.
- Relancer le serveur depuis un autre dossier et créer une seconde base par inadvertance.
- Confondre une requête qui trouve une liste vide avec une erreur de connexion.

## Exercice guidé

Dans l’atelier 9, lancez d’abord les tests. Corrigez la mise à jour en gardant
les tests de l’atelier 8 inchangés. Démarrez ensuite le serveur. Créez « Lire »
et « Écrire », terminez la seconde puis notez les deux numéros. Arrêtez le
serveur. Redémarrez-le, relisez chaque adresse et vérifiez les deux statuts.

## Points de contrôle

1. Comment le `record` est-il construit à partir d’une entité ?
2. Quelle ligne est modifiée par votre transaction ?
3. Qu’avez-vous contrôlé après l’arrêt complet du serveur ?

## Ressources

Le guide [Accessing Data with JPA](https://spring.io/guides/gs/accessing-data-jpa/)
propose un autre domaine à explorer. La [référence H2](https://h2database.com/html/commands.html#set_write_delay)
décrit le réglage d’écriture immédiate utilisé pour cette démonstration.

## Étape suivante

[Ajouter un filtre et présenter son travail](livrer.md)
