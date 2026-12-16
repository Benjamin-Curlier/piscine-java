# Piscine Java · guide du stagiaire

Votre première mission est de modifier une tâche affichée à l’écran. Vous apprendrez
ensuite à la retrouver parmi plusieurs tâches, à la sauvegarder et à y accéder depuis
un navigateur. Le parcours avance à votre rythme.

## Ouvrir la version portable

Sous Windows, faites **Extraire tout** sur le ZIP. Choisissez un dossier court
autorisé sur votre poste. Ouvrez **Piscine Java** et double-cliquez sur
**Piscine Java.exe**. Laissez les dossiers `app` et `runtime` en place.
Si le formateur a installé l’application, utilisez son raccourci.

Le navigateur affiche une adresse locale commençant par `http://127.0.0.1:`.
L’adresse peut changer au prochain lancement. Avec la version Windows complète,
l’éditeur, Java, Git, les cours et les outils de vérification sont fournis.

## Premier essai

1. Dans **Mon parcours**, sélectionnez **Lire et modifier** puis **Ouvrir l’atelier**.
2. Repérez `System.out.println` dans `MesTaches.java`. Notez les quatre lignes que
   vous pensez voir puis cliquez sur **Exécuter**.
3. Remplacez `15` par `20` et modifiez le texte entre guillemets. Enregistrez avec
   `Ctrl + S`. Prévoyez le résultat et relancez avec `Ctrl + Entrée`.
4. Supprimez le point-virgule après `20` et relancez. Trouvez le nom du fichier et
   le numéro de ligne dans le premier message. Remettez le point-virgule.
5. Ajoutez le responsable sur une cinquième ligne. Prédisez le résultat et relancez. Pouvez-vous retrouver la ligne qui a produit chaque texte ?

Retrouvez le détail dans **Cours → Mon premier essai**. Les exemples et les sujets
sont disponibles hors connexion. Les ressources externes en fin de chapitre
demandent Internet.

## Avancer sans formateur

**Mon guide** est disponible dès le premier lancement. Laissez **En autonomie** sélectionné.
Lumi est un guide local. Il choisit un conseil préparé à partir de vos essais, des indices
consultés et de vos révisions. Vous pouvez aussi ouvrir une autre étape directement.

1. Ouvrez la fiche proposée. Lisez le sujet et essayez une petite modification.
2. En cas d’erreur, sélectionnez **Lumi → Comprendre l’erreur**. Si un numéro de ligne
   est reconnu, le bouton vous amène au bon endroit. Regardez aussi la ligne précédente.
3. Si vous bloquez, essayez **Je bloque** puis **M’entraîner**. Résolvez un exemple
   plus court, lisez l’explication et revenez au code. Le brouillon reste en place.
   Enregistrez avant de quitter la fiche.
4. Si nécessaire, consultez la **Correction** après un essai. Refermez-la et reproduisez
   la solution de mémoire avec d’autres valeurs. Les tests ne savent pas si vous avez copié.
5. Pour reprendre après une pause, revenez à **Mon guide**. Le bouton proposé tient
   compte du travail déjà réussi. Changer de mode conserve vos fichiers et vos résultats.

### Quand passer à la suite ?

Terminez l’atelier et les exercices proposés, prévoyez correctement deux résultats
de suite, puis passez l’épreuve. Il s’agit d’un nouveau problème à résoudre en Java.
Cliquez sur **Vérifier mon épreuve**. Vous pouvez réessayer autant que nécessaire.
Votre meilleure série reste acquise. Si vous changez le code d’une épreuve ou
d’un projet évalué, relancez le contrôle pour valider cette version.

À l’étape 6, vérifiez aussi le menu. Après l’étape 9, terminez le projet Spring Boot.
**Mon guide → Mes compétences** affiche les neuf étapes et les deux projets.
Cliquez sur une ligne pour reprendre le travail. Vous pouvez imprimer ce bilan ou
l’enregistrer en texte, sans code ni chemin de fichier. Il est indépendant des points
des exercices et des fanions de **Cap Luciole**. Le jeu reste facultatif.

