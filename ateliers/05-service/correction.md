# Remplacer une entrée

`depot.enregistrer(tache.terminer())` remplace la valeur associée au même numéro.
En sortant de la boucle dès que vous avez trouvé ce numéro, vous pouvez renvoyer
`true`. Le `return false` vient après la boucle. Placé à l’intérieur, il ferait
échouer la recherche de la deuxième tâche dès que la première ne convient pas.
