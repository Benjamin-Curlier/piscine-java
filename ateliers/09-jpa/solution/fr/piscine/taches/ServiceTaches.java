package fr.piscine.taches;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ServiceTaches {
    private final DepotTaches depot;

    public ServiceTaches(DepotTaches depot) {
        this.depot = depot;
    }

    public Tache ajouter(String titre) {
        if (titre == null || titre.isBlank() || titre.length() > 120) {
            throw new IllegalArgumentException("Titre obligatoire de 120 caractères maximum");
        }
        return depot.ajouter(titre.strip());
    }

    public Tache chercher(long id) {
        return depot.chercher(id).orElseThrow(() -> new TacheIntrouvable(id));
    }

    public List<Tache> lister(Statut statut) {
        return statut == null ? depot.toutes() : depot.parStatut(statut);
    }

    public Tache modifierStatut(long id, Statut statut) {
        Tache tache = chercher(id);
        if (statut == null) {
            throw new IllegalArgumentException("Statut obligatoire");
        }
        Tache modifiee = statut == Statut.FAITE
            ? tache.terminer()
            : new Tache(id, tache.titre(), Statut.A_FAIRE);
        return depot.enregistrer(modifiee);
    }
}
