package fr.piscine.taches;

import java.util.List;
import java.util.Optional;

public interface DepotTaches {
    Tache ajouter(String titre);
    Optional<Tache> chercher(long id);
    List<Tache> toutes();
    List<Tache> parStatut(Statut statut);
    Tache enregistrer(Tache tache);
}
