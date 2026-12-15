# Accompagner un débutant jusqu’à Spring Boot

## Le résultat à viser

Confiez au stagiaire un petit changement sur une API de tâches. Il doit pouvoir partir
d’une demande, écrire un test qui échoue pour la bonne raison, faire passer ce test
et montrer le résultat après redémarrage. Demandez-lui ensuite de suivre une requête
du navigateur à la base de données.

Cette cible correspond à une première contribution encadrée. L’exploitation en
production, l’authentification, les migrations de schéma et les systèmes distribués
demandent une formation complémentaire.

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

## Relire le projet individuel

Le bouton **Ouvrir le projet individuel** à l’étape 6 réunit le menu et les classes
du stagiaire. `scenario.txt` remplace la saisie au clavier pour assurer des essais
reproductibles. Un lancement réussi indique que le programme s’est terminé.
La démonstration reste indispensable.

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
