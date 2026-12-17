# Architecture de la moulinette

## Du navigateur à l’évaluation

Le projet Gradle sous `moulinette/` fournit plusieurs modules.

| Module | Rôle |
| --- | --- |
| `framework` | Contrats de vérification, résultats et rapports. |
| `runner` | Processus locaux, durée maximale, lecture parallèle et bornée des sorties. |
| `reports` | Rapports JSON et Markdown d’un exercice. |
| `cli` | Entrée de contrôle isolée pour l’intégration continue. |
| `console` | Catalogue, dépôt Git du stagiaire, session, vérifications et ateliers. |
| `gui` | Serveur local, éditeur, cours, rapports et terminal web. |

`LocalWorkspaceInitializer` construit l’espace du stagiaire dans un dossier caché
voisin, puis le met en place. Un échec, git absent par exemple, laisse la destination
telle quelle : l’initialisation peut être relancée.

À chaque ouverture, `supplyPublicFiles` ajoute les fichiers manquants sans recopier un
dossier `src` existant. `PreviousVersions` remplace ensuite un fichier des ateliers
seulement si son texte normalisé a l’empreinte SHA-256 d’une version publiée du même
chemin. La normalisation retire la marque BOM UTF-8 et ramène les fins de ligne CRLF
à LF : un original réécrit par Git sous Windows reste reconnu. Ces empreintes viennent
de `ateliers/versions-precedentes.json`, produit par `scripts/anciennes-versions.py`
à partir des étiquettes de version, avec la même normalisation. Un fichier modifié
par le stagiaire reste tel quel et rien n’est supprimé. Le remplacement passe par un
fichier voisin renommé d’un seul mouvement, avec les droits du fichier remplacé. Les
fichiers remplacés sont ensuite enregistrés dans un commit séparé, « piscine: mise à
jour des fichiers fournis », sur la branche courante et sans lancer de hook : ils
n’entrent ni dans `git status` ni dans le rendu suivant. Si Git ne peut pas créer ce
commit (HEAD détachée, opération en cours, index verrouillé), les fichiers restent
remplacés sans commit. La console et le terminal web de la GUI annoncent le nombre de
fichiers mis à jour sous leur bannière. La GUI affiche aussi les messages du démarrage
en haut des pages, à commencer par **Mon parcours**, dans un bandeau à fermer avec
**Compris**.

Après une modification d’un départ, d’un test, d’un sujet ou d’un POM copié dans les
ateliers, relancez le script et enregistrez le manifeste avec la modification. Une
classe fournie dont la nouvelle version retire quelque chose qu’un code de stagiaire
écrit avec une version publiée peut appeler (méthode, champ, constructeur) doit rester
hors de la mise à jour : ajoutez son chemin à `GARDER` dans le script. C’est le cas
aujourd’hui de `Avis.java` au défi 9, dont les accesseurs `getPort` et `isPublie` ont
disparu. Après chaque publication, ajoutez la nouvelle étiquette, par exemple
`python3 scripts/anciennes-versions.py 1.1.0`, pour que la version suivante mette
aussi à jour les dossiers créés avec celle-ci. Indiquez l’étiquette exactement comme
sur GitHub, avec ou sans v : 1.0.0 n’en a pas, une étiquette poussée pour le workflow
de publication commence par v. Le script signale une étiquette qui n’existe qu’avec ou
sans v. Les étiquettes indiquées s’ajoutent à la liste sans retirer les versions déjà
recensées. Le CI lance `--check` : il signale un manifeste en retard et une étiquette
de version publiée absente de la liste.

`ConsoleSession.open` relie le catalogue, les commandes, les vérifications et Git.
Le terminal et la GUI appellent `ConsoleSession.execute`. Les serveurs des cours et
de l’interface utilisent deux ports locaux distincts. L’application Spring Boot
d’exercice a son propre cycle de vie sur `127.0.0.1:8080`.

### Accès à l’API locale

`GuiServer` écoute sur `127.0.0.1` uniquement. Les routes `/api/` exécutent du code,
démarrent des serveurs et réécrivent les sources du stagiaire. Elles cumulent trois contrôles :

