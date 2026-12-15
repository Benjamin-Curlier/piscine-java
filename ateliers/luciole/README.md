# Cap Luciole

Partez du port, allumez les trois phares et revenez avant la panne. La carte compte
25 cases. Les deux récifs sont en 11 et 13. Un déplacement permis coûte une unité.
Une victoire rapporte 100 points plus cinq par unité restante.

Après une première arrivée, **Les six routes** garde le meilleur score pour
chaque ordre de passage dans cet onglet. Commencez par un autre phare.
Pouvez-vous faire aussi court ? Ouvrez **Relire mon trajet** pour retrouver la
suite de caps acceptés. Après la mission 4, vous pouvez la rejouer dans le
terminal de Piscine Java. Pour une partie reprise, seuls les caps qui suivent
la reprise sont affichés.

## Construire son propre jeu

Les neuf missions utilisent **le même dossier**. Les corrections sont cumulatives.
Ouvrez **Cap Luciole** puis **Jouer en découverte** pour essayer la traversée.
Ensuite choisissez **Baptême du bateau**. Faites une prédiction et modifiez le
fichier indiqué. **Lancer les tests** vérifie aussi les missions précédentes.
Jusqu’à la mission 7, **Jouer avec mon Java** rouvre la version validée de
la fiche. Aux missions 8 et 9, utilisez **Démarrer le serveur** puis **Jouer sur mon serveur**.

| Étape | Fichier à compléter | Résultat observable |
| --- | --- | --- |
| [1](missions/1/sujet.md) | `Depart.java` | Nom du bateau et énergie initiale en console. |
| [2](missions/2/sujet.md) | `Navigation.java` | Un pas valide change la case. |
| [3](missions/3/sujet.md) | `Eclairage.java` | Un phare ne compte qu’une fois. |
| [4](missions/4/sujet.md) | `Traversee.java` | Le plateau local fait appel à votre moteur Java compilé. |
| [5](missions/5/sujet.md) | `Palmares.java` | Un record par pseudo, même en cas d’égalité. |
| [6](missions/6/sujet.md) | `Carnet.java` | Le fichier CSV conserve les victoires en console. |
| [7](missions/7/sujet.md) | `Journal.java` | Le classement ignore les traversées inachevées et perdues. |
| [8](missions/8/sujet.md) | `Capitainerie.java` | Création et déplacements par requêtes HTTP, base en mémoire. |
| [9](missions/9/sujet.md) | `Archives.java` | Reprise après redémarrage, base H2 sur disque et export du classement. |

Le mode découverte simule les règles dans le navigateur, sans sauvegarde. Aux
missions 1 à 3, `PremiersCaps` lit les valeurs du bateau, puis utilise vos
déplacements et enfin votre gestion des phares. Le plateau complète les règles
manquantes. À la mission 4, `Itineraire` rejoue les caps à partir du port avec
votre moteur complet. En mode Spring Boot, le serveur calcule le déplacement et
le score à partir de la partie enregistrée.

## Comparer les résultats

1. **Mission 5.** Dans la régate, vous êtes Nova. Vous partez avec 100 points,
   à égalité avec Noa. Lise a 110 points. Comparez les records avant et après
   une victoire. Combien de fois Nova apparaît-elle ?
2. **Mission 6.** Après une victoire, cliquez sur **Inscrire ma victoire dans le CSV**.
   Dépliez le contenu du fichier puis rouvrez le plateau et comparez les records.
   Le fichier `donnees/regate.csv` contient les victoires que vous avez inscrites.
   Les trois scores de départ sont ajoutés lors de la comparaison.
3. **Mission 7.** Cliquez sur **Lancer ma requête SQL**. La base H2 temporaire
   contient aussi deux parties sans victoire. Retrouvez ce qui change entre les
   parties, les victoires et les records. La base est recréée pour chaque essai.

Les régates, les parties en console et les parties Spring ont des données
séparées. Le même code classe les records. Les parties Spring utilisent le
pseudo de votre choix.

## Lire le journal HTTP

Aux missions 8 et 9, ouvrez **Journal HTTP** sur le plateau. Cliquez sur
une des huit dernières lignes pour comparer la requête du navigateur à la
réponse de Spring Boot. Sur la création, retrouvez l’adresse `Location`.

Après un mouvement réussi, ouvrez le dernier `PATCH` avant toute autre requête.
Si la partie continue, le bouton **Renvoyer le même coup** fait repartir
le même cap avec l’ancienne énergie. Prévoyez la réponse. Fermez la fenêtre,
cliquez sur **Relire ma partie** et repérez le `GET` qui confirme votre position.
Essayez ensuite la même flèche et cherchez ce qui change dans les données envoyées.

## Dans le terminal de Piscine Java

Utilisez `luciole 1` à `luciole 9` pour vérifier le jeu. Les commandes
`luciole enquete 1` et `luciole defi 1` vérifient les deux autres fiches de
l’escale 1. Remplacez le dernier nombre pour changer d’escale. Essayez
`luciole trajet OO` après la mission 4. La première ligne présente la case,
la réserve, les phares, la victoire, la fin de partie et le score.
Utilisez `luciole 8 demarrer` ou `luciole 9 demarrer` et
`luciole arreter` pour le serveur local.

## Depuis un terminal avec Java 25 et Maven

Sous le dossier `ateliers/luciole` de votre **espace de travail**, testez d’abord
les missions complétées. La première commande ci-dessous s’utilise après la mission 4.

```text
mvn "-Dtest=Etape1Test,Etape2Test,Etape3Test,Etape4Test" clean test
java -cp target/classes fr.piscine.luciole.ConsoleLuciole
```

Saisissez un seul cap par ligne parmi `N`, `E`, `S` et `O` puis validez. Tapez `Q`
pour quitter. Après la mission 6, ajoutez `--carnet Nova` à la commande Java
pour enregistrer vos victoires sous le pseudo Nova.

Après la mission 9, testez et construisez le serveur.

```text
mvn clean package
java -jar target/cap-luciole-1.0.0.jar
```

Ouvrez [le plateau](http://127.0.0.1:8080/). Le fichier [essai.http](essai.http)
donne des requêtes à rejouer. Les données restent dans `donnees/luciole.mv.db`.
En mission 8, ajoutez `--spring.datasource.url=jdbc:h2:mem:escale8` à la commande
de démarrage et ouvrez [la partie en mémoire](http://127.0.0.1:8080/?mode=memoire).
Arrêtez le serveur avant de lancer un autre atelier.

Choisissez un pseudo fictif. Il identifie les parties sur ce poste, sans mot de passe.
Toute personne utilisant le même serveur local peut lire les parties et les scores.
Le projet est destiné aux essais locaux et à l’apprentissage.

## Pour la personne qui accompagne

Depuis la racine des sources, exécutez `python scripts/test-luciole.py`. Dans un
répertoire temporaire, le script vérifie que chaque départ échoue pour une assertion
du bon niveau. Il essaie ensuite toutes les corrections, le programme en console,
les deux configurations de serveur, la reprise et le classement.

Pour partager le plateau seul, `node scripts/demo-luciole.cjs Cap-Luciole.html`
produit une démonstration autonome sans dépendance. Pour modifier le jeu, utilisez
la Piscine complète.
