## Reprendre un scénario à la fois

Le menu transforme du texte en actions. Le service décide quelle tâche modifier.
`FichierTaches` relit et sauvegarde la liste. Commencez par faire passer le premier scénario avant de relancer les suivants.

### 1. Deux titres identiques

Dans `ServiceTaches`, créez un objet à chaque commande `ajouter`. Le numéro est la clé, même quand les titres se ressemblent.

```java
public Tache ajouter(String titre) {
    if (titre.isBlank() || titre.contains(",")) {
        throw new IllegalArgumentException("Titre incorrect");
    }
    Tache nouvelle = new Tache(prochainId++, titre.strip(), Statut.A_FAIRE);
    taches.add(nouvelle);
    return nouvelle;
}

public List<Tache> lister() {
    return List.copyOf(taches);
}
```

Dans `Main`, traitez `sauver` même si aucune commande `quitter` ne suit.
Le fichier doit contenir les deux lignes, avec deux identifiants distincts.

### 2. Un fichier imparfait

Avant de lire la première commande, créez `FichierTaches stockage = new FichierTaches();`.
Appelez `Chargement chargement = stockage.charger(fichier);`. Pour chaque numéro dans
`chargement.lignesIgnorees()`, affichez `"Ligne " + numero + " ignorée."`.
Si la lecture du fichier échoue, signalez le problème et quittez sans écraser les données.

Initialisez le service avec `new ServiceTaches(chargement)` et ajoutez ce constructeur.

```java
public ServiceTaches(Chargement chargement) {
    taches.addAll(chargement.taches());
    prochainId = chargement.prochainId();
}
```

### 3. Trouver la bonne tâche

```java
public void terminer(long id) {
    for (int i = 0; i < taches.size(); i++) {
        Tache actuelle = taches.get(i);
        if (actuelle.id() == id) {
            taches.set(i, actuelle.terminer());
            return;
        }
    }
    throw new TacheIntrouvableException(id);
}
```

Pour `fait 7`, lisez `Long.parseLong(commande.substring(5).strip())`.
Interceptez les exceptions de saisie et de tâche absente **dans la boucle**.
Affichez le numéro inconnu dans le message. Le tour suivant doit encore fonctionner.

### 4. Quitter et reprendre

Pour `sauver` et `quitter`, appelez `stockage.sauver(fichier, service.lister());`.
Traitez les erreurs d’écriture. Sortez seulement si la commande était `quitter` et que l’enregistrement a réussi.

Pour `lister`, parcourez `service.lister()` et affichez sur chaque ligne
`t.id() + " | " + t.titre() + " | " + t.statut()`.

Fermez cette aide. Modifiez le scénario pour créer deux tâches identiques et terminer uniquement la seconde.
Qu’est-ce qui devra rester visible après une relance ?
