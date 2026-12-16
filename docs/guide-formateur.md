# Accompagner un débutant jusqu’à Spring Boot

## Le résultat à viser

Confiez au stagiaire un petit changement sur une API de tâches. Il doit pouvoir partir
d’une demande, écrire un test qui échoue pour la bonne raison, faire passer ce test
et montrer le résultat après redémarrage. Demandez-lui ensuite de suivre une requête
du navigateur à la base de données.

Cette cible correspond à une première contribution encadrée. L’exploitation en
production, l’authentification, les migrations de schéma et les systèmes distribués
demandent une formation complémentaire.

## Laisser le stagiaire avancer seul

Le ZIP du stagiaire contient **Mon guide**. Le mode **En autonomie** est actif par
défaut. Lumi conseille un essai d’après les résultats, les indices et les révisions.
Son aide repose sur des règles locales. Le stagiaire peut ouvrir **Comprendre
l’erreur**, retrouver une ligne ou résoudre un exemple court avant de revenir au code.

Une étape rassemble l’atelier, les exercices guidés éventuels, deux prévisions
justes de suite et une épreuve. Le menu de l’étape 6 et l’API finale sont évalués
sur des copies. Les tests de **La relève du port** réutilisent l’atelier 9. Ils
redémarrent le serveur et vérifient les données H2 par HTTP. Pour une démonstration,
démarrez le serveur depuis la fiche finale puis choisissez **Bilan du port** dans
le client HTTP. Les tâches de cet essai sont conservées séparément.

**Mon guide → Mes compétences** donne un bilan imprimable ou enregistrable en texte.
Une source modifiée après un contrôle est signalée. Le stagiaire décide de montrer
ce bilan. Le fichier JSON de **Mes résultats** conserve son format pour le tableau
de bord et reste indépendant du bilan personnel.

Pour reprendre en binôme, sélectionnez **Avec formateur** dans **Mon guide**.
L’avancement courant suit alors les ateliers et les exercices. Les épreuves restent
accessibles et les travaux sont conservés. Une réussite automatique décrit les
cas vérifiés. Pour juger de la compréhension, choisissez une variante inédite.

## Préparer le poste

- Remettez la [version portable complète](deploiement-instructeur.md) et le
  [guide du stagiaire](piscine-stagiaire.md). Les exercices et les ateliers s’exécutent
  avec les droits du compte local. Travaillez avec des exemples fictifs.
- Ouvrez la version extraite dans un **profil de démonstration distinct**. Exécutez
  l’atelier 1. Lancez l’atelier 3 et vérifiez que deux tests sur trois passent au départ.
  À l’atelier 8, ouvrez le serveur puis le client HTTP et arrêtez le serveur.
- Sur le compte du stagiaire, conservez le dossier de travail d’une séance à l’autre.
  Le bouton **Mes fichiers** indique son emplacement. Faites une copie avant une
  mise à jour ou un changement de poste.
- Gardez un carnet avec une ligne par étape. Notez un exemple observé et ce que le
  stagiaire pourra refaire seul. La [grille de relecture](grille-evaluation.md)
  détaille les critères humains du catalogue.
- Essayez **Cap Luciole → Jouer en découverte**. Pour votre propre essai, le
  trajet `OONN NNEE EESS SSOO` fait le tour des trois phares en seize coups.
  Gardez-le en réserve. Demandez d’abord au stagiaire de proposer une route sur
  une grille de cinq cases de côté. La fiche de bord A4 peut servir de support.
  Faites estimer l’énergie et le score avant d’ouvrir **Relire mon trajet**.
  Après la mission 4, faites rejouer les caps dans le terminal. En cas de
  victoire, proposez un autre ordre de phares parmi **Les six routes**.

### Lire le bilan avec le stagiaire

Dans l’application, le stagiaire ouvre **Mes résultats → Exporter le bilan**.
Il choisit de vous remettre le fichier `Bilan-Piscine-…json`. Le guide HTML
autonome l’ouvre dans **Tableau de bord**. Pour une première visite, choisissez
**Voir un exemple fictif**. Pour les séances suivantes, ouvrez le bilan le plus
récent puis **Comparer à un bilan précédent**. Les fichiers ne portent aucun nom
d’apprenant. Vérifiez avec lui qu’ils concernent bien le même dossier de travail.

1. Relevez une réussite et demandez ce qui a changé dans le programme.
2. Ouvrez la ligne de l’étape. Choisissez un seul exemple à reprendre. Une
   enquête commence volontairement par un échec. Un nombre élevé d’essais peut
   traduire une bonne démarche de recherche.
3. Faites expliquer le dernier indice utile. Changez une donnée puis fermez le
   corrigé. **Noter mon observation** ouvre l’étape dans **Suivi individuel**.
   Décrivez ce que le stagiaire a refait seul puis enregistrez votre suivi.

