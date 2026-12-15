package fr.piscine.taches;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class DepotJpa implements DepotTaches {
    private final TableTaches table;

    public DepotJpa(TableTaches table) {
        this.table = table;
    }

    @Override
    public Tache ajouter(String titre) {
        return table.save(new EntiteTache(titre)).versTache();
    }

    @Override
    public Optional<Tache> chercher(long id) {
        return table.findById(id).map(EntiteTache::versTache);
    }

    @Override
    public List<Tache> toutes() {
        return table.findAllByOrderByIdAsc().stream().map(EntiteTache::versTache).toList();
    }

    @Override
    public List<Tache> parStatut(Statut statut) {
        return table.findByStatutOrderByIdAsc(statut).stream().map(EntiteTache::versTache).toList();
    }

    @Override
    @Transactional
    public Tache enregistrer(Tache tache) {
        EntiteTache ligne = table.findById(tache.id()).orElseThrow(() -> new TacheIntrouvable(tache.id()));
        ligne.changerStatut(tache.statut());
        return ligne.versTache();
    }
}
