# Une requête par intention

La lecture renvoie plusieurs lignes. `while (lignes.next())` avance jusqu’à la fin du
résultat et `lire(lignes)` reconstruit un objet à chaque passage.

```sql
SELECT id, titre, statut FROM tache WHERE statut = ? ORDER BY id;
UPDATE tache SET statut = ? WHERE id = ?;
```

Sans `ORDER BY`, la base rend les lignes dans l’ordre qui l’arrange. Le test ajoute un
index sur les titres pour le montrer. Une requête sans tri renvoie alors `Appeler Zoé`
en premier, alors que cette tâche a été créée en dernier.

Pour la seconde requête, le premier paramètre reçoit `FAITE` et le second reçoit
le numéro. Le pilote gère les valeurs séparément du texte SQL. Le titre
`Lire l'article` se conserve ainsi avec son apostrophe. Si le numéro manque,
la base renvoie le compteur zéro. Dans l’API suivante, cette information se
traduira par une réponse HTTP 404.
