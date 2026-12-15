package fr.piscine.taches;

import java.util.List;

public interface DepotTaches {
    void enregistrer(Tache tache);

    List<Tache> toutes();
}
