package fr.piscine.releve;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TableGardes extends JpaRepository<Garde, Long> {
    long countByPhareAndTermineeFalse(String phare);

    default long ouvertes(String phare) {
        return countByPhareAndTermineeFalse(phare);
    }
}
