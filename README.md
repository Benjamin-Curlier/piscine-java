# Piscine Java

Du premier affichage en Java à une API Spring Boot, un débutant construit un
gestionnaire de tâches et programme un jeu de navigation. Il prédit le résultat,
modifie le code, lit les retours des tests et essaie une variante en autonomie ou avec un formateur.

**[Commencer comme stagiaire](docs/piscine-stagiaire.md)** · **[Préparer la première séance](docs/guide-formateur.md)** · **[Construire le paquet portable](docs/deploiement-instructeur.md)**

> La progression jusqu’à Spring Boot appartient à cette version de travail.
> Le paquet publié sous le tag `v1.0.0-rc.1` précède ces changements.

## Quel fichier choisir ?

| Votre objectif | Support | Premier geste |
| --- | --- | --- |
| Apprendre à programmer sous Windows | ZIP portable du stagiaire et fichier `.sha256` | Extraire le ZIP puis lancer `Piscine Java/Piscine Java.exe`. |
| Préparer et animer une séance | [Kit formateur](docs/deploiement-instructeur.md#assembler-le-kit-formateur) | Extraire le kit et ouvrir `Accueil.html`. Le ZIP du stagiaire est déjà inclus. |
| Modifier les cours, les tests ou le jeu | [Dépôt Git](docs/setup-dev.md) | Cloner le projet. Le bouton **Code → Download ZIP** fournit les sources. |

Le kit ajoute une visite en 22 vues, une fiche A4, une démo et le tableau de
bord. Chaque archive correspond à une version précise. Une mise à jour du dépôt
laisse les fichiers téléchargés et le travail du stagiaire intacts.

## Un parcours en neuf étapes

| Étapes | Travail réalisé | Preuve à montrer |
| --- | --- | --- |
| [1 et 2](ateliers/01-demarrage/sujet.md) | Affichage, variables, conditions et boucles | Modifier une durée et prévoir le résultat à la limite du seuil. |
| [3 et 4](ateliers/03-titres/sujet.md) | Méthodes, premier test JUnit, objets et états | Faire échouer un cas puis le corriger. Terminer une tâche sans perdre son numéro. |
| [5 et 6](ateliers/05-service/sujet.md) | Collections, service, fichiers et [projet individuel](ateliers/06-fichier/projet/sujet.md) | Retrouver les bonnes tâches après redémarrage malgré une ligne CSV invalide. |
| [7](ateliers/07-sql/sujet.md) | SQL et JDBC avec H2 | Expliquer la ligne modifiée et le résultat d’une recherche sans correspondance. |
| [8](ateliers/08-api/sujet.md) | Spring Boot, requêtes HTTP, validation et tests MockMvc | Créer et relire une tâche. Distinguer une saisie invalide d’un numéro absent. |
| [9](ateliers/09-jpa/sujet.md) | Spring Data JPA, transactions et évolution d’API | Ajouter un filtre testé et prouver que les données persistent après redémarrage. |

Le [parcours accompagné](courses/docs/parcours.md) recommande **40 exercices** parmi
les **66 du catalogue**. Le [référentiel](docs/referentiel.md) décrit les critères de
passage et le [catalogue](docs/catalogue.md) recense les 58 chapitres et les sujets.
Les trois projets en binôme et les deux projets ludiques restent disponibles.
Le projet 2 propose aussi une variante individuelle à l’étape 6.

## Apprendre seul avec Lumi

Le ZIP du stagiaire suffit. Ouvrez **Mon guide** dans l’application. Le parcours
**En autonomie** est actif par défaut. Lumi utilise des règles locales et des
conseils rédigés à l’avance. Les cours, les tests et la progression fonctionnent
sans compte ni service distant.

- Après un échec, ouvrez **Lumi** dans la fiche. Le guide peut retrouver la ligne,
  expliquer l’erreur et proposer un exemple court sans modifier votre brouillon.
  Le **Lexique** permet de consulter 43 notions illustrées, de la variable à la transaction.
- Chaque étape associe un atelier, les exercices guidés éventuels, deux prévisions
  justes de suite et une [épreuve Java](ateliers/autonomie/epreuve-1/sujet.md).
  Vous pouvez vous entraîner et recommencer autant de fois que nécessaire.
- À l’étape 6, [le menu](ateliers/06-fichier/projet/sujet.md) passe quatre contrôles.
  À l’étape 9, [La relève du port](ateliers/autonomie/final/sujet.md) réutilise
  votre API et vérifie par HTTP les réponses et la persistance après redémarrage.
  Démarrez aussi votre serveur depuis le projet pour essayer le bilan dans le client HTTP.
- **Mes compétences** indique les prochaines actions. Vous pouvez imprimer ce
  bilan ou l’enregistrer en texte. Le [guide du stagiaire](docs/piscine-stagiaire.md#avancer-sans-formateur)
  explique le passage d’une étape à la suivante.

Le mode **Avec formateur** conserve l’avancement par atelier et exercice. Vous
pouvez changer de mode sans perdre vos travaux. Les activités du jeu restent facultatives.

## Cap Luciole

![Un voilier arrive près du phare de Cap Luciole](moulinette/gui/src/main/resources/web/archipel.svg)

**Trois phares à rallumer, vingt unités d’énergie et un retour au port.**
Faites une partie avant la première ligne de code. Dès la première mission,
votre Java donne son nom au bateau. À la quatrième, vos règles pilotent la
traversée. À la neuvième, votre serveur conserve la partie après redémarrage.

- Les [neuf missions](ateliers/luciole/README.md) partagent un même projet.
  Chaque escale propose aussi [une enquête et un défi](docs/catalogue.md#cap-luciole-et-activités-de-fin-détape).
  Les trois réussites rapportent un fanion.
- Quatre mini-jeux font travailler l’affichage Java, la navigation, les files et piles
  puis les échanges HTTP. Les parties ont quatre manches et aucun chronomètre.
- Trois indices successifs sont disponibles sur chacune des 103 fiches.
  Les 36 cartes de révision reviennent selon les réponses. Le défi de la semaine
  se termine par une démonstration au clavier.

Pour essayer le jeu seul, exécutez `node scripts/demo-luciole.cjs Cap-Luciole.html`,
puis ouvrez le fichier obtenu dans un navigateur. Le paquet complet permet de
modifier le code et de lancer le serveur local.

## Démarrer

### Avec le paquet Windows complet

Extrayez le ZIP et lancez `Piscine Java/Piscine Java.exe`. **Mon parcours → Lire et
modifier → Ouvrir l’atelier** ouvre `MesTaches.java`. L’application fournit un éditeur,
des tests publics, les cours, un terminal pédagogique et un client HTTP. Le travail
est conservé dans `%USERPROFILE%\PiscineJava\workspace` par défaut.

Les rendus passent par un dépôt Git local. L’éditeur utilise les mêmes fichiers qu’un
IDE externe. Les outils Java, Git Windows et Maven ainsi que les dépendances des
ateliers sont embarqués dans le paquet complet.

### Depuis les sources

Prévoyez un JDK 25, Git et une connexion lors du premier chargement. À la racine
du dépôt, initialisez un espace distinct des fichiers de référence.

```powershell
.\scripts\piscine-bootstrap.ps1 -Nom formation
```

Sous Linux, utilisez `bash scripts/piscine-bootstrap.sh --nom formation`.
Reprenez la dernière commande imprimée par le script et essayez `atelier 1`.
Pour l’éditeur web et le site de cours, suivez le [guide de développement](docs/setup-dev.md).
La [description des ateliers](ateliers/README.md) détaille les commandes Maven et le lancement de l’API.

## Suivre la progression

Le formateur dispose d’un [déroulé de première séance](docs/guide-formateur.md),
d’un tableau de bord et d’une grille interactive hors connexion. Pour produire le guide autonome avec
Node.js, exécutez `node scripts/guide-formateur.cjs Guide-formateur.html`. Ouvrez
le fichier dans un navigateur. Dans **Tableau de bord**, essayez l’exemple fictif
ou ouvrez un fichier remis par l’apprenant depuis **Mes résultats → Exporter le bilan**.
Deux bilans du même apprenant permettent une comparaison. **Suivi individuel**
exporte séparément les notes du formateur.

## Contenu et vérifications

| Emplacement | Rôle |
| --- | --- |
| [ateliers](ateliers/) | Neuf ateliers, neuf épreuves, deux projets individuels, Cap Luciole, enquêtes, défis, cartes et indices. Java 25, Spring Boot 4.2.0 et H2. |
| [courses](courses/) | Site Docusaurus des cours en français, exemples Java compilables et lectures ciblées. |
| [exercises](exercises/) | Exercices Maven, sujets, tests, solutions et grilles. |
| [moulinette](moulinette/) | Projet Gradle. Éditeur, console, rendu Git local, compilation, JUnit, conseils Checkstyle et rapports. |
| [scripts](scripts/) | Contrôle du catalogue, des exemples, des solutions, des ateliers et du produit livré. |

Le [guide de déploiement](docs/deploiement-instructeur.md) fournit la recette de
vérification. La moulinette garde les exercices intacts à faire et distingue les
échecs d’assertion des erreurs d’outillage. Un conseil de style ne bloque pas la
progression. Les contrôles automatiques portent sur des cas précis. En séance accompagnée, le formateur peut aussi observer le raisonnement sur un exemple inédit.

Les programmes sont exécutés avec les droits du compte local. Utilisez les sources
connues et des données fictives. Les corrigés et les tests de référence sont présents
dans la distribution à des fins d’apprentissage. Les notes sur 20 restent des grilles
de relecture humaines.

## Contribuer

Consultez le [guide de contribution](CONTRIBUTING.md), la [charte pédagogique](docs/charte-redaction.md),
le [format des exercices](docs/format-exercice.md) et l’[architecture](docs/architecture-moulinette.md).
Après un changement du parcours ou du catalogue, exécutez `python scripts/sync-parcours.py`
avec PyYAML installé et relisez les index modifiés.

[Historique](CHANGELOG.md) · [Travaux à venir](docs/backlog.md) · [Licence MIT](LICENSE)
