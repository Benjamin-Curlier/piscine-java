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
        // TODO Créez la partie et renvoyez son adresse et son état avec le statut 201.
        return ResponseEntity.badRequest().build();
    }

    // TODO Utilisez PATCH sur la partie visée et déléguez le mouvement au service.
    @PutMapping("/{id}")
    public Partie.Vue avancer(@PathVariable long id, @RequestBody Direction demande) {
        return lire(id);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void coupSimultane() {}
}
