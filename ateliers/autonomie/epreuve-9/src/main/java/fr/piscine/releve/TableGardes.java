package fr.piscine.releve;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TableGardes extends JpaRepository<Garde, Long> {
    // TODO Confier à Spring Data le comptage des gardes ouvertes pour un phare.
    default long ouvertes(String phare) {
        return 0;
    }
}
