# Écriture dans une transaction et recherche ciblée

La ligne trouvée par `findById` reste gérée par JPA pendant la transaction.
La modification faite par `changerStatut` est prise en compte à sa validation.
Renvoyer le seul objet Java sans cette modification ne changeait aucune ligne.

Le filtre change un point précis dans chaque fichier :

- `ControleurTaches` : le paramètre facultatif `@RequestParam(required = false) Statut statut`
  vaut `null` lorsqu’il manque.
- `ServiceTaches` : sans statut, le service choisit `toutes()`, la lecture existante.
  Avec un statut, il demande `parStatut`.
- `DepotTaches` et `DepotJpa` : l’interface déclare `parStatut`. `DepotJpa` appelle la
  table puis convertit chaque entité en `Tache`.
- `TableTaches` : `findByStatutOrderByIdAsc` limite les lignes lues et fixe leur ordre.

Sans `OrderByIdAsc`, la base choisit l’ordre. `FiltreTest` ajoute un index sur les
titres pour le montrer : `Alpha` passerait alors avant `Zéro`. Un tri par titre,
comme le tri par nom du projet de prêt dans le cours, donnerait le même échec.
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
