package fr.piscine.taches;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServiceTachesTest {
    private final ServiceTaches service = new ServiceTaches(new DepotMemoire());

    @Test
    void termineLaDeuxiemeMemeSiLesTitresSontIdentiques() {
        Tache premiere = service.ajouter("Lire");
        Tache seconde = service.ajouter("Lire");
        assertTrue(service.terminer(seconde.id()));
        assertEquals(premiere, service.lister().getFirst());
        assertEquals(seconde.terminer(), service.lister().getLast());
    }

    @Test
    void terminerDeuxFoisNeCreePasDeDoublon() {
        Tache tache = service.ajouter("Tester");
        assertTrue(service.terminer(tache.id()));
        assertTrue(service.terminer(tache.id()));
        assertEquals(1, service.lister().size());
    }

    @Test
    void identifiantAbsentNeChangeRien() {
        assertFalse(service.terminer(42));
        assertTrue(service.lister().isEmpty());
    }
}
