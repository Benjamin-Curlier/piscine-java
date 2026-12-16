# Le contrat du contrôleur

Le chemin commun `/taches` est déclaré sur la classe. Une création lit le titre
dans le corps JSON et renvoie la nouvelle adresse via `Location`. Pour la lecture
et le changement de statut, `@PathVariable` récupère le numéro de cette adresse.
Les règles Java restent dans `ServiceTaches`. Le dépôt en mémoire garde l’état
pendant la vie de l’application. Dans `ServiceTachesTest`, `DepotEspion` remplace
ce dépôt et note chaque appel. Le test vérifie qu’un titre blanc est refusé avant
le moindre appel au dépôt.

Un code 405 sur la création indique que la méthode HTTP attendue manque sur cette
adresse. Si le test du titre blanc échoue, vérifiez `@Valid` et `@NotBlank`.
Une réponse 404 avec le détail du numéro absent passe par `TacheIntrouvable` puis
`ErreursHttp`. Comparez cette réponse à celle d’un chemin mal orthographié.
