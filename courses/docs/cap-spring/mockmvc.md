---
id: mockmvc
sidebar_position: 6
title: "Vérifier une API avec MockMvc"
---

# Vérifier une API avec MockMvc

## Pourquoi ce chapitre

Vous avez vérifié une création dans le navigateur. Après chaque modification, vous
voudrez vérifier aussi le titre vide, le numéro absent et le changement de statut.
Un test automatisé peut répéter ces demandes avec les mêmes attentes.

## Ce que vous saurez faire

- Choisir entre un test de règle Java et un test du comportement HTTP.
- Lire une assertion sur le code HTTP, un en-tête ou une propriété JSON.
- Transformer un défaut observé dans le navigateur en test reproductible.

## 1. Isoler la règle puis vérifier le trajet HTTP

Dans `ServiceTachesTest`, le test crée directement un service et utilise un objet
qui remplace le dépôt. Il vérifie qu’un titre blanc provoque une exception avant
tout accès au stockage.

### Exemple

```java
@Test
void refuseUnTitreBlancAvantToutAccesAuDepot() {
    DepotTaches depot = mock(DepotTaches.class);  // faux dépôt fourni par Mockito
    ServiceTaches service = new ServiceTaches(depot);
    assertThrows(IllegalArgumentException.class, () -> service.ajouter("   "));
    verifyNoInteractions(depot);                  // le dépôt n’a jamais été appelé
}
```

Ce test ne démarre pas Spring. Il s’exécute en quelques millisecondes et désigne
directement la règle en cause s’il échoue.

Dans `ApiTachesTest`, `@SpringBootTest` charge le contexte Spring et
`@AutoConfigureMockMvc` prépare le client de test. `MockMvc` fait traverser à la
requête le traitement MVC sans ouvrir le port 8080. Ces tests vérifient aussi la
conversion du JSON et l’application des règles de validation.

## 2. Lire le résultat d’un test

### Exemple

Extrait à essayer dans `ApiTachesTest`, avec le champ `api` et les imports fournis.

```java
@Test
void creationAvecDesEspaces() throws Exception {
    api.perform(post("/taches")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"titre\":\"   \"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").exists());
}
```

La première partie prépare et envoie la requête. La première attente exige le code
400. La seconde lit le champ `detail` dans le JSON. Le symbole `$` désigne la racine
de la réponse.

Si une attente dit `Status expected:<400> but was:<405>`, commencez par vérifier
que le contrôleur déclare un `POST` au bon endroit. Quand le statut est correct
mais que le JSON diffère, inspectez la donnée retournée ou l’exception traduite.

## 3. Vérifier ce qui reste après la réponse

Le test de création récupère `Location` au lieu de supposer que le numéro vaut
toujours 1. Après un `PATCH`, il exécute un nouveau `GET`. Cette deuxième requête
a de la valeur. Un programme pourrait répondre avec un objet modifié, tout en
laissant le stockage intact.

### Exemple

Voici la structure de ce test, simplifiée, dans `ApiTachesTest`.

```java
String adresse = api.perform(post("/taches").contentType(MediaType.APPLICATION_JSON)
        .content("{\"titre\":\"Lire\"}"))
    .andExpect(status().isCreated())
    .andReturn().getResponse().getHeader("Location");  // par exemple /taches/3

api.perform(patch(adresse).contentType(MediaType.APPLICATION_JSON)
        .content("{\"statut\":\"FAITE\"}"))
    .andExpect(status().isOk());

// La relecture prouve que la modification a été conservée
api.perform(get(adresse))
    .andExpect(jsonPath("$.statut").value("FAITE"));
```

### À retenir

> - Un test de service vérifie une règle Java sans Spring. MockMvc vérifie le trajet HTTP complet.
> - Relire la ressource après une modification détecte un oubli d’enregistrement.

## Erreurs fréquentes

- Tester seulement `200` sans vérifier le titre et le statut de la tâche.
- Supposer que les méthodes de test s’exécutent dans un ordre particulier.
- Modifier l’attente pour la faire correspondre à un défaut du programme.

## Exercice guidé

Ouvrez le test du titre blanc et désactivez temporairement `@PostMapping` dans
votre contrôleur. Observez le premier échec. Rétablissez l’annotation. Écrivez un
test pour un titre de 120 caractères puis un autre pour 121. L’un doit être accepté
et l’autre refusé. Relancez toute la suite.

## Points de contrôle

1. Pourquoi le test réutilise-t-il l’en-tête `Location` ?
2. Quel test signalerait un oubli de sauvegarde ?
3. Quelle information obtenez-vous en lançant réellement le serveur en plus des tests ?

## Ressources

Le guide [Testing the Web Layer](https://spring.io/guides/gs/testing-web/) montre
plusieurs niveaux de vérification. Pour les règles Java, reprenez
[les bases de JUnit](../module-6-tests-git/6-2-junit5-bases.md).

## Étape suivante

[Conserver les tâches avec Spring Data JPA](jpa.md)
