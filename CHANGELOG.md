# Changelog — Piscine Java

Format inspiré de [Keep a Changelog](https://keepachangelog.com/fr/). Versions en [SemVer](https://semver.org/lang/fr/).

## [Unreleased]

Corrections issues de la revue de la 1.0.0.

### Reprendre un espace créé avec la 1.0.0

- Au démarrage, les fichiers d’origine des ateliers restés intacts (départs, tests, POM, sujets)
  passent à leur version corrigée. Un fichier modifié n’est jamais remplacé ; un original réécrit en
  CRLF par Git reste reconnu. La console et le terminal web annoncent le nombre de fichiers mis à jour.
- Au premier lancement après une mise à jour, un bandeau s’affiche en haut des pages, dès
  **Mon parcours**, jusqu’au clic sur **Compris** : nombre de fichiers fournis remplacés,
  modifications du stagiaire intactes, conduite à tenir si une activité réussie échoue. L’avis
  d’espace incomplet apparaît aussi dans ce bandeau ; il demande de vérifier l’ancien dossier avant
  de le supprimer.
- Les fichiers remplacés sont enregistrés dans un commit séparé « piscine: mise à jour des fichiers
  fournis », signé « Piscine Java », sur la branche courante : ils n’apparaissent plus dans
  `git status` ni dans le rendu suivant. Si Git ne peut pas créer ce commit (HEAD détachée,
  opération en cours), ils restent remplacés sans commit, et le commit est retenté au lancement
  suivant avec ceux que le stagiaire n’a pas modifiés entre-temps.
- À l’enquête 1, au défi 1 et à l’épreuve 1, un départ 1.0.0 déjà modifié qui ne suit pas le test
  mis à jour affiche « Compilation interrompue. », puis une note : le fichier, les variables et les
  déclarations exactes à écrire au-dessus de `main` (par exemple `static String bateau = "Lune";`,
  sans `final` ni `private`), avec la déclaration restée dans `main` à supprimer. Viennent ensuite
  « Détail du compilateur : », la sortie de javac et une ligne qui renvoie à la note. Lumi donne le
  même conseil au lieu de commenter la première erreur, qui vise le test fourni.
- Quelques activités réussies avec la 1.0.0 peuvent échouer de nouveau, car leur test vérifie un cas
  oublié : atelier 6, ateliers 7 et 9, enquête 1, défi 1, épreuve 1, missions 6 et 7 de Cap Luciole
  (et les missions suivantes, qui rejouent leurs tests). Aux escales 8 et 9 et aux missions 7 à 9,
  un test personnel écrit avec Mockito ne compile plus. Le guide de déploiement donne la liste et une
  phrase à dire au stagiaire.
- Mockito reste disponible aux ateliers 8 et 9 pour les tests écrits avec la 1.0.0.
- Un espace à l’initialisation interrompue est mis de côté puis recréé. Un espace placé derrière un
  lien, ou dont la branche est abîmée mais qui a déjà servi, reste tel quel. Un dossier `src` vidé
  retrouve son départ au lancement suivant.

### Vérification

- Les tests fournis des ateliers, de Cap Luciole et des escales s’exécutent toujours à côté de
  ceux du stagiaire : retirer ou affaiblir un test ne suffit plus pour réussir.
- Un arrêt de Java (`System.exit`, mémoire épuisée) ou un délai dépassé reçoit un message clair
  au lieu d’un faux verdict. Le message des assertions JUnit est affiché, et un test désactivé ne
  compte plus comme manquant.
- Sur les activités vérifiées avec Maven (ateliers, missions et escales 7 à 9, épreuves 7 à 9 et
  projet final), un arrêt de Java donne le même message qu’aux escales 1 à 6, avec le fichier de
  test concerné ou sa version fournie quand Surefire l’indique, au lieu de la sortie de Maven. Une
  JVM de test qui ne démarre pas n’est pas présentée comme un arrêt de votre code.
- Sur ces mêmes activités, un échec d’`assertEquals`, d’`assertTrue`, d’`assertAll` ou d’AssertJ
  affiche le message du test, « attendu : », « obtenu  : » et la première différence entre deux
  textes, comme aux escales 1 à 6. Un `assertAll` détaille chaque vérification avec ses valeurs ;
  les écarts de tableaux et de collections sont expliqués. Les échecs de MockMvc et d’`assertThrows`
  gardent le texte de Spring ou de JUnit. Une erreur de compilation garde les lignes de javac, sans
  l’aide générale de Maven. Quand Spring ne peut pas démarrer, sa cause (par exemple « No property
  'status' found for type 'EntiteTache'; Did you mean 'statut' ») est affichée une seule fois, au
  lieu de « Failed to load ApplicationContext » coupé sous chaque test.
- Aux escales et missions 1 à 6, deux records comparés affichent leurs valeurs au lieu de
  « attendu : null » et « obtenu  : null ». Sur les deux chemins, un texte en capitales comme « CB »
  reçoit sa première différence, mais une liste ou un record n’en reçoit plus.
- Si vos tests réussissent mais qu’un test fourni échoue, le bilan indique « Vos tests : 3/3
  réussis, mais un test fourni échoue. » et explique que la version fournie du fichier modifié
  s’exécute aussi. Seuls les fichiers dont la version fournie échoue sont nommés. Les messages
  disent « version fournie » au lieu de « version d’origine ».
- La JVM de test s’arrête dès le verdict écrit. Après un délai, les processus arrêtés sont attendus
  et la copie de vérification est supprimée sans masquer le résultat. Le serveur d’exercice resté
  ouvert est arrêté au démarrage suivant. L’initialisation de l’espace est atomique.

### Interface locale

- L’API locale exige une clé de session propre à chaque lancement, transmise aussi au plateau.
- Une clé refusée affiche « Clé de session absente ou périmée. Près de l’horloge, faites un clic
  droit sur l’icône Piscine Java (au besoin, cliquez d’abord sur la flèche ^), puis choisissez
  Ouvrir Piscine Java. Ne relancez pas l’application : elle tourne déjà. » La page ne reste plus sur « Ouverture… ».
- Port 8080 occupé : le message cite un programme lancé depuis un autre éditeur ou une deuxième
  Piscine Java, et propose de le fermer ou de redémarrer l’ordinateur. Lumi donne le même conseil et
  ne confond plus l’avis « serveur resté ouvert … a été arrêté » avec un port occupé.
- Lumi conseille de chercher `System.exit` ou une boucle sans fin après un arrêt de Java, et ne
  donne plus le conseil de saisie pour un `Optional` vide (« No value present »). Une
  `NoSuchElementException` sans message reçoit un conseil qui couvre aussi la liste vide. Lumi
  explique qu’un test fourni en échec demande de corriger la méthode, donne au projet final le
  conseil du bilan avant celui de `DepotJpa`, rappelle « sans final ni private » pour les variables
  partagées et explique une requête dérivée qui cite une propriété absente de l’entité.
- Fiches en windows-1252 ouvertes, droits du fichier conservés à l’enregistrement, échecs
  d’ouverture expliqués, plus de conflit entre un essai libre et le terminal.
- MinGit est vérifié par son empreinte SHA-256. jpackage fonctionne sous une locale POSIX.

### Ateliers, jeu et cours

- Atelier 2 : face à une boucle qui ne lit pas de nouveau nombre, le test abandonne après deux
  secondes avec un conseil au lieu d’attendre sans fin. Atelier 6 : un CSV précédé d’une marque BOM
  est lu ; le message du test explique la marque et donne les deux lignes à ajouter après
  `Files.readAllLines`. Ateliers 7 et 9 : l’oubli du tri par identifiant est détecté. Ateliers 8 et 9 :
  espion sans Mockito (classe écrite à la main à l’atelier 8, fabriquée par `Proxy` à l’atelier 9),
  adresse `Location` complète acceptée, aussi par le client HTTP. Atelier 9 : le test fourni remet
  une tâche terminée à faire, ce qui détecte un statut fixe écrit dans `DepotJpa.enregistrer`.
- Cap Luciole : pseudo trop long refusé par un 400, adresse `Location` complète acceptée. Mission 6 :
  les lignes « Mia,100 » et « Lou,99 » vérifient la borne de 100 points. Mission 7 : la ligne
  « (5,'Eve',110,FALSE) » impose la colonne `gagnee` au lieu des points.
- Escales : variables partagées vérifiées à l’étape 1, liste vérifiée au défi 5, requête dérivée
  exigée au défi 9. H2, JUnit et les plugins Maven sont alignés sur le POM parent.
- Enquête 1, défi 1 et épreuve 1 : le deuxième test rappelle que `main` ne doit ni déclarer une
  deuxième fois les variables, ni leur affecter une valeur fixe. À l’épreuve 1, il essaie une réserve de 15 et attend 12.
- Cours : exemples dans chaque chapitre Spring, encodage selon Java 25, `split(",", -1)` testé dès
  les tests publics, lectures de l’étape 7 accordées avec H2 et JDBC.
- Cours : « Ajouter un filtre » ne donne plus le code de l’atelier 9 ; il pose des questions et
  renvoie au filtre par état du projet de prêt, dans le chapitre JPA. Cet exemple trie par nom
  (`findByEtatOrderByNomAsc`) et son test rouge vérifie un autre cas que le sujet : recopié en
  renommant, il fait échouer le test fourni sur l’ordre. La section 3 du chapitre n’a plus de table
  de correspondance avec l’atelier, et `EntiteMateriel` annonce sa table `materiel`. Le lexique de
  l’étape 9 décompose `findByNomOrderByPrixDesc`. Le chapitre SQL définit l’index qui rend visible
  l’oubli de `ORDER BY`, la découverte de la persistance modifie et supprime par `id`, et
  `DepotEspion` est un espion, c’est-à-dire un mock écrit à la main, comme le dit maintenant le
  chapitre 6-3, dont l’horloge figée devient un stub. Le parcours nomme `TitresTest.java` à
  l’étape 3, ne compte plus de « deux tâches » à l’étape 7 et propose à l’étape 9 un second filtre
  facultatif au lieu de répéter le test obligatoire.
- Enquête 1, défi 1 et épreuve 1 : le sujet demande `static` sans `final` ni `private` ; l’enquête 1
  parle de la valeur de `bateau`, plus de son nom, et son exemple ne donne plus la réponse attendue.
  Enquête 9 : le troisième indice nomme le paquetage de `@Transactional`. Exercice 5.3.1 : les
  exemples d’erreur montrent les messages exacts attendus. Atelier 2 : le sujet parle de méthodes.
  Atelier 9 : le sujet demande ce que chaque fichier apporte au filtre, et le corrigé répond fichier
  par fichier. Projet final : « une vérification reprise de l’atelier 9 » remplace « d’origine ».
- Atelier 6, carnet de Cap Luciole, corrigés et tests fournis des défi et épreuve 6 : l’encodage
  UTF-8 est écrit à chaque lecture et écriture de fichier, comme le demande le chapitre 5.6.

### Distribution

- Préparé sous Linux ou macOS, `outils.zip` contient désormais les dépendances Maven : le script
  `mvn` de ces systèmes recevait un chemin erroné pour le dépôt local. Le paquet est préparé puis
  rejoué hors connexion depuis son extraction, sous Windows et sous Linux ; il doit contenir H2 et
  Mockito. Le CI rejoue les ateliers et l’image Linux à chaque PR, et vérifie le manifeste des
  fichiers d’origine (`scripts/anciennes-versions.py --check`).
- `scripts/anciennes-versions.py <version>` ajoute l’étiquette au manifeste sans retirer les versions
  déjà recensées. `--check` échoue quand une version publiée manque et indique la commande à lancer.
  Une étiquette qui n’existe qu’avec ou sans v est signalée avec la commande corrigée.

## [1.0.0] — 2026-12-16

### Apprendre en autonomie

- Lumi propose une prochaine action hors connexion et aide à retrouver la première erreur dans le code.
- Lexique de 43 notions, 13 exercices de dépannage, 27 prévisions expliquées et neuf épreuves en Java.
- Quatre contrôles automatiques pour le menu en console. Projet final Spring Boot évalué par HTTP après redémarrage avec H2. Serveur de démonstration et client de test intégrés.
- Bilan personnel imprimable et enregistrable en texte. Détection des modifications sur les sources déjà évaluées.
- Mode accompagné toujours disponible. Les changements de mode conservent le travail du stagiaire.

### Cap Luciole et accompagnement

- Jeu évolutif en neuf missions, du nom du bateau à la reprise d’une partie avec Spring Boot et H2.
- Neuf enquêtes, neuf défis et quatre mini-jeux. Trois indices sur 103 fiches.
- Trente-six cartes de révision avec rappels espacés et démonstration de fin de semaine.
- Export volontaire d’un bilan local et comparaison de deux bilans dans le guide du formateur.
- Kit formateur avec le ZIP du stagiaire, une visite en 22 vues, une démo, une fiche A4 et les empreintes SHA-256.
- Vérification complète du jeu, du plateau, des 27 activités et des bilans avec la version portable.

### Du premier programme à une API Spring Boot

- Neuf ateliers sur un gestionnaire de tâches, 40 exercices guidés parmi 66,
  projet individuel sur CSV et huit chapitres supplémentaires.
- SQL, JDBC, HTTP, Spring Boot, MockMvc et JPA. Client HTTP accessible dans le
  navigateur et contrôle du redémarrage avec H2.
- Éditeur web local, essais libres avec saisies, tests publics, lectures par exercice et correction
  accessible après un essai. Guide pour la première séance et grille de suivi exportable.
- Java et javac dans les images portables, MinGit sous Windows, distribution Maven
  et dépendances des ateliers préparées avant l’emballage.
- Exercices intacts à faire, cause et emplacement de la première différence,
  détection des tests vides et conseils de style non bloquants. Contrôles de
  cohérence des sujets, des mutations, du navigateur et des 66 rendus.
- Reprise des anciens dossiers sans réécrire les fichiers personnels. Les options
  `-Force` et `--force` du bootstrap créent un dossier voisin si nécessaire.

## [1.0.0-rc.1] — 2026-06-17

Première **release candidate** de la v1, issue de la remédiation d'un audit qualité
(expérience apprenant / couverture pédagogique / bonnes pratiques).

### Expérience apprenant
- **Démarrage corrigé** : la doc « standalone » pointait vers un `piscine.bat`/ZIP retiré en 0.7.0 ;
  remplacée par le parcours **installeur jpackage** (un apprenant autonome était bloqué dès l'étape 1).
- **Gamification rendue visible** : le retour d'un `submit` annonce désormais l'XP gagnée, les montées
  de niveau et les badges débloqués ; le tableau de bord affiche barre d'XP + badges (nouvel endpoint
  `/api/profil`) ; la bannière du REPL met en avant `submit` et `profil`.
- Docs alignées sur le comportement réel (évaluation de **tout** le sous-groupe, plus d'« arrêt au
  premier échec » ; commandes `submit`/`profil` documentées).

### Contenu pédagogique
- **Java 25 « hybride »** : introduction de `void main()` / `IO.println` (JEP 512) **à côté** du `main`
  classique ; idiomes modernisés (`var`, `Stream.toList()`, text blocks).
- **Bugs de cours corrigés** (dont des exemples qui ne compilaient pas : génériques 4-5, dates 5-8),
  marqueurs de conflit Git, immuabilité des `record`, `%` sur `double`, démo `==` sur chaînes.
- **Lacunes comblées** : contrat `equals`/`hashCode` complet, piège `List.of()` immuable, virtual threads
  (JEP 444), test doubles/mocking, `git fetch`/`pull`/`merge --abort`/`restore`, `finally`+`return`,
  inexactitude des flottants, locale de `Scanner`, varargs, utilitaires `Arrays`, `strip()`/`trim()`,
  `toString()` manuel, chapitre **dates/heures reconstruit**.
- **Nouvel exercice** `3.1.4-egalite-carte` (`equals`/`hashCode` + cohérence `HashSet`).

### Qualité / outillage
- Nouveau garde-fou CI **`scripts/check-lesson-snippets.py`** (job `exemples-cours`) : compile les blocs
  de cours marqués ` ```java compile ` pour empêcher tout exemple non compilable de passer.

## [0.7.0] — 2026-06-16

GUI de bureau (tableau de bord + terminal git intégré) packagée en installeurs jpackage, et
**rebranding complet** « Piscine ETNC » → **« Piscine Java »** : plateforme générique
d'apprentissage du Java pour l'onboarding de nouveaux développeurs, dépôt **public** sous licence **MIT**.

### Identité & licence
- **Rebranding** « Piscine ETNC » → **« Piscine Java »** : suppression de toute référence à l'ETNC
  et de l'habillage thématique militaire (cours et exercices réécrits en contexte d'équipe logicielle —
  `Soldat` → `Membre`, grades militaires → niveaux de séniorité, etc.). Namespace Java
  **`etnc.*` → `piscine.*`** (paquets, dossiers, coordonnées Maven/Gradle, ressources).
- **Licence MIT** (remplace l'en-tête provisoire « tous droits réservés / usage interne »).
- Retrait des artefacts internes de développement (`docs/superpowers/`, `.claude/`).

### Build
- Build de la moulinette migré de **Maven** vers **Gradle 9.5.1** (wrapper versionné
  `moulinette/gradlew`, uber-jar via plugin Shadow, suites taguées `testGit`/`testTools`/`testE2e`).
  Les projets des **exercices restent en Maven** (`./mvnw` conservé à la racine).

### Moulinette
- Logique console extraite en bibliothèque (**`ConsoleSession`**) — le REPL terminal devient
  un client de la façade ; prépare la GUI v1.
- Nouveau module **`gui`** : serveur HTTP local (JDK, lié à 127.0.0.1, port éphémère ou `--port`)
  + terminal web **xterm.js vendoré** (zéro réseau à l'exécution). Uber-jar `moulinette-gui.jar`
  (l'uber-jar reste le classpath d'outillage des checkers).
- **Tableau de bord** GUI : progression par module/sous-groupe/exo (✓/●/🔒, séquentiel),
  historique des rapports moulinette rendus en markdown (marked.js vendoré), boutons
  « Explorateur » / « Terminal système », site de cours Docusaurus monté sous `/cours/` (`--site`).
- La moulinette **persiste la progression** dans `<workspace>/.piscine/progress.json`
  (un exo validé ne redescend jamais).

### Distribution
- **Installeur jpackage** « Piscine Java » : `.exe` Windows **par utilisateur** (sans admin,
  JRE + MinGit + exercices + site de cours embarqués, répertoire modifiable), `.deb` et
  app-image portable Linux — workflow CI **Release** sur tag `v*`. Mode zéro-argument de la
  GUI : workspace auto-initialisé dans `~/PiscineJava` (env `PISCINE_HOME`), données hors du
  répertoire d'installation. Remplace le bundle ZIP (`build-bundle` retiré).
- Résolution git explicite : propriété `piscine.git` (MinGit embarqué) → env
  `PISCINE_GIT_HOME` → `git` du PATH.
- **App invisible avec icône de zone de notification** : l'exe jpackage n'a aucune fenêtre
  console ; un tray « P » (Ouvrir / Quitter, double-clic = ouvrir) est le point de contrôle.

### Retiré (v1 : piscine 100 % locale)
- **Mode `nominal`** (plateforme serveur) et option `--mode` : abandonnés, l'enum `Mode` ne
  garde que `LOCAL`. Plus aucune mention de GitLab/forge distante/notation externe dans le
  parcours stagiaire (cours, README).

## [0.6.0-rc.1] — Release Candidate (2026-06-08)

Première **release candidate** : tout le contenu pédagogique des 6 modules est livré, la
moulinette est évaluante, et le mode standalone hors-ligne est en place.

### Contenu pédagogique
- **6 modules de cours** complets (Docusaurus) : Fondamentaux, Tableaux/Chaînes/Méthodes, POO,
  Collections/Génériques/Lambdas, Exceptions/I/O, Tests/Git.
- **65 exercices** individuels (10 + 12 + 14 + 12 + 10 + 7) au format standardisé.
- **3 projets binôme** : mini-domaine OO, persistance fichier (TaskManager CLI), mini-moulinette
  pédagogique (projet final, avec exigences tests JaCoCo ≥ 70 % + workflow Git branches/PR).

### Moulinette
- Notation **hors-ligne** : `javac` + JUnit ConsoleLauncher embarqués dans l'uber-jar (zéro Maven,
  zéro réseau à l'exécution).
- Checkers : compilation, tests publics, tests privés, style (Checkstyle, *advisory*).
- **`MutationChecker`** (nouveau) : grade les exos « écriture de tests » (module 6.1) — les tests
  du stagiaire doivent passer sur l'impl correcte et **tuer** des mutants cachés. Sélection des
  checkers par exo via `Checker.appliesTo`.
- Exos Git (module 6.2) : notation par **état d'un dépôt-jouet** (le stagiaire pilote git depuis
  Java via un helper fourni).

### Mode standalone (cible de cette RC)
- ZIP autonome Windows : JDK 25 portable, MinGit épinglé (SHA-256 vérifié), moulinette
  pré-compilée, site de cours servi en local. Aucune installation, aucun réseau.
- Produit par `scripts/build-bundle.ps1` / `.sh`.

### Filets de sécurité
- CI GitHub Actions : build moulinette + suites taguées, `valider-solutions` (la solution de
  référence de chaque exo passe ses tests **et** — pour les exos à mutants — les tue), lint des
  exercices, build Docusaurus.
- E2E `BundleGradingE2EIT` : valide le **chemin de notation console** (celui du bundle) sur de
  vrais exos M4-M6, dont le `MutationChecker` (6.1) et les tests forkant git (6.2).

### Validation du bundle standalone (2026-06-08)
Le bundle a été **assemblé et exécuté de bout en bout** sur une machine Windows (build-bundle :
JDK 25 portable + **MinGit 2.54.0 SHA-256 vérifié** + uber-jar + site + 65 exos ; ZIP de ~200 Mo
produit). Depuis le **bundle assemblé** (toolchain embarquée), un `init` puis un rendu réel ont
**noté ✓ OK les 7 exercices du module 6** : 6.1 (4/4, via le `MutationChecker` du jar) et 6.2 (3/3,
tests forkant `git`). Correctif au passage : `build-bundle.sh` retombe sur `jar` du JDK quand `zip`
est absent (fréquent sous Git-Bash Windows).

### Known issues / à finaliser avant GA
- **Dernier smoke recommandé** : décompresser le ZIP et lancer **`piscine.bat`** sur une machine
  Windows *vierge* (sans Java/git) — le runtime et l'empaquetage sont validés ; ne reste que la
  double-cliquabilité du `.bat` sur poste neuf.
- **Style en mode advisory** (non bloquant) — choix beta ; durcissement prévu (#53).
- **Pas de note pondérée /20** : verdict binaire pass/fail par checker (la pondération
  `evaluation.yml` n'est pas encore consommée par le runtime).
- **À venir (Phase 4)** : isolation Docker du runner (#30), PMD/SpotBugs, anti-triche JPlag (#29),
  GitLab CE on-premise (#26), branding Piscine Java du site (#33).

[Unreleased]: https://github.com/Benjamin-Curlier/piscine-java/compare/1.0.0...HEAD
[1.0.0]: https://github.com/Benjamin-Curlier/piscine-java/releases/tag/1.0.0
[1.0.0-rc.1]: https://github.com/Benjamin-Curlier/piscine-java/releases/tag/v1.0.0-rc.1
[0.7.0]: https://github.com/Benjamin-Curlier/piscine-java/releases/tag/v0.7.0
[0.6.0-rc.1]: https://github.com/Benjamin-Curlier/piscine-java
