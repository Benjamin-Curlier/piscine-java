package fr.piscine.taches;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BilanTaches {
    private final ServiceTaches service;

    public BilanTaches(ServiceTaches service) {
        this.service = service;
    }

    public record Bilan(int aFaire, int faites, int total) {}

    @GetMapping("/taches/bilan")
    public Bilan lire() {
        // TODO Compter les tâches du service selon leur statut actuel.
        return new Bilan(0, 0, 0);
    }
}
