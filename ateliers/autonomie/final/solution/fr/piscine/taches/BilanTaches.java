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
        var taches = service.lister(null);
        int faites = 0;
        for (Tache tache : taches) {
            if (tache.statut() == Statut.FAITE) {
                faites++;
            }
        }
        int total = taches.size();
        return new Bilan(total - faites, faites, total);
    }
}
