package fr.piscine.escale;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TableAvis extends JpaRepository<Avis, Long> {
    List<Avis> findByPortOrderByIdDesc(String port);
    // TODO Ajoutez la recherche des avis publiés pour un port donné.
}
