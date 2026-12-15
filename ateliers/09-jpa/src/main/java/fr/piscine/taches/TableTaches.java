package fr.piscine.taches;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TableTaches extends JpaRepository<EntiteTache, Long> {
    List<EntiteTache> findAllByOrderByIdAsc();

    // TODO Ajoutez une recherche par statut, triée par numéro croissant.
}
