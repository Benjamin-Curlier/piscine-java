---
id: spring
sidebar_position: 5
title: "Relier Spring Boot au service Java"
---

# Relier Spring Boot au service Java

## Pourquoi ce chapitre

La liste répond déjà. Reste à transformer une demande de création en appel Java.
Spring MVC met en relation les routes HTTP et les méthodes d’un contrôleur.
Spring Boot prépare l’application et démarre son serveur avec les bibliothèques
déclarées dans le `pom.xml`.

## Ce que vous saurez faire

- Suivre un appel du contrôleur au dépôt.
- Lire les trois informations d’une requête, le chemin, les paramètres et le corps.
- Annoncer une création avec son adresse et refuser un titre invalide.

## 1. Retrouver des objets connus

Ouvrez `Application.java` dans l’atelier 8. La méthode `main` appelle
`SpringApplication.run`. Les classes de ce projet sont dans le même paquet.
Les annotations suivantes indiquent leur rôle à Spring.

| Classe | Annotation | Responsabilité |
|---|---|---|
| `ControleurTaches` | `@RestController` | Traduire la demande et renvoyer une réponse |
| `ServiceTaches` | `@Service` | Appliquer les règles, par exemple refuser un titre blanc |
| `DepotMemoire` | `@Repository` | Ranger et retrouver les tâches |

### Exemple

Le service de l’atelier 8 déclare son dépôt dans son constructeur. Il ne crée
aucun dépôt lui-même.

```java
@Service
public class ServiceTaches {
    private final DepotTaches depot;

    public ServiceTaches(DepotTaches depot) {  // Spring fournit DepotMemoire
        this.depot = depot;
    }
}
```

Spring crée les objets et fournit les dépendances demandées à chaque constructeur.
On appelle ce mécanisme **injection de dépendances**. Vous l’avez déjà pratiqué
en écrivant `new ServiceTaches(new DepotMemoire())` dans un test. À l’atelier 9,
une autre implémentation du dépôt sera fournie au même service.

## 2. Retrouver une tâche par numéro

La classe du contrôleur porte `@RequestMapping("/taches")`. Le chemin de la
méthode s’ajoute à celui de la classe.

### Exemple

L’extrait suivant se place dans le contrôleur.

```java
@GetMapping("/{id}")
public Tache chercher(@PathVariable long id) {
    return service.chercher(id);
}
```

Pour `GET /taches/7`, Spring convertit la partie `7` en un nombre et appelle
`chercher(7)`. La tâche de retour devient du JSON. Si le service lève
`TacheIntrouvable`, cherchez l’annotation `@ExceptionHandler` dans `ErreursHttp`.
Elle permet de traiter l’erreur et de construire la réponse 404.

```java
@ExceptionHandler(TacheIntrouvable.class)
public ProblemDetail introuvable(TacheIntrouvable e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
}
```

`ProblemDetail` produit le JSON d’erreur standard. Son champ `detail` reprend le
message de l’exception, par exemple `Aucune tâche ne porte le numéro 7`.

## 3. Créer une tâche depuis le corps JSON

`CreationTache` décrit les données que le client peut fournir à la création.
`@RequestBody` lit le JSON pour construire cet objet. `@Valid` déclenche les
contraintes, dont `@NotBlank` et `@Size(max = 120)` sur le titre. Le service vérifie
également la règle lorsqu’il est appelé directement depuis Java.

### Exemple

```java
public record CreationTache(@NotBlank @Size(max = 120) String titre) {
}
```

Le corps `{"titre":"Lire le chapitre"}` devient `new CreationTache("Lire le chapitre")`.
Avec `{"titre":"   "}`, `@NotBlank` échoue avant l’appel de votre méthode. Spring
lève `MethodArgumentNotValidException`, et `ErreursHttp` répond 400 avec une explication.

La méthode demande une tâche au service. Construisez ensuite une adresse avec
`URI.create("/taches/" + tache.id())` et transmettez-la à
`ResponseEntity.created(adresse).body(tache)`. Comparez la réponse au contrat du
chapitre précédent. La modification du statut combine un numéro dans le chemin
et une donnée dans le corps.

## Erreurs fréquentes

- Écrire deux fois `/taches` dans le chemin de la classe puis celui de la méthode.
- Recevoir un code 405 lorsque la route existe mais que la méthode HTTP demandée manque.
- Oublier de relancer le serveur après avoir enregistré une modification. La version
  déjà lancée utilise encore l’ancien code.

## Exercice guidé

Complétez la lecture puis la création dans `ControleurTaches.java`. Lancez les tests.
Démarrez ensuite le serveur. Dans le client HTTP, créez une tâche. Lisez son adresse.
Modifiez le statut avec `PATCH` et relisez la tâche avec `GET`. Arrêtez puis
redémarrez le serveur pour montrer ce que devient la liste en mémoire.

## Points de contrôle

- Quelle classe connaît le protocole HTTP ?
- Comment le service reçoit-il son dépôt ?
- Quel objet contient les données de création ? Qui choisit le numéro ?

## Ressources

Consultez le guide Spring sur [l’injection par constructeur](https://docs.spring.io/spring-boot/reference/using/spring-beans-and-dependency-injection.html)
et la documentation sur [la lecture du corps et sa validation](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/requestbody.html).

## Étape suivante

[Vérifier une API avec MockMvc](mockmvc.md)
