---
id: http
sidebar_position: 4
title: "Comprendre HTTP et JSON"
---

# Comprendre HTTP et JSON

## Pourquoi ce chapitre

Dans le menu Java, vous tapiez `fait 7`. Une autre application voudrait effectuer
la même action depuis son propre écran. Vous allez définir un contrat entre ces deux
programmes. Le **client** envoie une requête HTTP. Le **serveur** la traite et renvoie
une réponse. L’ensemble des opérations proposées forme une API.

## Ce que vous saurez faire

- Lire une méthode HTTP, une adresse et un corps JSON.
- Prédire le code de réponse pour une création, une lecture et une erreur.
- Utiliser l’adresse d’une ressource pour la consulter puis la modifier.

## 1. Lire une requête

Lancez le serveur de l’atelier 8. Son adresse est `http://127.0.0.1:8080/`.
`127.0.0.1` désigne votre propre poste. `8080` est le port sur lequel le programme
écoute. Ouvrez cette adresse dans le navigateur pour accéder au client fourni.

### Exemple

Voici la requête envoyée par le client pour créer une tâche.

```http
POST /taches HTTP/1.1
Host: 127.0.0.1:8080
Content-Type: application/json

{"titre":"Lire le chapitre"}
```

- `POST` est la méthode HTTP choisie ici pour créer une tâche.
- `/taches` désigne la collection de tâches.
- L’en-tête `Content-Type` annonce le format du corps.
- Le corps contient un objet JSON. Les noms des propriétés et les textes utilisent
  des guillemets doubles.

Dans l’atelier, le client envoie le titre. Le serveur choisit l’identifiant et le
statut initial. Vous pourrez donc créer deux tâches de même titre et les retrouver
séparément.

## 2. Interpréter la réponse

Le serveur répond par un code à trois chiffres, des en-têtes et parfois un corps.
Le premier chiffre donne la famille : 2 pour un succès, 4 pour une demande à corriger.

### Exemple

Voici la partie utile de la réponse lorsque le serveur a choisi le numéro 7.

```http
HTTP/1.1 201 Created
Location: /taches/7
Content-Type: application/json

{"id":7,"titre":"Lire le chapitre","statut":"A_FAIRE"}
```

`201` indique la création. `Location` contient l’adresse à réutiliser.
`GET /taches/7` relit la tâche. Pour la terminer, envoyez `PATCH /taches/7` avec
le corps `{"statut":"FAITE"}`. L’application retourne la tâche mise à jour.

| Situation dans notre contrat | Code attendu | Ce qu’il faut regarder |
|---|---|---|
| Liste vide | 200 | Le tableau JSON `[]` |
| Lecture du numéro 7 existant | 200 | La valeur de `id` |
| Création acceptée | 201 | L’en-tête `Location` et le corps |
| Titre blanc ou statut inconnu | 400 | Le champ `detail` |
| Numéro absent | 404 | Le numéro demandé |

Pour terminer la tâche, le client envoie une modification partielle.

```http
PATCH /taches/7 HTTP/1.1
Host: 127.0.0.1:8080
Content-Type: application/json

{"statut":"FAITE"}
```

La réponse porte le code 200 et le corps `{"id":7,"titre":"Lire le chapitre","statut":"FAITE"}`.
Le même `PATCH` sur `/taches/99`, un numéro absent, reçoit le code 404. Son corps
JSON contient un champ `detail` qui explique l’erreur, par exemple
`"Aucune tâche ne porte le numéro 99"`.

### À retenir

> - La méthode (`GET`, `POST`, `PATCH`) dit quoi faire, l’adresse dit sur quelle ressource.
> - `201` et l’en-tête `Location` annoncent une création. `404` signale une ressource absente.

Le contrat de l’atelier distingue une collection vide d’une tâche individuelle absente.
Envoyer deux fois la même modification de statut laisse la tâche dans le même état.
Envoyer deux créations produit deux identifiants.

## Erreurs fréquentes

- Coller l’adresse dans la barre du navigateur effectue une lecture. Utilisez le
  client fourni pour envoyer un `POST`.
- `"7"` est un texte JSON. `7` est un nombre.
- Un serveur arrêté ne peut envoyer aucun code HTTP. Relancez-le avant d’analyser une réponse.

## Exercice guidé

Dans l’atelier 8, ouvrez le client HTTP. Envoyez la liste complète. Vous devez lire
`200` et `[]`. Essayez la création sur le code de départ. Le serveur répond que la
méthode est indisponible sur ce chemin. Notez le code. Au prochain chapitre,
vous déclarerez la méthode qui traitera cette requête.

## Points de contrôle

1. Où lisez-vous le numéro de la tâche créée ?
2. Quelle requête permet de vérifier qu’une mise à jour a bien été conservée ?
3. Qu’attendez-vous d’un titre contenant seulement trois espaces ?

## Ressources

Consultez [l’aperçu HTTP de MDN](https://developer.mozilla.org/fr/docs/Web/HTTP/Guides/Overview)
et le [guide du premier service REST de Spring](https://spring.io/guides/gs/rest-service/).
Le fichier `essai.http` du dossier de travail rassemble les requêtes de l’atelier.

## Étape suivante

[Relier Spring Boot au service Java](spring.md)