- l’en-tête `Host` doit nommer `127.0.0.1` ou `localhost` avec le port de l’interface. Une page
  qui ferait pointer son propre domaine vers le poste est refusée ;
- une `Origin` présente doit être celle de l’interface. Un autre site ouvert dans le navigateur
  ne peut pas envoyer de requête ;
- l’en-tête `X-Piscine-Cle` doit porter la clé de session du lancement. Les deux premiers
  contrôles arrêtent les pages web, pas les autres programmes du poste. Un programme d’un
  autre compte peut joindre le port local sur une machine partagée, mais ignore la clé.

`Main` tire la clé à chaque lancement : 32 octets de `SecureRandom` en base64url. Les bancs de
test la fixent avec `PISCINE_GUI_CLE`, 32 à 128 caractères parmi `A-Z a-z 0-9 _ -`. Une valeur
mal formée est ignorée avec un avertissement. L’adresse ouverte au démarrage, par l’icône de
notification ou affichée dans la console porte `?cle=…`. `cle.js` range la clé dans le
`localStorage` de l’origine, port compris, puis la retire de la barre d’adresse. Chaque appel
à `/api/` la renvoie. Le serveur compare en temps constant. Sans la bonne clé, il répond 403
avec un message que l’interface affiche en haut de la page. Les fichiers statiques restent
publics. Aucun cookie ne porte la clé : un cookie ne dépend pas du port et partirait aussi
vers le serveur Spring Boot de `127.0.0.1:8080`. Le plateau `/cap/` lit la même clé et ne
l’envoie qu’à `/api/terminal`. Si le navigateur refuse le stockage, la clé reste dans l’adresse
de l’interface et `Cle.query()` l’ajoute aux liens du plateau en mode Java. Servi par Spring,
le plateau n’en a pas besoin.

Sous Windows, un compte standard ne lit pas la ligne de commande des processus d’un autre
compte. Sous Linux, l’adresse complète passe dans celle du navigateur que l’application
démarre. Sur un poste Linux partagé, masquez les processus des autres comptes avec l’option
`hidepid=2` de `/proc`.

## Un exercice du catalogue

1. `Classroom` résout une fiche depuis le catalogue de référence. L’éditeur modifie
   les fichiers de départ dans l’espace stagiaire. Il compare le contenu initial à
   celui sur disque avant de remplacer le fichier. Un conflit renvoie HTTP 409.
2. `submit 1.1` prépare la branche locale `rendu/1.1` et enregistre les changements.
   L’envoi à l’origine du dépôt local déclenche `SubmissionTrigger`.
3. `MoulinetteRunner.Default` examine tous les exercices du groupe dans l’ordre
   de `position`. Un départ intact reste à faire. Pour les autres, un contrôle
   bloquant en échec interrompt les contrôles de cet exercice. Les suivants sont
   examinés. Les conseils de style apparaissent dans le résultat sans invalider
   la réussite.
4. Le rapport du groupe se trouve dans `.piscine/reports/` et les JSON par exercice
   dans leur dossier `.piscine/reports/`. Les réussites consécutives depuis le début
   du groupe sont ajoutées à `.piscine/progress.json`. Les réussites déjà acquises
   restent enregistrées.

Pour les premiers programmes autonomes, `/api/trial` permet de rejouer une entrée
libre. Le chemin de la classe principale est déduit du départ du catalogue.
L’essai est indépendant des rendus, du score et de l’accès aux corrections.

Les sources Java des exercices sont compilées avec `javac`. `JavaToolkit` utilise
le JAR de l’application comme classpath pour JUnit, AssertJ et Checkstyle. Ce JAR
contient aussi apiguardian, sans quoi `javac` précède chaque erreur d’une centaine
d’avertissements. Le `TestLauncher` exécute la JUnit Platform dans une autre JVM.
Il rend le verdict dans un fichier séparé de la sortie du stagiaire, puis arrête
cette JVM, même si le code testé laisse un thread actif. Il compare les chaînes et
signale la première différence. Un ensemble vide de tests ne valide pas l’exercice.