## Premier exercice

Depuis l’étape 1, ouvrez **1.1.1 · Hello World**. Lisez le **Sujet**. Dans
`HelloWorld.java`, remplacez le commentaire `TODO` par l’instruction demandée.
Cliquez sur **Vérifier le groupe 1.1**. Le bouton enregistre les fichiers et crée
un rendu Git local. Il vérifie le groupe et affiche le retour pour votre exercice.
Dans **Mes résultats**, ouvrez le rapport complet.

| Retour | Que faire ? |
| --- | --- |
| À faire | Le fichier de départ est intact. Commencez par le premier commentaire `TODO`. |
| Échec | Reproduisez le premier exemple en erreur. Comparez les valeurs attendue et obtenue, y compris les espaces et les majuscules. |
| Erreur technique | Enregistrez le code, arrêtez votre serveur s’il tourne et réessayez. Vérifiez que le ZIP est entièrement extrait. Conservez le premier message si le problème persiste. |
| Tests réussis, terminez d’abord les exercices précédents | L’exercice fonctionne. Terminez les exercices précédents du même groupe et vérifiez à nouveau. |
| OK | Expliquez le résultat et essayez une autre entrée. Lisez aussi les conseils de style. |

Pour les programmes des deux premiers modules disposant d’une méthode `main`,
ouvrez **Essai libre** sous l’éditeur. Si le programme lit au clavier, saisissez vos
réponses avant de l’exécuter. Dans 1.1.3, essayez un prénom sur la première ligne et
un âge sur la seconde. L’essai affiche votre programme sans modifier votre progression.

Un conseil de présentation ne bloque pas la validation. L’application garde les
exercices déjà validés. Pour les ateliers, elle affiche le dernier essai. Les
points et les niveaux concernent le catalogue d’exercices.

## Construire votre jeu

Ouvrez **Cap Luciole** puis **Jouer en découverte**. Vous partez du port avec
vingt unités d’énergie. Passez par les phares A, B et C puis revenez au port.
Vous pouvez toucher le bord de la carte sans perdre d’énergie. Essayez plusieurs
trajets. Avec quatre unités restantes, vous gagnez 120 points.

À la première victoire, un défi facultatif apparaît. Pouvez-vous visiter les
phares dans les six ordres possibles ? Les meilleurs scores de chaque ordre
restent visibles dans cet onglet jusqu’au rechargement. **Relire mon trajet**
montre les déplacements acceptés. Après la mission 4, vous pourrez les rejouer
dans le terminal de la Piscine.

Revenez dans l’application et sélectionnez **Baptême du bateau**. Après les tests,
cliquez sur **Jouer avec mon Java**. Votre nom de bateau s’affiche en haut de la
carte. À chaque escale, votre code prend en charge une plus grande partie du jeu.

| Missions | À essayer sur le plateau |
| --- | --- |
| 1 à 3 | Changez le nom du bateau, testez les bords, puis visitez deux fois le même phare. |
| 4 | Gagnez une traversée avec votre propre moteur Java. Comparez deux trajets de longueurs différentes. |
| 5 à 7 | Classez les pilotes, inscrivez une victoire dans le fichier CSV puis vérifiez la sélection SQL. |
| 8 | Cliquez sur **Démarrer le serveur** puis **Jouer sur mon serveur**. Choisissez un pseudo fictif. Après le premier mouvement, ouvrez la première ligne du **Journal HTTP** et essayez **Renvoyer le même coup**. |
| 9 | Notez votre pseudo et votre case. Arrêtez et relancez le serveur, saisissez le même pseudo puis choisissez **Mes parties en cours**. |

