# Piscine Java · Cap Luciole

**[Ouvrir l’accueil du formateur](Accueil.html)** · Windows x64

L’objectif est une première contribution encadrée à une API Spring Boot. Le débutant apprend à prévoir le résultat, faire une modification, la vérifier et expliquer ce qui se passe du navigateur à la base de données. Le parcours alterne le gestionnaire de tâches et le jeu de navigation.

## Que donner au stagiaire ?

Remettez le [ZIP Windows portable](Piscine-Java-Windows-portable.zip) et son [empreinte SHA-256](Piscine-Java-Windows-portable.zip.sha256). Vous pouvez aussi imprimer la [fiche de bord A4](Fiche-de-bord.pdf) et lui donner la [démo autonome](Cap-Luciole.html). Gardez le reste du dossier pour vous. La visite dévoile des exemples de réussite.

1. Faites **Extraire tout** sur le ZIP du stagiaire vers un dossier court autorisé, par exemple `C:\Formation`. Le paquet est non signé. Si Windows le bloque, demandez au support informatique de le valider.
2. Double-cliquez sur `Piscine Java\Piscine Java.exe`. Laissez `app` et `runtime` en place. Le navigateur ouvre une adresse locale. Le menu de l’icône près de l’horloge permet de quitter l’application.
3. Dans **Mon parcours → Lire et modifier → Ouvrir l’atelier**, faites prédire les quatre lignes de `MesTaches.java`, exécuter le code et passer la durée de 15 à 20. Une réalisation que le stagiaire peut refaire seul suffit pour une première séance.
4. Si le jeu l’attire, terminez par **Cap Luciole → Baptême du bateau**. Faites choisir un nom et régler la réserve à 20. Lancez les tests puis **Jouer avec mon Java** pour retrouver son bateau. Gardez 1.1.1 pour la séance suivante.

Java 25, MinGit, Maven, les cours et les dépendances des ateliers sont inclus. Les lectures externes nécessitent Internet. Les ateliers et missions 8 et 9 utilisent le port local 8080 à tour de rôle. Arrêtez le serveur avant de lancer les tests ou de changer de serveur. Utilisez des pseudos fictifs. L’application exécute les programmes avec les droits du compte local.

## Et si le stagiaire avance seul ?

Le ZIP du stagiaire suffit. **Mon guide** est déjà en mode **En autonomie**. Lumi propose une prochaine action,
un lexique et des exercices de dépannage à partir des essais locaux. Les neuf épreuves, les deux prévisions
consécutives à chaque étape et les contrôles du menu et de l’API permettent d’avancer sans validation humaine.

**Mon guide → Mes compétences** affiche un bilan personnel imprimable. L’export JSON de **Mes résultats** reste
facultatif et distinct. Pour accompagner une séance, changez le mode dans **Mon guide**. Le travail est conservé.

## Essayer le kit

L’[accueil local](Accueil.html) propose une visite en 22 vues et un déroulé de 45 minutes modulable. La [démo navigateur](Cap-Luciole.html) permet d’essayer la traversée sans installer Java. Les six ordres de passage servent de défi facultatif dans l’onglet en cours. Un rechargement efface ces marques. La version complète utilise progressivement le code écrit par le stagiaire.

Pour essayer l’application complète dans votre propre profil de test, ouvrez une **nouvelle fenêtre PowerShell dans le dossier décompressé du stagiaire**. Exécutez ces deux lignes. Après votre essai, quittez le programme par son icône puis fermez la fenêtre PowerShell.

```powershell
$env:PISCINE_HOME = Join-Path $env:TEMP ("piscine-demo-" + [guid]::NewGuid())
& ".\Piscine Java\Piscine Java.exe"
```

Le poste du stagiaire conserve le travail dans `%USERPROFILE%\PiscineJava\workspace` par défaut. **Mes fichiers** indique le dossier réel. Avant une mise à jour, fermez le programme et copiez le dossier de travail. Extrayez la nouvelle version du logiciel à part.

## Comment avancer au fil des séances ?

| Étapes | Ce que le stagiaire construit | Démonstration à demander |
| --- | --- | --- |
| 1 à 3 | Les valeurs de départ, les mouvements, les phares | Un phare déjà visité reste allumé. |
| 4 | Le moteur de jeu en Java | Rejouer la commande de **Relire mon trajet** dans le terminal. |
| 5 à 7 | Classement, fichier CSV, requête SQL | Expliquer pourquoi le nombre de pilotes diffère du nombre de parties. |
| 8 | L’API Spring Boot | Renvoyer le même coup dans le journal HTTP, expliquer le refus 409 puis relire l’état. |
| 9 | Reprise des parties via JPA et H2 sur disque | Redémarrer, reprendre une partie inachevée avec le même pseudo, puis exporter le classement. |

Les neuf missions utilisent le même projet. Les neuf enquêtes de débogage et les neuf défis sont indépendants. Une escale réussie rapporte un fanion. Servez-vous des quatre mini-jeux pour retravailler une notion. Les 103 fiches disposent chacune de trois indices. Les révisions proposent quatre cartes à la fois, puis une démonstration au clavier pour le défi de la semaine.

Dans le [guide du formateur](Guide-formateur.html), ouvrez **Tableau de bord → Voir un exemple fictif**. Le stagiaire peut ensuite vous remettre un export produit par **Mes résultats → Exporter le bilan**. Le guide lit ce fichier localement et le compare, si vous le souhaitez, au bilan précédent du même stagiaire. Aucun envoi automatique. Le fichier ne contient ni nom, ni code source, ni chemin de travail. Il reste personnel. Conservez-le dans un dossier adapté.

**Suivi individuel** sert à noter ce que le stagiaire a démontré. Enregistrez ces notes dans un fichier JSON distinct avant de fermer l’onglet. Rouvrez ce fichier à la séance suivante. Gardez les observations et les bilans hors du dossier que vous distribuez.

## Vérifier les fichiers

Après extraction du kit, ouvrez PowerShell dans le dossier contenant `Accueil.html`.
Cette commande compare les fichiers aux empreintes fournies. Si une vérification
échoue, récupérez une nouvelle copie du kit auprès du formateur.

```powershell
Get-Content -LiteralPath ./SHA256SUMS.txt | ForEach-Object {
    $attendu, $fichier = $_ -split '  ', 2
    $mesure = Get-FileHash -LiteralPath $fichier -Algorithm SHA256 -ErrorAction Stop
    if ($mesure.Hash -ne $attendu) { throw "Copie à vérifier pour $fichier" }
}
```

Le ZIP du stagiaire a sa propre empreinte dans le fichier `.zip.sha256` à remettre avec lui.
Une empreinte vérifie la copie. Pour la provenance, utilisez une distribution de confiance.
Le kit contient les supports de séance. Les sources et l’historique sont sur
[GitHub](https://github.com/Benjamin-Curlier/piscine-java).
