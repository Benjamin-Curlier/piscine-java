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

## 2. Suivre un ajout

`TableTaches` étend `JpaRepository<EntiteTache, Long>`. Le premier type indique
ce qui est enregistré et le deuxième le type de sa clé. Dans `DepotJpa.ajouter`,
`table.save` renvoie une entité avec son identifiant. Le service peut fournir
ce numéro au contrôleur pour construire `Location`.

Au démarrage, Spring trouve ici une seule implémentation de `DepotTaches`,
`DepotJpa`. Ouvrez le dossier de l’atelier 8 pour comparer les deux versions.
Le service reçoit son dépôt de la même façon.

## 3. Comprendre la transaction

Une transaction regroupe des opérations qui doivent être validées ensemble.
Observez `DepotJpa.enregistrer`. Dans cette méthode annotée `@Transactional`,
retrouvez l’entité par son numéro. Si elle existe, changez son statut puis
construisez la réponse. JPA suit les modifications de l’entité pendant la transaction.
À la validation, la mise à jour est transmise à la base.

Le code initial renvoie la nouvelle tâche reçue du service, sans toucher à la ligne.
Le `PATCH` semble réussir. Le `GET` suivant renvoie encore l’ancienne valeur.
C’est le défaut que vous devez reproduire avant de corriger la méthode.

## 4. Repérer le fichier de travail

L’application utilise H2 dans `donnees/taches.mv.db`, sous le répertoire où vous
la lancez. La configuration pédagogique `ddl-auto=update` permet de créer le schéma
et de le conserver. Dans les tests, un autre réglage ouvre une base en mémoire
et recrée le schéma. Vous pouvez relancer les tests sans effacer votre démonstration.

## Erreurs fréquentes

- Modifier seulement le `record` envoyé au client et laisser la base intacte.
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
