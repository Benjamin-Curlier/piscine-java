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
5. Ajoutez le responsable sur une cinquième ligne. Montrez votre travail au formateur.

Retrouvez le détail dans **Cours → Mon premier essai**. Les exemples et les sujets
sont disponibles hors connexion. Les ressources externes en fin de chapitre
demandent Internet.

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
| Erreur technique | Gardez le message et montrez-le au formateur. |
| Tests réussis, terminez d’abord les exercices précédents | L’exercice fonctionne. Terminez les exercices précédents du même groupe et vérifiez à nouveau. |
| OK | Expliquez le résultat et essayez une autre entrée. Lisez aussi les conseils de style. |

Pour les programmes des deux premiers modules disposant d’une méthode `main`,
ouvrez **Essai libre** sous l’éditeur. Si le programme lit au clavier, saisissez vos
réponses avant de l’exécuter. Dans 1.1.3, essayez un prénom sur la première ligne et
un âge sur la seconde. L’essai affiche votre programme sans modifier votre progression.

Un conseil de présentation ne bloque pas la validation. L’application garde les
exercices déjà validés. Pour les ateliers, elle affiche le dernier essai. Les
points et les niveaux concernent le catalogue d’exercices.

## Trouver de l’aide

- **Sujet** décrit le travail. **Tests publics** montre des exemples. **Cours**
  ouvre les notions utiles. **Correction** permet de comparer les démarches après
  un essai. Fermez-la puis refaites une variante seul.
- Le nom de fichier au-dessus du code ouvre la liste des fichiers modifiables.
  Dans les exercices 6.1, vous écrivez les tests. Dans les autres, vous modifiez
  le programme. Dans les ateliers, vous pouvez également ajouter des cas de test.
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
Le formateur vérifie le projet avec vous. Le lecteur de fichier est commun à ce
projet et à l’atelier 6.

Aux étapes 8 et 9, utilisez **Démarrer le serveur** puis **Ouvrir le client HTTP**.
Envoyez une création puis relisez la tâche. Arrêtez le serveur avant de relancer
les tests ou d’essayer l’autre atelier. Les données de l’atelier 8 disparaissent à
l’arrêt. L’atelier 9 les garde sur disque. Utilisez des exemples fictifs.

## Retrouver votre travail

Cliquez sur **Mes fichiers**. Le dossier par défaut sous Windows est
`%USERPROFILE%\PiscineJava\workspace`. Vos programmes sont dans `ateliers` et dans
`exercises`, à l’intérieur des dossiers `starter`. Les résultats se trouvent dans
l’application. Enregistrez puis faites une copie du dossier de travail complet avant
de changer de poste.

Si vous avez fermé l’onglet, ouvrez le menu de l’icône **Piscine Java** près de
l’horloge puis cliquez sur **Ouvrir Piscine Java**. Pour arrêter l’application,
utilisez **Quitter** dans ce menu.

## Terminal facultatif

Le terminal intégré comprend les commandes de la formation. `help` indique les
commandes disponibles. Vous pouvez d’abord travailler uniquement avec les boutons.

| Commande | Effet |
| --- | --- |
| `atelier 1` | Exécuter votre premier programme. |
| `atelier 3` | Lancer les tests du troisième atelier. Remplacez 3 par le numéro voulu. |
| `atelier projet` | Rejouer le menu et son scénario de l’étape 6. |
| `atelier 8 demarrer` ou `atelier 9 demarrer` | Démarrer l’API locale sur le port 8080. |
| `atelier arreter` | Arrêter l’API lancée par cette session. |
| `submit 1.1` | Vérifier le groupe 1.1 et conserver un rendu local. |
| `profil` | Afficher les points, le niveau et les badges du catalogue. |
| `git status`, `git diff`, `git log` | Consulter les changements et l’historique. |

Si votre formateur vous a donné les sources du dépôt, demandez-lui un espace
initialisé avec le script `piscine-bootstrap`. Le lancement depuis les sources
nécessite un JDK 25, Git et un premier téléchargement des outils. Le dossier de
travail est celui indiqué à la fin de l’initialisation.