Les neuf missions utilisent les mêmes fichiers et se font dans l’ordre.
Une mission vérifie aussi les précédentes. Après une modification, relancez les
tests de la mission avec laquelle vous souhaitez jouer, puis rouvrez le plateau.
Le jeu en découverte, la régate et le serveur ont des données séparées. La reprise
après redémarrage concerne les parties en cours de la mission 9.

Chaque escale propose aussi une **enquête** et un **défi final**. Dans l’enquête,
lancez les tests avant de toucher au code. Quel exemple révèle la panne ? Dans le
défi, essayez seul puis proposez une variante. Un fanion apparaît après les trois
réussites. Gardez-le même si vous essayez ensuite une modification qui échoue.

## Faire une pause ou réviser

Les **Mini-jeux** comportent quatre manches sans chronomètre. Essayez **Signaux
du phare** pour distinguer texte et nombres, **Pilote automatique** pour prévoir
une suite de pas, **La grue du port** pour manipuler une file et **Radio HTTP**
pour dialoguer avec la capitainerie. Le record de chaque jeu reste séparé des
points du catalogue.

Dans **Révisions**, commencez par le rappel du jour. Une carte ratée revient dès
la série suivante. Les réussites espacent les rappels de 1, 3, 7, 14 puis 30 jours.
Le **défi de la semaine** mélange les étapes abordées. Après les quatre questions,
ouvrez la fiche proposée. Rejouez le cas sans lire la solution et expliquez votre choix à voix haute.

## Trouver de l’aide

- **Lumi → Lexique** propose les mots de l’étape et un exemple par notion. Tapez un
  mot comme `boucle`, `JPA`, `GET` ou `404`. Effacez le champ pour retrouver la
  sélection de départ. La recherche reste dans l’onglet.
- **Sujet** décrit le travail. **Tests publics** montre des exemples. **Cours**
  ouvre les notions utiles. **Correction** permet de comparer les démarches après
  un essai. Fermez-la puis refaites une variante seul.
- **Indices** révèle jusqu’à trois conseils, un à la fois. Essayez une modification
  après chaque conseil. Vous gardez vos points.
- Le nom de fichier au-dessus du code ouvre la liste des fichiers modifiables.
  Dans les exercices 6.1, vous écrivez les tests. Dans les autres, vous modifiez
  le programme. Dans les ateliers, vous pouvez également ajouter des cas de test.
  Les tests fournis des ateliers, des missions de Cap Luciole
  et des escales s’exécutent toujours, même si vous modifiez ou supprimez leur fichier.
  Dans les ateliers et les escales, vos propres tests comptent aussi, mais les tests
  fournis doivent réussir. À Cap Luciole, seuls les fichiers de test des missions (`Etape1Test`,
  `Etape2Test`…) s’exécutent : un test ajouté dans l’un d’eux est lancé et compte,
  mais un nouveau fichier de test n’est pas lancé. Aux missions 7 à 9, ce fichier
  doit tout de même compiler.
- Gardez un seul éditeur à la fois. Si un autre éditeur a modifié un fichier,
  copiez vos changements en attente avant de recharger sa version sur le disque.
- Pour demander un indice, indiquez ce que vous attendiez, le premier résultat
  différent et la modification déjà essayée.

## Le chemin vers une API

| Étapes | Ce que vous allez construire |
| --- | --- |
| 1 et 2 | Un affichage et une règle pour classer les durées. |
| 3 et 4 | Une méthode testée puis une tâche dont le statut peut changer. |
| 5 et 6 | Un gestionnaire en mémoire, une sauvegarde CSV et un menu en console. |
| 7 | Deux requêtes sur une base de données H2 avec SQL et JDBC. |
| 8 | Une application Spring Boot qui reçoit des requêtes HTTP. |
| 9 | Une API qui conserve les données après redémarrage et filtre les tâches. |

