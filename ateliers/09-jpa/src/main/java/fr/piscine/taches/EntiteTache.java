package fr.piscine.taches;

import jakarta.persistence.*;

@Entity
@Table(name = "tache")
public class EntiteTache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String titre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut;

    protected EntiteTache() {
    }

    public EntiteTache(String titre) {
        this.titre = titre;
        this.statut = Statut.A_FAIRE;
    }

    public void changerStatut(Statut statut) {
        this.statut = statut;
    }

    public Tache versTache() {
        return new Tache(id, titre, statut);
    }
}
