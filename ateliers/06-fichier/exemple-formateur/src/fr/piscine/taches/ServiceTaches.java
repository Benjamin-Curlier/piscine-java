package fr.piscine.taches;

import java.util.ArrayList;
import java.util.List;

public class ServiceTaches {
    private final List<Tache> taches;
    private long prochainId;

    public ServiceTaches(Chargement chargement) {
        taches = new ArrayList<>(chargement.taches());
        prochainId = chargement.prochainId();
    }

    public Tache ajouter(String titre) {
        if (titre.isBlank() || titre.contains(",") || titre.contains("\n") || titre.contains("\r")) {
            throw new IllegalArgumentException("Un titre est obligatoire, sur une ligne sans virgule.");
        }
        if (prochainId == Long.MAX_VALUE) {
            throw new IllegalStateException("Aucun numéro disponible.");
        }
        Tache nouvelle = new Tache(prochainId++, titre.strip(), Statut.A_FAIRE);
        taches.add(nouvelle);
        return nouvelle;
    }

    public List<Tache> lister() {
        return List.copyOf(taches);
    }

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
}
