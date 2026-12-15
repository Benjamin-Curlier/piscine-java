package fr.piscine.taches;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DepotMemoire implements DepotTaches {
    private final Map<Long, Tache> taches = new LinkedHashMap<>();

    @Override
    public void enregistrer(Tache tache) {
        taches.put(tache.id(), tache);
    }

    @Override
    public List<Tache> toutes() {
        return List.copyOf(taches.values());
    }
}
