# Exemple à l’usage du formateur

Les scénarios automatiques vérifient le fonctionnement. Ce code donne un exemple de menu et de service
compatible avec le chargement de l’atelier 6. Il est absent du dossier stagiaire et de
l’image portable. Exécutez `python scripts/test-ateliers.py --only 6` depuis le dépôt
pour rejouer la démonstration dans des dossiers temporaires avec un JDK 25 et Maven.

Pour une démonstration manuelle, copiez dans un dossier de travail neuf les classes de
`06-fichier/src/main/java` puis les remplacements de `06-fichier/solution` et enfin
`exemple-formateur/src` en conservant le chemin `fr/piscine/taches`. Dans ce dossier,
`java fr/piscine/taches/Main.java` lance la lecture au clavier. Le fichier se trouve
dans `donnees/taches.csv` sous le dossier courant.

## Scénarios de relecture

- Inscrivez `7,Écrire,FAITE`, `8,Erreur,` et `2,Lire,A_FAIRE` sur trois lignes. La
  ligne 2 est signalée. La prochaine création reçoit l’identifiant 8.
- Essayez `fait abc`, `fait 999` puis `lister`. Les deux erreurs sont expliquées
  séparément. La session se poursuit.
- Utilisez `quitter` sans demander `sauver`. Après relance, la liste et les statuts
  sont conservés.
- Faites remplacer un titre par une chaîne blanche puis par un texte avec une virgule.
  La validation intervient avant l’attribution d’un numéro.

Demandez une variante, par exemple un filtre qui affiche les tâches à faire.
Laissez l’apprenant expliquer ce qu’il garde dans le service et ce qui reste dans le menu.
