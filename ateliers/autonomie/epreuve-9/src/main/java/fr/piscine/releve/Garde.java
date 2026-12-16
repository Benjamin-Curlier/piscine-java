package fr.piscine.releve;

import jakarta.persistence.*;

@Entity
public class Garde {
    @Id @GeneratedValue
    private Long id;
    private String phare;
    private boolean terminee;

    protected Garde() {}

    public Garde(String phare, boolean terminee) {
        this.phare = phare;
        this.terminee = terminee;
    }

    public void terminer() {
        terminee = true;
    }
}
