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

    @GetMapping
    public List<Tache> lister() {
        return service.lister();
    }

    // TODO Reliez la création à POST /taches et validez le corps JSON.
    public ResponseEntity<Tache> creer(CreationTache demande) {
        return ResponseEntity.status(501).build();
    }

    // TODO Lisez le numéro de GET /taches/{id}.
    public Tache chercher(long id) {
        return null;
    }

    // TODO Lisez le numéro et le statut de PATCH /taches/{id}.
    public Tache modifierStatut(long id, ChangementStatut demande) {
        return null;
    }
}
