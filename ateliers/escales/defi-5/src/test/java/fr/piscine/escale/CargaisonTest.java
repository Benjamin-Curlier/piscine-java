package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CargaisonTest {
    @Test
    void premiereLectureDansSonOrdre() {
        var lectures = List.of("B7", "A3", "B7", "C1", "A3");
        assertEquals(List.of("B7", "A3", "C1"), Cargaison.charger(lectures));
        assertEquals(5, lectures.size());
    }

    @Test
    void toutEstRepeteOuVide() {
        assertEquals(List.of("Z9"), Cargaison.charger(List.of("Z9", "Z9", "Z9")));
        assertTrue(Cargaison.charger(List.of()).isEmpty());
    }
}
