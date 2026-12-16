package fr.piscine.luciole;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TableParties extends JpaRepository<Partie, Long> {
    List<Partie> findByPseudoOrderByIdDesc(String pseudo);
}
