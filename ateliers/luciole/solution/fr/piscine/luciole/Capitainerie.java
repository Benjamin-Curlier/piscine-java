package fr.piscine.luciole;

import java.net.URI;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parties")
public class Capitainerie {
    public record Inscription(String pseudo) {}
    public record Direction(String cap, Integer energie) {}

    private final ServiceJeu jeu;

    public Capitainerie(ServiceJeu jeu) {
        this.jeu = jeu;
    }

    @GetMapping("/{id}")
    public Partie.Vue lire(@PathVariable long id) {
        return jeu.chercher(id).vue();
    }

    @PostMapping
    public ResponseEntity<Partie.Vue> creer(@RequestBody Inscription demande) {
        Partie.Vue partie = jeu.creer(demande.pseudo());
        URI adresse = URI.create("/api/parties/" + partie.id());
        return ResponseEntity.created(adresse).body(partie);
    }

    @PatchMapping("/{id}")
    public Partie.Vue avancer(@PathVariable long id, @RequestBody Direction demande) {
        return jeu.avancer(id, demande.cap(), demande.energie());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void coupSimultane() {}
}
