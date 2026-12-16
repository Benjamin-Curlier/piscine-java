package fr.piscine.luciole;

import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ServiceJeu {
    private final TableParties table;
    private final DataSource source;

    public ServiceJeu(TableParties table, DataSource source) {
        this.table = table;
        this.source = source;
    }

    public static String verifier(String pseudo) {
        if (!Resultat.pseudoValide(pseudo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pseudo invalide.");
        }
        return pseudo;
    }

    public Partie.Vue creer(String pseudo) {
        return table.save(new Partie(verifier(pseudo))).vue();
    }

    public Partie chercher(long id) {
        return table.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public Partie.Vue avancer(long id, String cap, Integer energieAttendue) {
        if (cap == null || !cap.matches("[NESO]") || energieAttendue == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Partie partie = chercher(id);
        Traversee depart = partie.etat();
        if (depart.finie() || depart.energie() != energieAttendue) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        Traversee arrivee = depart.avancer(cap);
        if (arrivee.equals(depart)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT);
        }
        partie.appliquer(arrivee);
        return partie.vue();
    }

    public List<Resultat> classement() throws SQLException {
        try (var base = source.getConnection()) {
            return Palmares.classer(Journal.victoires(base));
        }
    }
}