Des tests de référence qui ne compilent pas avec le rendu, ou une JVM de test
arrêtée avant son verdict (`System.exit`, mémoire épuisée), sont des échecs du
rendu. Le libellé « ERREUR TECHNIQUE » reste réservé aux pannes de l’outil, comme
une JVM de test qui ne démarre pas.

Pour le groupe 6.1, `StudentSources` sélectionne `starter/src/test/java`.
`MutationChecker` vérifie que les tests passent sur le code correct puis échouent
sur chacune des implémentations volontairement fautives de `mutants/`.

## Un atelier du parcours

`ateliers/parcours.json` référence les dossiers d’étape et les exercices.
`scripts/sync-parcours.py` produit `chapitres.json` et les deux index Markdown.
Gradle embarque les deux fichiers JSON dans les ressources web.

- L’atelier 1 lance un fichier Java. Le projet individuel compile le menu et le
  lecteur CSV de l’atelier 6. Son scénario remplace les saisies au clavier.
- Les ateliers 2 à 9 lancent Maven. `MavenTool` extrait la distribution et le cache
  préparés dans l’espace de travail puis invoque Maven en mode hors connexion.
  En mode dépôt, le wrapper fournit Maven. `WorkshopReport` lit les rapports Surefire.
  Il présente les échecs d’assertions JUnit et AssertJ comme `TestLauncher`, grâce à
  `checkers/FailureText` que les deux chemins partagent : message du test, « attendu »,
  « obtenu », première différence entre deux textes (jamais pour une liste, une `Map`
  ou un record), et chaque vérification d’un `assertAll`. Un rapport Surefire ne dit pas
  si une valeur est un texte : deux valeurs en capitales passent pour des constantes
  d’enum seulement si l’une contient `_` ou si les deux ont au moins 4 caractères.
  `TestLauncher` montre une valeur non sérialisable, comme un record, par sa
  représentation texte. Les échecs de MockMvc et d’`assertThrows` gardent le texte de
  Spring ou de JUnit. Si le contexte Spring ne démarre pas, `WorkshopReport` lit la
  trace et affiche une seule fois la dernière cause (« Caused by: »). Une JVM de
  test arrêtée par le code vérifié reçoit le même message qu’aux escales, mais
  seulement si Surefire montre qu’un test avait démarré (« Crashed tests » ou une
  ligne « Running ») : une JVM qui ne démarre pas garde les lignes d’erreur de Maven.
  Une erreur de compilation garde les lignes de javac, sans l’aide générale de Maven.
- `ProjectCopy` vérifie une copie temporaire du projet : sources et tests du stagiaire,
  POM de la distribution. Rien n’est écrit dans l’atelier, pas même `target`.
- `ReferenceTests` garde les tests livrés comme juges. Un test identique à l’original
  sert tel quel. Un test supprimé est remplacé par l’original. Un test modifié est
  complété par une copie de l’original, `ReferenceX` dans le même paquetage, avec ses
  propres bases H2 en mémoire. Les tests ajoutés par le stagiaire s’exécutent et comptent.
  Les chiffres affichés restent ceux de ses fichiers. Une copie d’origine en échec
  empêche la réussite et le retour l’explique. Si tous les tests du stagiaire
  réussissent, le bilan devient « Vos tests : N/M réussis, mais un test fourni
  échoue. ». Seuls les fichiers dont la version fournie échoue sont nommés. Un test livré corrigé dans une nouvelle
  version s’applique donc aussi aux espaces existants, à côté de la copie du stagiaire.
  Après la 1.0.0, les tests d’origine de l’enquête 1, du défi 1 et de l’épreuve 1 lisent
  des variables partagées. Si le code du stagiaire compile seul mais pas avec ces tests,
  `EarlyCheck` et `Assessment` placent juste après « Compilation interrompue. » une note
  qui nomme le fichier, les variables et les déclarations à écrire, puis la sortie de
  javac sous « Détail du compilateur : ». Une dernière ligne renvoie à cette note, que
  les erreurs de javac font sortir de l’écran du terminal.
