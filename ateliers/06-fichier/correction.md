# Traiter les erreurs au bon endroit

Le bloc `try` entoure le décodage d’une seule ligne. `NumberFormatException`
et les erreurs de `Statut.valueOf` sont des `IllegalArgumentException`.
Après le `catch`, la boucle continue. Une erreur de lecture du fichier entier
reste une `IOException` à traiter dans le menu. `maximum + 1` permet de reprendre
la numérotation même si les lignes sont dans le désordre.

Gardez le fichier d’origine pour la démonstration. Expliquez ce que deviennent
les lignes ignorées à la prochaine sauvegarde et proposez une copie de sauvegarde
avant toute réécriture du fichier. Le code fourni retire aussi la marque invisible
(BOM) qu’Excel ou le Bloc-notes placent parfois au début du fichier. Sans ce
retrait, la première tâche serait refusée puis effacée à la sauvegarde suivante.
