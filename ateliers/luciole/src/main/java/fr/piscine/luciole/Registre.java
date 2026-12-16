package fr.piscine.luciole;

import java.sql.SQLException;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class Registre {
    private final ServiceJeu jeu;
    private final Archives archives;

    public Registre(ServiceJeu jeu, Archives archives) {
        this.jeu = jeu;
        this.archives = archives;
    }

    @GetMapping("/classement")
    public List<Resultat> classement() throws SQLException {
        return jeu.classement();
    }

    @GetMapping(value = "/classement.csv", produces = "text/csv;charset=UTF-8")
    public String fichier() throws SQLException {
        return Carnet.exporter(jeu.classement());
    }

    @GetMapping("/parties")
    public List<Partie.Vue> reprendre(@RequestParam String pseudo) {
        return archives.enCours(ServiceJeu.verifier(pseudo));
    }
}
