---
id: lancer-la-piscine
sidebar_position: 1.25
title: Ouvrir et retrouver mon travail
slug: /lancer-la-piscine
---

# Ouvrir et retrouver mon travail

## Avec la version portable Windows

1. Sur le ZIP de la Piscine, choisissez **Extraire tout**. Sélectionnez un chemin
   court et accessible, par exemple `C:\Formation`.
2. Dans le dossier extrait **Piscine Java**, lancez **Piscine Java.exe**. Gardez les
   dossiers `app` et `runtime` à côté du programme.
3. Votre navigateur ouvre l’application sur une adresse locale qui commence par
   `http://127.0.0.1:`. Ce nombre désigne votre propre ordinateur. Gardez l’application
   ouverte le temps de travailler.
4. [Faites votre premier essai](demarrage-rapide.md). L’éditeur, Java et les outils
   de vérification sont inclus dans cette version.

## Revenir après une pause

**Enregistrer** ou `Ctrl + S` écrit vos changements sur le disque. Chaque exécution
enregistre aussi les modifications en cours. **Mes fichiers** ouvre votre dossier
de travail. Par défaut, sous Windows, vous pouvez également saisir
`%USERPROFILE%\PiscineJava\workspace` dans la barre d’adresse de l’Explorateur.

- `ateliers` contient le code des neuf étapes, le jeu dans `luciole` et les enquêtes et défis dans `escales`.
- `exercises` contient les exercices. Cherchez leur numéro puis le dossier `starter`.
- **Mon guide** propose la prochaine action. Retrouvez vos épreuves dans `ateliers/autonomie`.
  **Mes compétences** permet d’enregistrer un bilan personnel ou de l’imprimer.
- **Mes résultats** regroupe les rapports et les fanions des escales. **Exporter le bilan**
  prépare un fichier de progression à remettre au formateur si vous le souhaitez.

Vous avez fermé l’onglet ? Dans la zone de notification près de l’horloge, faites un
clic droit sur l’icône **Piscine Java** puis choisissez **Ouvrir Piscine Java**. L’adresse
peut changer à chaque lancement. Pour fermer l’application, utilisez **Quitter** dans le même
menu. Aux étapes 8 et 9, utilisez d’abord **Arrêter le serveur**.

## Si quelque chose ne fonctionne pas

| Symptôme | Premier geste |
| --- | --- |
| L’application ne s’ouvre pas | Vérifiez l’extraction complète du ZIP et la zone de notification. Demandez de l’aide si le poste bloque le lancement. |
| La page affiche « Clé de session absente ou périmée » | L’adresse a été recopiée à la main ou date d’un lancement précédent. Près de l’horloge, faites un clic droit sur l’icône **Piscine Java** (au besoin, cliquez d’abord sur la flèche ^), puis choisissez **Ouvrir Piscine Java**. Ne relancez pas l’application : elle tourne déjà. |
| Le fichier a changé dans un autre éditeur | Copiez votre version en attente avant de recharger le fichier du disque. Choisissez ensuite un seul éditeur. |
| Le bouton de vérification semble lent | Laissez la première préparation de Maven se terminer. Elle décompresse les outils localement. |
| Un test échoue dès l’ouverture d’un atelier | Lisez le nom du test et la valeur attendue. Les ateliers 2 à 9 contiennent volontairement une partie à compléter. |
| Je bloque sur une mission | Ouvrez **Indices**. Testez le premier conseil sur un exemple avant de lire la suite. |
| Mon bateau n’a pas changé | Validez de nouveau la mission concernée. Rouvrez **Jouer avec mon Java** depuis cette fiche. |
| Je ne retrouve pas ma partie | La reprise correspond à la mission 9. Démarrez son serveur et utilisez le même pseudo, majuscules comprises. |
| « Le port 8080 est déjà utilisé par un autre programme » | La Piscine a déjà arrêté son propre serveur. Fermez l’autre programme, par exemple une application lancée depuis un autre éditeur ou une deuxième Piscine Java. Si vous ne le trouvez pas, redémarrez l’ordinateur, puis relancez le serveur. |

Pour travailler avec un éditeur externe ou depuis le terminal système, consultez
[Installer Java et comprendre la compilation](module-1-fondamentaux/1-1-installer-java.md).
Le terminal intégré comprend les commandes de la formation, par exemple `help`, `atelier 1`
et `submit 1.1`.