Chacune des neuf étapes possède son atelier. Les départs des ateliers 2 à 9
contiennent des parties à compléter. Des tests qui échouent au premier lancement
vous indiquent précisément quoi travailler. Les 40 exercices guidés suivent les
six premières étapes. Le **Catalogue** en offre 26 de plus.

À l’étape 6, cliquez sur **Ouvrir le projet individuel** et choisissez `scenario.txt`
dans la liste des fichiers. Les lignes sont envoyées à votre menu comme une suite
de saisies au clavier. Modifiez le scénario puis cliquez sur **Exécuter le scénario**.
Cliquez sur **Vérifier mon projet** pour lancer quatre contrôles sur des copies,
avec des données d’essai. Ils ne remplacent ni votre scénario ni votre fichier de tâches.
Le lecteur de fichier est commun au projet et à l’atelier 6.

Aux étapes 8 et 9, utilisez **Démarrer le serveur** puis **Ouvrir le client HTTP**.
Envoyez une création puis relisez la tâche. Arrêtez le serveur avant de relancer
les tests ou d’essayer l’autre atelier. Les données de l’atelier 8 disparaissent à
l’arrêt. L’atelier 9 les garde sur disque. Utilisez des exemples fictifs.

### Livrer votre première API

Après l’atelier 9, ouvrez **Mon guide → La relève du port**. Ajoutez le calcul demandé dans
`BilanTaches.java` puis cliquez sur **Évaluer mon API**. Les tests démarrent votre API
sur une adresse locale temporaire. Ils créent des tâches, contrôlent les réponses HTTP,
les filtres et le bilan, puis redémarrent le serveur pour retrouver les données dans H2.
Si l’erreur concerne l’enregistrement ou le filtre, revenez aux classes de **l’atelier 9**.
Revenez ensuite au projet final et relancez le contrôle.

Pour essayer vous-même la route `GET /taches/bilan`, choisissez **Démarrer le serveur**
dans la fiche finale puis **Ouvrir le client HTTP**. L’exemple **Bilan du port** est
sélectionné. Utilisez des tâches fictives. Votre base de démonstration se trouve dans
`ateliers/autonomie/final/donnees`. Elle est distincte de celle de l’atelier 9 et des
données temporaires du contrôle. Redémarrez votre serveur après un changement de code.

Quand le bilan indique **Parcours terminé**, refaites la démonstration sur un exemple inédit.
Créez deux tâches du même titre, terminez-en une puis redémarrez. Quel numéro reste à faire ?
Quel test écririez-vous pour le prouver ?

## Retrouver votre travail

Cliquez sur **Mes fichiers**. Le dossier par défaut sous Windows est
`%USERPROFILE%\PiscineJava\workspace`. Vos programmes sont dans `ateliers` et dans
`exercises`, à l’intérieur des dossiers `starter`. Les résultats se trouvent dans
l’application. Enregistrez puis faites une copie du dossier de travail complet avant
de changer de poste. Conservez les fichiers cachés, en particulier le dossier
`.piscine`. Il contient l’état de votre guide (`autonomie-v1.json`) et les contrôles
des projets et des épreuves (`autonomie`). Un bilan texte ou JSON ne suffit pas pour
restaurer votre travail.

Dans **Mes résultats → Exporter le bilan**, vous pouvez créer un fichier JSON
pour le formateur. Il contient les résultats, les dates, les nombres d’essais,
les indices ouverts et les rappels. Votre code, vos pseudos, vos saisies et vos
chemins de fichiers restent sur le poste. Vous choisissez de transmettre le
fichier. Pour reprendre votre travail, gardez aussi le dossier complet.

Si vous avez fermé l’onglet, faites un clic droit sur l’icône **Piscine Java** près
de l’horloge (au besoin, cliquez d’abord sur la flèche ^), puis choisissez
**Ouvrir Piscine Java**. Passez aussi par ce menu si la page
affiche « Clé de session absente ou périmée » : une adresse recopiée à la main ne suffit pas.
Ne relancez pas l’application : elle tourne déjà.
Pour arrêter l’application, utilisez **Quitter** dans ce menu.

