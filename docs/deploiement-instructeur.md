# Préparer une séance et distribuer la Piscine

## Remettre le bon paquet

La version complète contient les cours, les 66 exercices, les neuf ateliers,
Cap Luciole et ses activités, l’éditeur, les commandes Java et le cache Maven.
Le paquet Windows embarque MinGit.
Utilisez l’image produite depuis cette version du dépôt. Les versions antérieures
au parcours Spring ne contiennent pas les neuf étapes.

Sous Windows, remettez **le ZIP** et son **empreinte SHA-256**. Le stagiaire fait
**Extraire tout** vers un chemin court autorisé par le poste puis lance
`Piscine Java\Piscine Java.exe`. Vérifiez la politique logicielle avec votre service
informatique si le lancement est bloqué. Le paquet produit par les commandes locales
ci-dessous est non signé.

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\Piscine-Java-Windows-portable.zip
Get-Content -LiteralPath .\Piscine-Java-Windows-portable.zip.sha256
```

Le navigateur communique avec la machine locale. Le serveur des cours utilise
un port libre entre 8800 et 8899. Les ateliers et missions 8 et 9 utilisent à tour de rôle
`127.0.0.1:8080`. Le serveur de l’interface utilise un autre port local libre.
L’application ouvre son adresse avec une clé propre au lancement (`?cle=…`). Les pages
ouvertes dans le navigateur ne peuvent donc pas commander l’interface. Sous Windows, un compte
standard ne lit pas la clé dans les processus d’un autre compte. Sous Linux, l’adresse complète
figure dans la ligne de commande du navigateur : sur un poste partagé, montez `/proc` avec
l’option `hidepid=2`. La clé ne protège pas l’interface des programmes lancés sous le compte
du stagiaire lui-même. Une adresse recopiée sans la clé affiche « Clé de session absente ou
périmée ».

## Vérifier le démarrage sans toucher au profil du stagiaire

Dans une **nouvelle fenêtre** PowerShell ouverte à la racine du dossier extrait,
réservez un répertoire neuf pour la démonstration. La variable d’environnement
reste limitée à cette fenêtre et à l’application lancée depuis celle-ci.

```powershell
$env:PISCINE_HOME = Join-Path $env:TEMP ("piscine-demo-" + [guid]::NewGuid())
& ".\Piscine Java\Piscine Java.exe"
```

1. Dans l’atelier 1, remplacez `15` par `20`. Vérifiez l’affichage du titre accentué.
2. Ouvrez 1.1.1, complétez le programme, cliquez sur **Vérifier le groupe 1.1**.
   Le premier exercice réussit. Les deux autres restent à faire.
3. Ouvrez un chapitre depuis l’onglet **Cours** d’une fiche. À l’atelier 3,
   vérifiez que le départ obtient deux tests réussis sur trois.
4. À l’étape 6, ouvrez le projet individuel et exécutez son scénario.
5. À l’étape 8, démarrez le serveur et ouvrez le client HTTP. Le départ est
   volontairement incomplet. Vérifiez que le client répond puis arrêtez le serveur.
6. Dans **Cap Luciole**, nommez le bateau et réglez la réserve sur 20.
   Lancez les tests puis choisissez **Jouer avec mon Java**. Vérifiez le nom sur la carte.
7. Terminez une partie de **Signaux du phare** et ouvrez un indice dans une fiche.
   Exportez le bilan depuis **Mes résultats** et lisez-le dans le tableau de bord du guide.
8. Fermez l’application depuis l’icône près de l’horloge et fermez la fenêtre
   PowerShell. Le stagiaire lance ensuite l’application avec son compte habituel.

Le dossier par défaut est `%USERPROFILE%\PiscineJava\workspace`. Les rapports et
les sauvegardes H2 se trouvent dans le dossier du stagiaire. Conservez aussi
`.piscine` à la racine du dossier de travail. Ce répertoire contient le carnet,
les versions validées du moteur et les résultats des escales.

Ne lancez pas deux instances sur le même espace. Pour refaire un essai à zéro,
choisissez un autre `PISCINE_HOME`. Conservez les travaux existants.

## Mettre à jour un poste

Fermez la Piscine avec **Quitter** dans le menu de l’icône près de l’horloge.
Copiez le dossier de travail complet, y compris `.piscine`, avant la mise à jour.
Décompressez la nouvelle version dans un **nouveau dossier** et lancez-la avec le
même compte et le même `PISCINE_HOME`. Au premier lancement, l’application reprend
l’espace existant :

- Dans `ateliers`, chaque fichier fourni resté intact (départ, test, sujet, POM)
  est remplacé par sa version corrigée. Seul `Avis.java` au défi 9 garde sa version
  1.0.0, avec `getPort` et `isPublie`, pour ne pas casser une solution qui les
  appelle. Un fichier modifié par le stagiaire est conservé, même d’un seul
  caractère. Rien n’est supprimé. Les ateliers absents sont ajoutés, mais une
  classe supprimée ou renommée par le stagiaire n’est pas recréée.
- Les fichiers remplacés sont enregistrés dans un commit séparé, « piscine: mise à
  jour des fichiers fournis », sur la branche courante, avec « Piscine Java » pour
  auteur : le journal ne l’attribue pas au stagiaire. Ces fichiers n’apparaissent
  donc ni dans `git status` ni dans le rendu suivant. Si Git ne peut pas créer ce
  commit (HEAD détachée, fusion ou autre opération Git en cours), les fichiers
  restent remplacés sans commit ; le commit est retenté au démarrage suivant avec
  ceux que le stagiaire n’a pas modifiés entre-temps.
- Si des fichiers ont été remplacés, un bandeau s’affiche en haut des pages, dès
  **Mon parcours**, jusqu’au clic sur **Compris**. Il donne leur nombre, rappelle
  que les modifications du stagiaire n’ont pas été touchées et explique quoi faire
  si une activité réussie échoue. Le terminal web affiche le même texte.
- Dans `exercises`, seuls les sujets et les tests publics manquants sont ajoutés.
  Ceux déjà présents ne sont pas actualisés, et les fichiers `starter` ne sont
  jamais remplacés. La fiche affiche toujours l’énoncé et les tests publics de la
  nouvelle version : une ancienne copie annotée du sujet peut donc différer de
  l’énoncé affiché. Les anciens départs intacts de 5.3.1 et 6.2 sont reconnus comme
  non commencés grâce à leur empreinte, après normalisation des fins de ligne.

Contrôlez ensuite un ancien exercice puis ouvrez **Mon guide**.

### Activités à revoir après la 1.0.0

Quelques activités réussies avec la 1.0.0 peuvent échouer après la mise à jour.
Leur test vérifie maintenant un cas que l’ancien test laissait passer :

| Activité | Ce que le test vérifie maintenant |
| --- | --- |
| Atelier 6 | Un CSV qui commence par la marque BOM ajoutée par Excel est lu sans ligne refusée. |
| Ateliers 7 et 9 | Les tâches sont rendues dans l’ordre des identifiants, même si la base propose un autre ordre. |
| Atelier 9 | Une tâche terminée peut redevenir à faire : `DepotJpa.enregistrer` écrit le statut reçu, pas une valeur fixe. |
| Enquête 1, défi 1 et épreuve 1 | Les variables sont partagées en haut de la classe, avec `static`, et l’affichage suit leurs valeurs. |
| Cap Luciole, mission 6 | Un score de 100 points exactement est gardé, un score de 99 est refusé. |
| Cap Luciole, mission 7 | Seule la colonne `gagnee` désigne une victoire, quels que soient les points. |
| Escales 8 et 9, missions 7 à 9 de Cap Luciole | Un test personnel écrit avec Mockito ne compile plus : Mockito n’y est plus fourni. Réécrivez-le avec une doublure écrite à la main (chapitre 6-3), comme l’espion `DepotEspion` à l’atelier 8. |

Une mission de Cap Luciole rejoue les tests des précédentes : un écart aux
missions 6 ou 7 fait aussi échouer les missions suivantes. Une activité réussie en
retirant ou en affaiblissant un test fourni échoue aussi : les tests fournis
s’exécutent maintenant toujours, à côté de ceux du stagiaire. Le bilan l’indique,
par exemple « Vos tests : 3/3 réussis, mais un test fourni échoue. » Vous pouvez dire au stagiaire : « Votre travail
n’a pas régressé : le contrôle vérifie maintenant un cas oublié. Lisez le message
du test et comparez la valeur attendue à la valeur obtenue : l’écart montre ce
cas. »

## Construire la version Windows complète

Prévoyez un JDK 25 x64 avec `jpackage`, Git, Node.js 22 avec npm et Python 3.10+
avec PyYAML. Les outils et dépendances sont téléchargés sur le **poste de préparation**.
Les wrappers Gradle et Maven sont versionnés. Exécutez les commandes depuis la racine.
Arrêtez la procédure si l’une échoue.

```powershell
python -X utf8 scripts/sync-parcours.py --check
python -X utf8 scripts/check-lesson-snippets.py
npm --prefix courses ci
npm --prefix courses run typecheck
npm --prefix courses run build
.\moulinette\gradlew.bat -p moulinette build shadowJar :console:testGit :console:testTools :console:testE2e
python -X utf8 scripts/preparer-ateliers.py
$sortie = "jpackage/portable-" + (Get-Date -Format yyyyMMdd-HHmmss)
.\moulinette\gradlew.bat -p moulinette :gui:jpackageApp -PjpackageType=app-image "-PpackageOutput=$sortie"
$image = "moulinette/gui/build/$sortie/Piscine Java"
python -X utf8 scripts/test-image.py "$image" --require-courses --require-labs --catalogue --aventure --autonomie
python -X utf8 scripts/emballer-windows.py "$image" "moulinette/gui/build/$sortie/Piscine-Java-Windows-portable.zip"
```

`preparer-ateliers.py` vérifie les départs et les corrigés des ateliers, essaie les
deux modes de persistance et construit `moulinette/gui/build/ateliers/outils.zip`.
Il refuse un paquet sans dépendances, sans pilote H2 ou sans Mockito. Il extrait ensuite ce paquet
et rejoue sans réseau les corrigés des ateliers, du jeu, des enquêtes, des défis et
des épreuves. Le projet final y est aussi contrôlé avec un défaut de persistance
introduit volontairement, que ses tests doivent refuser. Le même script tourne sous
Windows et Linux. Évitez `clean` entre cette étape et
`jpackageApp`. L’option `--maven-zip` accepte une copie locale du ZIP Maven 3.9.9
dont l’empreinte est contrôlée par le script.

Un ancien dossier de sortie ne doit pas être réutilisé avec `jpackage`.
Le script d’emballage contrôle les fichiers indispensables, le contenu de l’archive
et son empreinte. Refaites la vérification sur le ZIP extrait en changeant `$image`.

### Vérification du navigateur

Le scénario Playwright utilise un profil temporaire. Avec Edge installé, ajoutez
ces commandes pour vérifier l’éditeur, le rapport, les cours, un affichage étroit,
le projet individuel, les deux serveurs Spring Boot et le parcours de jeu.

```powershell
$controle = Join-Path $env:TEMP ("pj-ui-" + [guid]::NewGuid())
npm install --prefix "$controle" --no-fund --no-audit playwright-core@1.58.2
$env:NODE_PATH = Join-Path $controle "node_modules"
$env:PISCINE_BROWSER = "msedge"
python -X utf8 scripts/test-image.py "$image" --require-courses --require-labs --interface --catalogue --aventure --autonomie
```

L’option `--aventure` vérifie chaque départ et chaque corrigé, les scores, la
reprise et les fanions. Avec `--interface`, le navigateur joue aussi les mini-jeux
et les versions successives du plateau, ouvre les indices, révise, exporte deux
bilans et vérifie leur comparaison dans le guide. Le script utilise un profil
temporaire. Gardez le port 8080 disponible pour ce test.

L’option `--autonomie` contrôle les neuf épreuves et les projets console et Spring Boot.
Les départs doivent échouer et les solutions réussir. Les tests vérifient les 27
prévisions, le maintien du scénario et des données, puis la détection d’une modification
après validation. Avec `--interface`, ils exercent aussi Lumi, le lexique, la conservation
du brouillon et le bilan personnel. Avec `--require-labs`, le contrôle lance aussi le
serveur du projet final et retrouve une tâche après redémarrage. Depuis les sources, `python scripts/test-autonomie.py`
teste les épreuves et introduit un défaut de persistance que le contrôle final doit refuser.

Pour mettre à jour un poste, suivez [Mettre à jour un poste](#mettre-à-jour-un-poste) :
sauvegardez d’abord le dossier de travail complet, y compris `.piscine`.

Pour une vérification séparée des 66 solutions et des mutations depuis les sources,
utilisez `python scripts/valider-solutions.py` avec `mvn` accessible ou indiquez le
chemin de l’exécutable Maven dans `MVN`. Sous Linux, vérifiez aussi la conformité
des sujets avec `bash scripts/lint-exercices.sh`.

### Assembler le kit formateur

Le kit contient le ZIP du stagiaire et son empreinte. Il y ajoute `Accueil.html`,
une visite en 22 vues avec des questions, le guide interactif, la démo autonome,
la fiche de bord A4 et les empreintes des fichiers. Les captures montrent des
réussites. Gardez le kit et remettez au stagiaire son ZIP et son fichier `.sha256`.

Après la construction Windows ci-dessus, utilisez le même dossier de sortie
et la même version des sources. ReportLab sert uniquement à préparer la fiche.

```powershell
python -m pip install reportlab==4.4.9
$dossier = "moulinette/gui/build/$sortie"
python -X utf8 scripts/kit-formateur.py "$dossier/Piscine-Java-Windows-portable.zip" "$dossier/Kit-formateur-Cap-Luciole.zip"
```

Avec Playwright configuré comme ci-dessus, ajoutez `--tester` à la commande
d’assemblage pour vérifier la visite hors connexion. Le script contrôle
l’empreinte du ZIP, le parcours et le plateau avant d’assembler les supports.
Il refuse d’écraser une archive existante. Extrayez le kit entier puis ouvrez
`Accueil.html`. La notice `LIRE-MOI.md` explique comment vérifier `SHA256SUMS.txt`.

Les versions publiées avec ce procédé proposent le kit et le ZIP séparément.
Le kit public contient les supports préparés à partir du dépôt. Conservez
les sauvegardes Git, les exports de bilan et les notes de suivi à part.

### Autres distributions

Générez le [guide du formateur](guide-formateur.md) et sa grille interactive
avec `node scripts/guide-formateur.cjs Guide-formateur.html`. Ouvrez le fichier
en local. L’onglet **Suivi individuel** permet de conserver les observations
dans un fichier JSON et de les reprendre à la séance suivante. Gardez le suivi
sur un support personnel. **Tableau de bord** lit le fichier JSON volontairement
exporté depuis **Mes résultats**. Les deux formats de fichier ont chacun leur
bouton d’ouverture. Le ZIP du stagiaire et le guide sont indépendants.

Pour un essai du jeu seul, `node scripts/demo-luciole.cjs Cap-Luciole.html`
produit la page autonome. Avec Playwright configuré, la commande
`node scripts/test-plateau.cjs Cap-Luciole.html essai` vérifie le clavier,
les boutons, les bords, la panne, les six ordres et la victoire au dernier mouvement.

Pour préparer une séance sur papier, installez ReportLab dans votre
environnement Python puis lancez `python scripts/fiche-luciole.py Fiche-de-bord.pdf`.
La fiche A4 reproduit la carte du jeu sans dévoiler de trajet. Faites tracer
une route et estimer le score avant d’ouvrir le plateau. Après la mission 4,
comparez les résultats du jeu et de la commande affichée sous **Relire mon trajet**.

Le [workflow de publication](../.github/workflows/release.yml) décrit les commandes
des installeurs et des images portables. Il publie des artefacts sur GitHub.
Pour une vérification privée, utilisez les commandes locales ci-dessus.
Après avoir publié une version, ajoutez son étiquette au manifeste des fichiers
d’origine : `python -X utf8 scripts/anciennes-versions.py <nouvelle-version>`.
Indiquez l’étiquette exactement comme sur GitHub, avec ou sans v : 1.0.0 n’en a
pas, mais une étiquette poussée pour lancer ce workflow commence par v, comme
v1.1.0. Si l’étiquette n’existe qu’avec ou sans v, le script indique la commande
corrigée ; sinon, il liste les versions publiées présentes dans le clone.
Les versions déjà recensées restent dans la liste. Enregistrez ensuite
`ateliers/versions-precedentes.json` dans un commit. Les dossiers des stagiaires
créés avec cette version recevront ainsi les corrections suivantes. Le CI refuse
un manifeste qui oublie une version publiée.

- Installeur Windows par utilisateur avec WiX. Utilisez `:gui:jpackageApp` sans
  `-PjpackageType=app-image`. `-PwixDir=...` ou `WIX_DIR` précise le répertoire WiX.
- Linux avec Git installé sur le poste. Utilisez `-PjpackageType=app-image` ou
  `-PjpackageType=deb`. L’image se lance par `Piscine Java/bin/Piscine Java`.

## Dépannage

| Symptôme | Action |
| --- | --- |
| Onglet fermé ou introuvable | Menu de l’icône de notification puis **Ouvrir Piscine Java**. |
| « Clé de session absente ou périmée » | L’adresse a été recopiée sans sa clé ou date d’un lancement précédent. Faites un clic droit sur l’icône près de l’horloge (au besoin, flèche ^), puis **Ouvrir Piscine Java**. Ne relancez pas l’application : elle tourne déjà. |
| Le cours manque | Vérifiez `app/piscine/site/docs/parcours/index.html` et reconstruisez le site avant l’image. |
| Le rendu échoue dès 1.1.1 | Vérifiez `runtime/bin/java.exe`, `runtime/bin/javac.exe` et `app/git/cmd/git.exe`. Rejouez le test sur le paquet extrait. |
| Maven ne démarre pas | Vérifiez `app/piscine/outils.zip` et la place disponible pour l’extraire dans `.piscine`. |
| Un fichier est déjà modifié dans l’éditeur externe | Gardez une copie des deux versions avant de recharger. |
| L’API ne démarre pas | Vérifiez le fichier `target/serveur.log` de l’atelier. Fermez votre serveur avant les tests. Si le port 8080 est déjà utilisé, fermez l’autre programme, par exemple une application lancée depuis un autre éditeur ou une deuxième Piscine Java. Si vous ne le trouvez pas, redémarrez l’ordinateur. |
| Données absentes à la reprise | Vérifiez le profil et l’atelier. L’étape 8 utilise la mémoire. L’étape 9 utilise `donnees/taches.mv.db`. |
| Partie du jeu absente | Sélectionnez **Cap Luciole**, mission 9. Relancez son serveur, ressaisissez le même pseudo et cliquez sur **Mes parties en cours**. Le jeu utilise `ateliers/luciole/donnees/luciole.mv.db`. |
| Bilan refusé | Dans le guide, ouvrez **Tableau de bord** pour le bilan de l’apprenant et **Suivi individuel** pour vos notes. |

Pour choisir la première activité et les critères de passage, ouvrez le
[guide d’accompagnement](guide-formateur.md).
