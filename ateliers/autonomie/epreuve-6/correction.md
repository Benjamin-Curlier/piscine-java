## Attraper la bonne erreur au bon endroit

Placez le `try` à l’intérieur de la boucle. `Integer.parseInt` peut lever `NumberFormatException` pour une ligne.
Si `Files.readAllLines` échoue, aucune lecture n’est possible. Le code appelant doit en être informé.
Avec une somme égale à zéro, comment distingueriez-vous une liste vide d’un fichier absent ?
