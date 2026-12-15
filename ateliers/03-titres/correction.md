# L’absence de texte

`"   "` contient trois caractères. Sa longueur est différente de zéro. `isEmpty()`
renvoie donc `false`. `isBlank()` accepte le texte vide et le texte composé seulement
de blancs. Le `!` inverse la réponse pour exprimer la validité.

```java
@Test
void accepteUnTitreEntoureDEspaces() {
    assertTrue(Titres.titreValide("  Lire  "));
}
```

Pour prouver l’utilité du quatrième test, essayez une version erronée qui refuse
tous les titres commençant par une espace. Observez le résultat puis revenez à la
version qui passe les quatre tests.
