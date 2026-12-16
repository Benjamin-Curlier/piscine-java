package fr.piscine.escale;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Avis {
    @Id @GeneratedValue
    private Long id;
    private String port;
    private boolean publie;

    protected Avis() {}

    public Avis(String port) {
        this.port = port;
    }

    // Le port et l’état de publication restent privés. La requête du dépôt sélectionne les avis.
    public Long getId() { return id; }
    public void publier() { publie = true; }
}
