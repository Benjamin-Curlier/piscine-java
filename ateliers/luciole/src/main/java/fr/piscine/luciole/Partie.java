package fr.piscine.luciole;

import jakarta.persistence.*;

@Entity
@Table(name = "partie")
public class Partie {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private long revision;
    @Column(nullable = false, length = 16)
    private String pseudo;
    private int position;
    private int energie;
    private String phares;
    private boolean gagnee;
    private boolean finie;
    private int points;

    protected Partie() {
    }

    public Partie(String pseudo) {
        this.pseudo = pseudo;
        appliquer(Traversee.depart());
    }

    public Traversee etat() {
        return new Traversee(position, energie, phares);
    }

    public void appliquer(Traversee jeu) {
        position = jeu.position();
        energie = jeu.energie();
        phares = jeu.phares();
        gagnee = jeu.gagnee();
        finie = jeu.finie();
        points = jeu.points();
    }

    public Vue vue() {
        return new Vue(id, pseudo, Depart.NOM, position, energie, phares, gagnee, finie, points);
    }

    public record Vue(long id, String pseudo, String bateau, int position, int energie,
                      String phares, boolean gagnee, boolean finie, int points) {}
}