Le tableau décrit la situation à la date du bilan. Le guide n’additionne pas les
deux fichiers. Il compare les totaux. Les nombres d’indices et les scores des
mini-jeux n’attribuent aucune note. Le suivi du formateur est un fichier séparé.
Conservez uniquement les observations utiles dans un dossier personnel.

## Première séance · 45 minutes modulables

Laissez le clavier au stagiaire. Un premier essai réussi suffit si la mise en route
prend du temps. Le point de départ se trouve dans **Mon parcours → Lire et modifier**.

| Repère | Ce que fait le stagiaire | Question à lui poser |
| --- | --- | --- |
| 0 à 5 min | Il lit `MesTaches.java` et écrit les quatre lignes attendues. | « Où le programme trouve-t-il son titre ? » |
| 5 à 15 min | Il exécute, change le titre et passe de 15 à 20, puis enregistre et rejoue. | « Quelles lignes resteront identiques ? » |
| 15 à 25 min | Il enlève un point-virgule, retrouve le fichier et la ligne 4, puis répare. | « Quel est le premier indice utile dans le message ? » |
| 25 à 35 min | Il affiche le responsable sur une cinquième ligne. | « Comment changer le nom sans modifier la ligne d’affichage ? » |
| 35 à 45 min | Il ouvre 1.1.1, lit le sujet, complète le code et vérifie le groupe 1.1. | « Pourquoi les deux autres exercices sont-ils encore à faire ? » |

Au prochain rendez-vous, faites rouvrir le dossier et afficher une autre durée sans
la fiche. Si le stagiaire sait modifier une ligne, mais ne peut pas prévoir l’effet,
faites-lui suivre au doigt chaque nom de variable de sa définition à l’affichage.

### Si le jeu l’attire dès le départ

Remplacez les dix dernières minutes par **Cap Luciole → Baptême du bateau**.
Laissez-le choisir un nom et régler la réserve. Avant de cliquer sur **Essayer
mon programme**, demandez les trois lignes attendues. Lancez les tests puis
**Jouer avec mon Java**. Faites-lui retrouver le nom sur la carte. Gardez
l’exercice 1.1.1 pour la séance suivante. Si la mise en route a pris du temps,
terminez sur le premier changement visible.

## Déroulement des séances suivantes

1. **Rappel.** Demandez une modification de la séance précédente sur un exemple inédit.
2. **Prédiction.** Avant chaque exécution, demandez une sortie concrète ou le résultat
   attendu d’un test.
3. **Essai.** Laissez le stagiaire modifier une seule chose. Relisez avec lui le premier
   écart entre résultat obtenu et résultat attendu.
4. **Transfert.** Changez la donnée ou une règle. Fermez le corrigé et faites refaire le
   raisonnement. Consignez ce qui a été fait avec ou sans indice.

Dans les premiers exercices, ouvrez **Essai libre** sous le code. Laissez le
stagiaire choisir les données. Pour 1.1.3, essayez un prénom composé sur la première
ligne et un âge sur la suivante. Demandez pourquoi une lecture limitée au premier
mot poserait problème. L’essai donne la sortie du programme avant le rendu.

Les neuf étapes peuvent prendre plusieurs séances chacune. Utilisez les 40 exercices
du [parcours](../courses/docs/parcours.md) comme entraînement. Le
[catalogue](catalogue.md) contient 26 compléments. Gardez les questions de variante
pour un moment où le stagiaire ne voit plus la réponse. Les chapitres sont consultables
à la demande.

### Choisir une activité courte

| Si vous observez… | Proposez… | Question de reprise |
| --- | --- | --- |
| Il hésite entre un nombre et du texte. | Mini-jeux → Signaux du phare | « Que changent les guillemets ? » |
| Il exécute sans prévoir les mouvements. | Mini-jeux → Pilote automatique | « Où sera le bateau au deuxième pas ? » |
| Il confond le premier et le dernier élément. | Mini-jeux → La grue du port | « Quelle caisse sort si je change le côté du retrait ? » |
| Il choisit le bon verbe HTTP mais hésite sur le statut. | Mini-jeux → Radio HTTP | « Qu’est-ce qui changerait avec un numéro absent ? » |
| Il suit le corrigé ligne à ligne. | Une enquête du même niveau | « Quel cas prouve la panne avant ta modification ? » |
| Il termine un exercice rapidement. | Un défi de fin d’escale | « Quel nouvel exemple pourrait mettre ta solution en défaut ? » |

Un mini-jeu comporte quatre manches sans chronomètre. Laissez le temps de
commenter une erreur. Les trois conseils de **Indices** s’ouvrent à la demande.
Encouragez un essai entre deux indices. Les fanions récompensent les trois
activités d’une escale. Les enquêtes et les défis restent indépendants du jeu.

