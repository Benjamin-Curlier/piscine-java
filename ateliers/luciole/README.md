# Cap Luciole

Partez du port, allumez les trois phares et revenez avant la panne. La carte compte
25 cases. Les deux récifs sont en 11 et 13. Un déplacement permis coûte une unité.
Une victoire rapporte 100 points plus cinq par unité restante.

## Construire son propre jeu

Les neuf missions utilisent **le même dossier**. Les corrections sont cumulatives.
Commencez par le sujet de la première mission dans le dossier du stagiaire.
Le bouton pour tester une mission vérifie également les précédentes.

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

Le mode découverte simule les règles dans le navigateur, sans sauvegarde. Dans
le mode Java, le plateau appelle le programme `ConsoleLuciole` et rejoue les caps
à partir du port. En mode Spring Boot, seul le serveur calcule le déplacement et
le score, puis renvoie l’état. Le carnet CSV de la console et les parties Spring
sont indépendants. La même méthode produit les exports dans les deux cas.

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
