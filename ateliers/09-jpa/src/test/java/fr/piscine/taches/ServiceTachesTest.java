package fr.piscine.taches;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceTachesTest {
    @Test
    void refuseUnTitreBlancAvantToutAccesAuDepot() {
        List<String> appels = new ArrayList<>();
        ServiceTaches service = new ServiceTaches(depotQuiNoteLesAppels(appels));
        assertThrows(IllegalArgumentException.class, () -> service.ajouter("   "));
        assertEquals(List.of(), appels, "Le service ne doit pas utiliser le dépôt pour un titre blanc.");
    }

    /**
     * Espion qui note le nom de chaque méthode appelée, comme celui de l’atelier 8.
     * Vous allez ajouter une méthode de filtre à DepotTaches : Java fabrique donc cet espion
     * à partir de l’interface (Proxy), au lieu d’une classe qu’il faudrait compléter à la main.
     */
    private static DepotTaches depotQuiNoteLesAppels(List<String> appels) {
        return (DepotTaches) Proxy.newProxyInstance(DepotTaches.class.getClassLoader(),
            new Class<?>[] {DepotTaches.class}, (espion, methode, arguments) -> {
                appels.add(methode.getName());
                return null;
            });
    }
}
