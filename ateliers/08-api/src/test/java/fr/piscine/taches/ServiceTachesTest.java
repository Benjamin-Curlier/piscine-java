package fr.piscine.taches;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class ServiceTachesTest {
    @Test
    void refuseUnTitreBlancAvantToutAccesAuDepot() {
        DepotTaches depot = mock(DepotTaches.class);
        ServiceTaches service = new ServiceTaches(depot);
        assertThrows(IllegalArgumentException.class, () -> service.ajouter("   "));
        verifyNoInteractions(depot);
    }
}