## Passer à une nouvelle version

1. Enregistrez vos fichiers. Fermez la Piscine avec **Quitter** dans le menu de
   l’icône **Piscine Java** près de l’horloge.
2. Copiez votre dossier de travail complet dans un endroit sûr, fichiers cachés
   compris. Sous Windows, c’est par défaut `%USERPROFILE%\PiscineJava\workspace`.
   Vérifiez que la copie contient le dossier `.piscine`.
3. Faites **Extraire tout** sur le nouveau ZIP, dans un **nouveau dossier**. Lancez
   **Piscine Java.exe** depuis ce dossier, avec votre compte habituel.

Vous retrouvez vos fichiers et vos résultats. Dans `ateliers`, les fichiers fournis
que vous n’aviez pas modifiés (sujets, tests, fichiers de départ) reçoivent leur
version corrigée. Les fichiers que vous avez modifiés ne changent pas. Rien n’est
supprimé. En général, ces remplacements sont enregistrés à part dans Git, au nom de
« Piscine Java » : ils n’apparaissent pas dans votre prochain rendu. Si des fichiers
ont été mis à jour, un bandeau en haut des pages, dès **Mon parcours**, indique leur
nombre. Lisez-le puis cliquez sur **Compris**. La fiche de chaque activité affiche toujours le sujet et les tests de
la nouvelle version.

Une activité déjà réussie peut échouer après la mise à jour. Votre travail n’a pas
régressé : le contrôle vérifie maintenant un cas oublié. Lisez le résultat du test
et comparez la valeur attendue à la valeur obtenue : l’écart montre ce cas. Corrigez
votre code puis relancez la vérification. Si vous
êtes bloqué, montrez ce message à votre formateur.

## Terminal facultatif

Le terminal intégré comprend les commandes de la formation. `help` indique les
commandes disponibles. Vous pouvez d’abord travailler uniquement avec les boutons.

| Commande | Effet |
| --- | --- |
| `atelier 1` | Exécuter votre premier programme. |
| `atelier 3` | Lancer les tests du troisième atelier. Remplacez 3 par le numéro voulu. |
| `atelier projet` | Rejouer le menu et son scénario de l’étape 6. |
| `atelier projet verifier` | Vérifier le menu sur des données temporaires. |
| `atelier epreuve 1` | Vérifier l’épreuve de l’étape choisie, de 1 à 9. |
| `atelier final` | Évaluer l’API de l’atelier 9 et le bilan des tâches après redémarrage. |
| `atelier final demarrer` | Essayer votre API complète, avec la route `GET /taches/bilan`. |
| `atelier 8 demarrer` ou `atelier 9 demarrer` | Démarrer l’API locale sur le port 8080. |
| `atelier arreter` | Arrêter l’API lancée par cette session. |
| `luciole 1` | Vérifier le bateau. Remplacez 1 par le numéro de mission voulu. |
| `luciole enquete 2` ou `luciole defi 2` | Vérifier les activités indépendantes de l’escale 2. |
| `luciole trajet OO` | Rejouer deux pas vers l’ouest après la mission 4. |
| `luciole 9 demarrer` ou `luciole arreter` | Démarrer le serveur du jeu ou arrêter le serveur en cours. |
| `submit 1.1` | Vérifier le groupe 1.1 et conserver un rendu local. |
| `profil` | Afficher les points, le niveau et les badges du catalogue. |
| `git status`, `git diff`, `git log` | Consulter les changements et l’historique. |

Si vous travaillez à partir des sources, initialisez votre espace avec le script
`piscine-bootstrap`. Le lancement depuis les sources
nécessite un JDK 25, Git et un premier téléchargement des outils. Le dossier de
travail est celui indiqué à la fin de l’initialisation.
