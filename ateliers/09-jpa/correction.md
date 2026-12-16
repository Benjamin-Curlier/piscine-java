# Écriture dans une transaction et recherche ciblée

La ligne trouvée par `findById` reste gérée par JPA pendant la transaction.
La modification faite par `changerStatut` est prise en compte à sa validation.
Renvoyer le seul objet Java sans cette modification ne changeait aucune ligne.

Le paramètre facultatif `@RequestParam(required = false) Statut statut` vaut
`null` lorsqu’il manque. Le service choisit alors `toutes()`. Pour une valeur
connue, `findByStatutOrderByIdAsc` limite les lignes lues et fixe leur ordre.
Sans `OrderByIdAsc`, la base choisit l’ordre. `FiltreTest` ajoute un index sur les
titres pour le montrer : `Alpha` passerait alors avant `Zéro`.
Un statut inconnu échoue lors de la conversion et passe par `ErreursHttp`.

Un test à ajouter dans `FiltreTest` permet de distinguer « aucune correspondance »
d’un oubli du filtre.

```java
@Test
void aucuneTacheFaite() throws Exception {
    table.save(new EntiteTache("À faire"));
    api.perform(get("/taches?statut=FAITE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));
}
```
