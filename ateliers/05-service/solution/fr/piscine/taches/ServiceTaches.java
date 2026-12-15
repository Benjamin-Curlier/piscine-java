package fr.piscine.taches;

import java.util.List;

public class ServiceTaches {
    private final DepotTaches depot;
    private long prochainId = 1;

    public ServiceTaches(DepotTaches depot) {
        this.depot = depot;
    }

    public Tache ajouter(String titre) {
        Tache tache = new Tache(prochainId++, titre, Statut.A_FAIRE);
        depot.enregistrer(tache);
        return tache;
    }

    public List<Tache> lister() {
        return depot.toutes();
    }

    public boolean terminer(long id) {
        for (Tache tache : lister()) {
            if (tache.id() == id) {
                depot.enregistrer(tache.terminer());
                return true;
            }
        }
        return false;
    }
}
