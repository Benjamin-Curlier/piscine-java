# Garder l’identité

Dans `new Tache(id, titre, Statut.FAITE)`, les deux premières valeurs proviennent
de l’instance appelée. Le résultat peut être affecté à la variable existante ou à
une nouvelle variable. Une seconde tâche du même titre garde son propre numéro.
Pour un `record`, `equals` compare les composants, ce qui explique le deuxième test.