### Installer une habitude de révision

Au début d’une séance, ouvrez **Révisions** et faites quatre prédictions. Une
carte ratée redevient prioritaire. Une réussite propose un rappel après 1, 3,
7, 14 puis 30 jours. Rejouer avant la date ne repousse pas le rappel. Les dates
sont lues à l’ouverture de la série. Aucun message n’est envoyé.

Avant le point de fin de semaine, réservez dix minutes au **Défi de la semaine**.
Les questions mélangent l’étape la plus avancée abordée et les plus anciennes,
lorsque le stagiaire en a déjà essayé plusieurs. Après les quatre réponses, faites
réaliser la démonstration proposée. Si le temps manque, la consigne est aussi
accessible directement dans Révisions.

## Neuf démonstrations pour décider de la suite

| Étape | Démonstration attendue | Si le stagiaire hésite |
| --- | --- | --- |
| 1 · Lire et modifier | Il prévoit l’affichage, modifie une valeur et répare une erreur à partir du diagnostic. | Faites comparer `println("titre")` et `println(titre)`. |
| 2 · Conditions | Il explique les résultats pour 0, 15 et 16 et la fin de la boucle. Passez le seuil à 20. | Faites remplir un tableau de valeurs. Reprenez 1.2.3 puis 1.3.1. |
| 3 · Méthodes et tests | Il ajoute un test pour un titre entouré d’espaces et sait distinguer texte vide et texte blanc. | Relisez le cas des trois espaces, comparez `isEmpty` et `isBlank` puis choisissez un autre exemple. |
| 4 · Objet | L’ancienne tâche reste inchangée. La nouvelle possède le même numéro et un statut différent. | Faites dessiner les deux versions de l’objet et reprenez le record de 3.4.1. |
| 5 · Service | Il termine la seconde de deux tâches homonymes, puis recherche un numéro absent. | Représentez la collection avec deux cartes. Quelle propriété sert de clé ? |
| 6 · Fichier et projet | L’application retrouve les tâches 7 et 2, indique la mauvaise ligne et attribue le numéro 8. | Isolez d’abord la lecture CSV, puis le service, enfin la boucle du menu. |
| 7 · SQL et JDBC | Il affiche une ligne avec un titre contenant une apostrophe et explique pourquoi une mise à jour concerne zéro ligne. | Écrivez le résultat attendu sur papier, puis repérez chaque paramètre du `PreparedStatement`. |
| 8 · HTTP et Spring | Il crée, relit, termine une tâche et distingue les codes 201, 200, 400 et 404. | Demandez de relier une requête du client à une méthode du contrôleur puis à un test MockMvc. |
| 9 · JPA et évolution | Il écrit un cas avant de modifier le filtre, redémarre le serveur et retrouve les mêmes données. | Vérifiez le dossier de lancement, le test concerné, l’entité et la transaction, dans cet ordre. |

Trois observations méritent de ralentir. Si la boucle reste une recette à copier,
reprenez l’étape 2 avant les collections. Si la règle de gestion dépend du clavier,
séparez le menu et le service avant Spring. Si la disparition des données après
redémarrage surprend encore, comparez les ateliers 8 et 9 sur le même scénario.

### Faire la démonstration avec Cap Luciole

Les missions se suivent dans un seul projet. Le jeu est aussi un moyen
d’observer le transfert des acquis du gestionnaire de tâches.

| Missions | Ce qui devient visible | Question à poser |
| --- | --- | --- |
| 1 à 3 | Son nom de bateau, ses déplacements puis ses phares sur le plateau. | « Que fait déjà ton Java et que fait encore le navigateur ? » |
| 4 | Il gagne en pilotant son moteur. Un mouvement refusé ne coûte rien. | « Que se passe-t-il si le dernier coup ramène au port avec zéro énergie ? » |
| 5 | Le record de Nova peut apparaître une seule fois après plusieurs victoires. | « Comment trier deux joueurs à égalité ? » |
| 6 | Une victoire inscrite dans le CSV est encore visible à la réouverture. | « Quelle différence entre le nombre de lignes et le nombre de pilotes ? » |
| 7 | Sa requête H2 écarte les deux parties sans victoire du jeu d’essai. | « Que fait la requête avant que Java classe les résultats ? » |
| 8 | Le journal montre la création et les mouvements. Après arrêt, la partie disparaît. | « Qui doit vérifier la réserve envoyée par le navigateur ? » |
| 9 | Avec un pseudo fictif, il retrouve une traversée après redémarrage. | « Comment écarter une partie finie et celle d’un autre pilote ? » |

