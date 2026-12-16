package fr.piscine.taches;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class DepotMemoire implements DepotTaches {
    private final Map<Long, Tache> taches = new LinkedHashMap<>();
    private long prochainId = 1;

    @Override
    public synchronized Tache ajouter(String titre) {
        return enregistrer(new Tache(prochainId++, titre, Statut.A_FAIRE));
    }

    @Override
    public synchronized Optional<Tache> chercher(long id) {
        return Optional.ofNullable(taches.get(id));
    }

    @Override
    public synchronized List<Tache> toutes() {
        return List.copyOf(taches.values());
    }

    @Override
    public synchronized Tache enregistrer(Tache tache) {
        taches.put(tache.id(), tache);
        return tache;
    }
}
