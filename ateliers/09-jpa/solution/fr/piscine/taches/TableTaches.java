package fr.piscine.taches;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TableTaches extends JpaRepository<EntiteTache, Long> {
    List<EntiteTache> findAllByOrderByIdAsc();

    List<EntiteTache> findByStatutOrderByIdAsc(Statut statut);
}
