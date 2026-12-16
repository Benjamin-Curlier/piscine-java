package fr.piscine.taches;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceTachesTest {
    /** Un espion écrit pour le test, c’est-à-dire un mock sans Mockito : il note chaque méthode appelée et ne range rien. */
    static class DepotEspion implements DepotTaches {
        final List<String> appels = new ArrayList<>();

        @Override
        public Tache ajouter(String titre) {
            appels.add("ajouter");
            return new Tache(1, titre, Statut.A_FAIRE);
        }

        @Override
        public Optional<Tache> chercher(long id) {
            appels.add("chercher");
            return Optional.empty();
        }

        @Override
        public List<Tache> toutes() {
            appels.add("toutes");
            return List.of();
        }

        @Override
        public Tache enregistrer(Tache tache) {
            appels.add("enregistrer");
            return tache;
        }
    }

    @Test
    void refuseUnTitreBlancAvantToutAccesAuDepot() {
        DepotEspion depot = new DepotEspion();
        ServiceTaches service = new ServiceTaches(depot);
        assertThrows(IllegalArgumentException.class, () -> service.ajouter("   "));
        assertEquals(List.of(), depot.appels, "Le service ne doit pas utiliser le dépôt pour un titre blanc.");
    }
}
