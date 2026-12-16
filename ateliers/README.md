# Un gestionnaire de tâches en neuf étapes

Ouvrez **Mon parcours** dans Piscine Java. Commencez par `MesTaches.java`,
même si vous n’avez encore jamais écrit de programme. La commande `atelier 1`
exécute le fichier tel qu’il est enregistré dans votre espace de travail.

Les ateliers suivants se lancent avec `atelier 2` jusqu’à `atelier 9`. Ils contiennent
du code à compléter et des tests publics. **Les premiers échecs sont prévus.**
Travaillez sur un seul exemple à la fois. Après un premier essai, le bouton de
correction permet de comparer votre démarche. Essayez une autre entrée et décrivez le résultat.

Dans **Mon guide**, prévoyez deux résultats de suite puis lancez `atelier epreuve 1`
en remplaçant le numéro par l’étape voulue. Les neuf épreuves reprennent une notion
dans un contexte nouveau. Les fichiers de départ sont dans `autonomie/epreuve-N`.
Après l’atelier 9, ouvrez [La relève du port](autonomie/final/sujet.md). La commande
`atelier final` teste votre API et le bilan des tâches après un redémarrage sur H2.
Vous pouvez lancer chaque contrôle depuis les boutons de l’éditeur.

Pour mettre ces notions en pratique dans un jeu, ouvrez
[Cap Luciole](luciole/README.md). Les neuf missions s’enchaînent dans le même
dossier. Les [enquêtes et défis](../docs/catalogue.md) ont chacun leur départ.
L’onglet **Indices** donne un conseil à la fois et le menu **Révisions** propose
quatre questions et une démonstration de la semaine.

| Étape | Question à résoudre | Premier fichier |
|---|---|---|
| [1. Affichage](01-demarrage/sujet.md) | Où changer la tâche du jour ? | `MesTaches.java` |
| [2. Conditions et boucles](02-durees/sujet.md) | Quand arrêter de redemander une durée ? | `Durees.java` |
| [3. Premier test](03-titres/sujet.md) | Pourquoi trois espaces passent-ils ? | `Titres.java` |
| [4. Objet](04-tache/sujet.md) | Comment terminer une tâche en gardant son numéro ? | `Tache.java` |
| [5. Service](05-service/sujet.md) | Comment retrouver la bonne tâche parmi deux titres identiques ? | `ServiceTaches.java` |
| [6. Fichier](06-fichier/sujet.md) | Que garder si une ligne est illisible ? | `FichierTaches.java` |
| [7. SQL et JDBC](07-sql/sujet.md) | Quelle ligne la requête va-t-elle changer ? | `DepotJdbc.java` |
| [8. Spring MVC](08-api/sujet.md) | Comment un POST devient-il une tâche Java ? | `ControleurTaches.java` |
| [9. Spring Data JPA](09-jpa/sujet.md) | Quelles tâches retrouver après un redémarrage ? | `DepotJpa.java` |

Les dossiers sont indépendants. Vous pouvez reprendre une étape même si vous avez
essayé une conception différente à la précédente. Le passage entre les étapes
5 et 6 est l’occasion de réunir votre propre code dans le
[projet 2](../exercises/projets-binome/projet-2-persistance/sujet.md).

## Relier le projet individuel à l’atelier 6

**Ouvrir le projet individuel** à l’étape 6 donne accès à `Main.java` et à `scenario.txt`.
La commande `atelier projet` compile les sources de `06-fichier/src/main/java` avec le
menu de `06-fichier/projet/src` puis rejoue ces lignes. Elle ne modifie aucun score.
Les tests de l’atelier 6 restent indépendants du menu en cours de construction.
`atelier projet verifier` effectue les quatre contrôles du [projet individuel](06-fichier/projet/sujet.md)
sur une copie, en conservant votre propre CSV et votre scénario.

Le formateur dispose d’un [exemple de réalisation](06-fichier/exemple-formateur/README.md).
La démonstration porte sur les cinq commandes du [sujet complet](../exercises/projets-binome/projet-2-persistance/sujet.md).

## Essayer l’API sans installation supplémentaire

Dans le terminal de Piscine Java, lancez `atelier 8 demarrer` ou `atelier 9 demarrer`.
Ouvrez [le client local](http://127.0.0.1:8080/) dans le navigateur. Envoyez une
requête, comparez le résultat avec la consigne et arrêtez le serveur avec
`atelier arreter` avant de relancer les tests. Le serveur exécute la version
compilée à son démarrage. Redémarrez-le après une modification.

L’atelier 8 conserve ses données en mémoire. L’atelier 9 utilise le dossier
`donnees/` dans le projet de travail. Utilisez des exemples fictifs. L’API
est réservée à l’apprentissage sur le poste local.

## Depuis les sources avec un JDK 25

Le premier chargement Maven utilise le réseau. À la racine du dépôt, sous PowerShell,
exécutez par exemple les commandes suivantes.

```powershell
java ateliers/01-demarrage/MesTaches.java
.\mvnw.cmd -f ateliers/03-titres test
.\mvnw.cmd -f ateliers/08-api test
.\mvnw.cmd -f ateliers/08-api -DskipTests package
Set-Location ateliers/08-api
java -jar target/08-api-1.0.0.jar
```

Sous Linux, utilisez `./mvnw`. Pour éviter de modifier les sources de référence,
ouvrez un espace stagiaire et ciblez son dossier d’atelier avec `-f`. Conservez
`ateliers/pom.xml` et `ateliers/client/` à côté des dossiers numérotés.
Le démarrage avec `-DskipTests` permet d’observer une API incomplète. Relancez
les tests séparément. Arrêtez le serveur en console avec `Ctrl+C`.

## Pour les contributeurs

- `ateliers/parcours.json` décrit les étapes. Mettez à jour le catalogue avec
  `python scripts/sync-parcours.py` (PyYAML requis) et vérifiez-le avec `--check`.
- `src/main` et `src/test` contiennent le départ et les tests. `solution/` contient uniquement
  les fichiers à remplacer sous `src/main/java` dans une **copie**.
- `python scripts/test-ateliers.py` vérifie les départs et les corrigés, reconstruit les deux
  applications et contrôle les réponses HTTP avant et après redémarrage.
- `python scripts/preparer-ateliers.py` prépare Maven dans un dossier temporaire isolé,
  rejoue les corrigés hors connexion et place `outils.zip` dans `moulinette/gui/build/ateliers/`.
  Exécutez ensuite la tâche `:gui:jpackageApp` sans nettoyer le dossier de construction.
- Le premier lancement d’un atelier Maven depuis le paquet extrait les outils dans
  `.piscine/`. Les résultats d’ateliers restent séparés de la progression des exercices.
  Les programmes s’exécutent avec les droits de votre utilisateur. Utilisez votre
  propre code et les sources de référence connues.
