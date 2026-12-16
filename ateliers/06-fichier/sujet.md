# Relire un fichier après une interruption

Cet atelier isole le chargement du projet 2. Le fichier UTF-8 contient une tâche par
ligne sans en-tête. Le titre n’accepte ni virgule ni saut de ligne.

```text
7,Écrire,FAITE
8,Erreur,
2,Lire,A_FAIRE
2,Copie,FAITE
```

1. Sur papier, entourez les deux lignes valides. Un numéro est utilisé une seule
   fois. La première occurrence valide est conservée. Les lignes sont numérotées à partir de 1.
2. Dans la boucle de `FichierTaches.charger`, appelez `decoder`. Si la ligne est
   incorrecte, relevez son numéro et continuez. `numeros.add(id)` renvoie `false`
   si l’identifiant existe déjà. Seules les lignes retenues participent au maximum.
3. Attendez deux tâches, les lignes 2 et 4 refusées et le prochain identifiant 8.
   Vérifiez le premier démarrage sans fichier, puis une sauvegarde et une relecture.
4. Ouvrez le **projet 2 individuel**. Reliez le menu, le service
   et le fichier. Affichez les numéros refusés et gérez les erreurs de lecture dans le menu.

**À montrer** — Redémarrez sur un autre fichier avec des numéros non consécutifs,
créez une tâche, marquez-la comme faite, quittez et recommencez. Relisez votre
historique Git. Les tests de ce dossier couvrent la lecture du fichier. Dans le projet,
cliquez sur **Vérifier mon projet** pour tester l’application complète sur une copie.
Si un contrôle échoue, lisez son nom et reproduisez le cas avec votre scénario.