- `PracticeServer` lance une seule API locale à la fois, depuis le dossier de l’atelier
  concerné. Le serveur exécute la dernière version compilée à son démarrage.
  `.piscine/serveur-exercice.json` note son numéro de processus, sa date de démarrage et
  son JAR. Après une fermeture forcée de l’application, `demarrer` et `arreter` arrêtent
  ce processus s’il correspond encore à la note. Un autre programme n’est jamais arrêté.
- `.piscine/ateliers/` contient les derniers retours et marqueurs de réussite.
  L’exécution du scénario du projet n’attribue aucun point.

Ces contrôles s’exécutent avec les droits de l’utilisateur. Le délai et la taille
de sortie limitent certains incidents ordinaires. L’environnement convient à des
programmes de formation de confiance sur un poste individuel.

## Guide local, contrôles et projet final

- `OfflineGuide` lit les neuf étapes de `ateliers/autonomie/guide.json`. Le client
  demande une question à `/api/autonomie`. La réponse attendue arrive après
  `POST /api/accompagnement`. Le numéro de tentative empêche deux onglets de compter
  deux fois la même prévision. `.piscine/autonomie-v1.json` conserve les séries, les
  blocages et le mode de progression. Les recherches du lexique restent dans le navigateur.
- `Assessment` assemble les sources dans un répertoire temporaire, utilise les tests
  de la distribution, puis enregistre le dernier résultat et l’empreinte des fichiers Java
  dans `.piscine/autonomie/`. Les six premières épreuves utilisent JUnit directement.
  Les trois suivantes et le projet Spring Boot utilisent Maven. `MenuCheck` exécute
  le menu sur un CSV isolé. Le contrôle final redémarre Spring et interroge H2 par HTTP.
- `atelier final demarrer` assemble le contrôleur du bilan et les sources de l’atelier 9
  avec le POM et le client HTTP de la distribution. Le JAR et la base H2 de démonstration
  restent dans `ateliers/autonomie/final/target` et `donnees`. Un essai manuel ne change
  ni les fichiers de l’atelier ni les tentatives d’évaluation.
- `Mes compétences` produit un texte local ou une impression. Le format version 1 du
  bilan JSON volontaire destiné au guide du formateur reste inchangé.

## Cap Luciole, carnet et bilan

`Mission` porte les identifiants des neuf missions cumulatives et des 18 activités
indépendantes. `Classroom` choisit le fichier à modifier, le sujet, les exemples
et le test de l’étape. Après un premier essai, la correction peut être demandée
explicitement. Les fichiers de solution restent dans la distribution de référence.

- `EarlyCheck` compile les étapes 1 à 6 dans un répertoire temporaire, exécute
  les tests JUnit puis conserve le moteur validé avec `BoardRunner`. Les fichiers des
  missions suivantes, jusqu’à la 7, viennent des départs de référence pour ne pas
  dépendre du futur code de l’apprenant. Les autres classes du jeu, dont celles
  ajoutées par l’apprenant, sont compilées dès qu’un fichier vérifié les utilise.
  Les classes Spring des missions 8 et 9 ne sont jamais demandées.
- Les tests de l’apprenant pour les missions atteintes s’exécutent dans une première
  JVM, qui fournit les chiffres affichés. Les copies d’origine de ses tests modifiés
  s’exécutent ensuite dans une seconde JVM, avec les mêmes règles que `ReferenceTests`.
  Les escales 1 à 6 suivent le même chemin.
- À partir de l’étape 7, `LucioleCommand` utilise Maven sur une `ProjectCopy`. Le filtre
  Surefire ajoute les copies d’origine des missions demandées. La régate SQL relit les
  scores locaux dans une base H2 temporaire. `PracticeServer` est partagé avec
  les ateliers. La mission 8 utilise la mémoire, la 9 une base fichier.
