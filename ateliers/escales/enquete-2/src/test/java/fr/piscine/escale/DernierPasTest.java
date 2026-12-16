package fr.piscine.escale;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class DernierPasTest {
    @Test
    void arriveeAuDernierCoup() {
        assertEquals("GAGNÉ", DernierPas.bilan(true, 3, 0));
        assertEquals("GAGNÉ", DernierPas.bilan(true, 3, 4));
    }

    @Test
    void uneReserveVideNeSuffitPasPourGagner() {
        assertEquals("PANNE", DernierPas.bilan(false, 3, 0));
        assertEquals("PANNE", DernierPas.bilan(true, 2, 0));
        assertEquals("EN MER", DernierPas.bilan(false, 2, 5));
    }
}