La partie de découverte simule le jeu complet. Jusqu’à la mission 3, le
navigateur complète les règles manquantes. À la mission 4 toutes les règles
de déplacement et de victoire viennent de son programme. Les trois scores de
départ de la régate servent à vérifier les égalités sur un exemple connu.
Le serveur démarre ensuite avec ses propres données.

### Expérience à deux en mission 8

Le stagiaire crée une partie et avance au nord. Chacun prédit sur papier ce
qui se passerait si le même message arrivait deux fois. Dans **Journal HTTP**,
faites ouvrir la dernière ligne `PATCH` et choisir **Renvoyer le même coup**.
Le serveur répond `409`. **Relire ma partie** confirme la case 17 et 19 unités.
Faites comparer la valeur de `energie` envoyée par le doublon à celle qu’envoie
un nouvel appui sur la flèche nord. Ce dernier doit atteindre la case 12.

La case à l’est est un récif. Avant d’essayer, demandez si le refus aura la
même cause. Le statut `422` distingue l’obstacle d’un état périmé. Pour conclure,
faites montrer dans `ServiceJeu.avancer` la condition qui produit chaque statut.

## Relire le projet individuel

Le bouton **Ouvrir le projet individuel** à l’étape 6 réunit le menu et les classes
du stagiaire. `scenario.txt` remplace la saisie au clavier pour assurer des essais
reproductibles. Un lancement réussi indique que le programme s’est terminé.
**Vérifier mon projet** teste séparément quatre situations de création, de sauvegarde
et de relecture, y compris les lignes incorrectes et les numéros manquants.
Pour observer la démarche, ajoutez une courte démonstration.

- Faites créer deux tâches identiques. Terminez seulement la seconde et tapez
  `quitter` sans demander `sauver`. Rejouez `lister` et `quitter`.
- Demandez de lire une copie d’un CSV contenant `7,Écrire,FAITE` puis `8,Erreur,`
  puis `2,Lire,A_FAIRE`. La deuxième ligne doit être signalée. Le prochain numéro
  reste 8. Une erreur de lecture du fichier entier doit préserver l’original.
- Essayez `fait abc` puis `fait 999` et terminez par `lister`. Vérifiez que le
  menu continue. Demandez une consigne de lancement dans `README.md`.
- Relisez une petite modification et demandez un second passage après votre
  remarque. Pour la variante individuelle du [sujet](../exercises/projets-binome/projet-2-persistance/sujet.md),
  les trois points de collaboration portent sur l’historique, la prise en compte du
  retour et les consignes de lancement. Un [exemple formateur](../ateliers/06-fichier/exemple-formateur/README.md)
  propose un point de comparaison.

## Entretien de fin · une modification à livrer

**Demande.** « Quand je consulte mes tâches terminées, je veux pouvoir distinguer
une liste vide d’un statut que l’application ne connaît pas. »

1. Faites expliquer le contrat avant d’ouvrir le code. Une liste sans résultat est
   valide et renvoie `200` avec `[]`. Un statut inconnu donne `400`. Un numéro
   absent donne `404`.
2. Faites ajouter un test où une seule tâche reste à faire et où le filtre demande
   les tâches terminées. Observez le premier échec avant la correction. Si le filtre
   existe déjà, demandez de partir d’un cas oublié ou d’une nouvelle règle.
3. Demandez de créer deux tâches, terminer la seconde, relire la liste avec et sans
   filtre puis redémarrer l’atelier 9. Les numéros et les statuts doivent être
   conservés. Réexécutez les tests avec le serveur arrêté.
4. Demandez une trace courte. La personne montre la requête, le test, le contrôleur,
   la règle du service et l’écriture en base. Elle résume la modification et une limite
   dans un message de commit local.

**Variante inédite.** Demandez une recherche de tâches par début de titre, sans
distinction de majuscules. Définissez ensemble le traitement d’une valeur vide et
le cumul avec le filtre de statut. Le stagiaire écrit d’abord deux tests. Le client
intégré ne propose que le paramètre `statut`. Utilisez MockMvc et la barre d’adresse
du navigateur pour le nouveau paramètre.

## Décider du niveau d’accompagnement

| Observation | Décision proposée |
| --- | --- |
| Le stagiaire reproduit la correction mais ne peut pas expliquer une ligne. | Revenir à un exemple plus court avec une entrée différente. |
| Il termine avec un indice ciblé et explique ensuite l’erreur. | Programmer un nouvel essai autonome au début de la prochaine séance. |
| Il réussit une variante inédite, justifie ses choix et vérifie les cas limites. | Passer à la suite et consigner la preuve. À la dernière étape, proposer une petite modification relue en équipe. |

Les points et les tests verts renseignent sur l’exécution. La décision pédagogique
repose sur ce que le stagiaire peut prévoir, expliquer et modifier seul.