- Les épreuves et le projet final restent des évaluations : `Assessment` n’utilise que
  les tests de la distribution.
- Le plateau est servi par la console graphique sous `/cap/` et par Spring à la
  racine du serveur du jeu. Avant Spring Boot, les demandes passent par des
  commandes qui rejouent les caps dans une JVM distincte. La version autonome
  simule le jeu en JavaScript sans écrire de fichiers.
- `Notebook` associe les cartes et indices à leurs fiches. `GET /api/aventure`
  fournit les tentatives, les indices déjà ouverts et les questions. Le prochain
  indice, la correction d’une carte et les records passent par `POST /api/pratique`.
  Les tentatives concurrentes sont distinguées par un compteur.
- `.piscine/carnet-v1.json` et `.piscine/luciole` restent dans le profil. Le navigateur
  construit un export volontaire limité à des identifiants, dates et résultats.
  `scripts/bilan.js` vérifie le format et les clés avant de remplacer le bilan
  affiché par le guide. Les notes du formateur ont leur propre format.

## Ajouter un Checker

1. Implémenter `framework.Checker` (méthode `id()` + `check(CheckerContext)`).
2. Utiliser `JavaToolkit` pour compiler/exécuter au besoin ; renvoyer `CheckResult.ok()/fail(...)/error(...)`.
3. L'enregistrer dans `ConsoleSession.open` (liste `checkers`, dans l'ordre voulu).
4. Pour un Checker **non bloquant** (advisory), redéfinir `default boolean isBlocking()` à `false` : son échec est rapporté mais n'arrête pas la chaîne ni ne fait échouer l'exo (cas du `StyleChecker` en beta).
5. Pour un Checker **spécifique à un type d'exo**, redéfinir `default boolean appliesTo(CheckerContext)` : `MoulinetteRunner.Default` filtre la liste dessus avant exécution (cas du `MutationChecker`, actif seulement sur les exos « écriture de tests »).

## Ajouter un exercice

Structure (voir `docs/format-exercice.md`) :
```
exercises/module-X/M.S.E-slug/
  starter/        code de départ (copié dans le workspace stagiaire)
  tests/          tests publics (+ utilitaires comme CaptureSortie)
  tests-prives/   tests privés (exécutés par la moulinette)
  solution/       solution de référence
  metadata.yml    sous_groupe, position (ordre de difficulté), notions
  evaluation.yml  critères + poids (note /20 à venir)
```
Le `MoulinetteRunner` évalue les exos d'un sous-groupe dans l'ordre `position` croissant.

## Tests

| Suite | Tag | Lancer (depuis la racine) |
|---|---|---|
| Unitaires | (aucun) | `moulinette/gradlew -p moulinette :console:test` |
| Intégration git | `git` | `moulinette/gradlew -p moulinette :console:testGit` |
| Outillage (compile/test/style réels) | `tools` | `moulinette/gradlew -p moulinette :console:testTools` |
| Bout en bout | `e2e` | `moulinette/gradlew -p moulinette :console:testE2e` |

La tâche `test` par défaut exclut les tags `git`, `e2e`, `tools` (les suites lourdes ne tournent qu'à la demande, via leurs tâches dédiées). Le CI GitHub Actions (#11a) exécute les quatre suites.

## Limites connues & dette

- **Style advisory en beta** : le `StyleChecker` est non bloquant (`isBlocking()==false`) ; durcissement prévu tâche #53.
- **PMD** différé (le `StyleChecker` est prévu pour l'accueillir ; Checkstyle seul aujourd'hui).
- **Note pondérée /20 + seuil** : pas encore calculée (pass/fail par Checker).
- **`ReportGenerator` JSON fait main** : migration vers Jackson prévue (tâche #55) quand le format se stabilise.
- **Anti-triche** (tests-prives visibles dans le bundle) : tâche #29.
- **Isolation Docker** du runner : tâche #30.
- **Mode `nominal`** (plateforme serveur) : **abandonné en v1** (piscine 100 % locale, auto-rythmée) ; l'enum `Mode` ne garde que `LOCAL`.
