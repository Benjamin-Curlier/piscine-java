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

    public Long getId() { return id; }
    public String getPort() { return port; }
    public boolean isPublie() { return publie; }
    public void publier() { publie = true; }
}
