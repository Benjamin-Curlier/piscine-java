package fr.piscine.taches;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/taches")
public class ControleurTaches {
    private final ServiceTaches service;

    public ControleurTaches(ServiceTaches service) {
        this.service = service;
    }

    // TODO Acceptez un paramètre facultatif statut.
    @GetMapping
    public List<Tache> lister() {
        return service.lister();
    }

    @PostMapping
    public ResponseEntity<Tache> creer(@Valid @RequestBody CreationTache demande) {
        Tache tache = service.ajouter(demande.titre());
        return ResponseEntity.created(URI.create("/taches/" + tache.id())).body(tache);
    }

    @GetMapping("/{id}")
    public Tache chercher(@PathVariable long id) {
        return service.chercher(id);
    }

    @PatchMapping("/{id}")
    public Tache modifierStatut(@PathVariable long id, @Valid @RequestBody ChangementStatut demande) {
        return service.modifierStatut(id, demande.statut());
    }
}
