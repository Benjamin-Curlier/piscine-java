package fr.piscine.escale;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class RavitaillementTest {
    @Test
    void leDernierVersementPeutDeborder() {
        assertEquals(20, Ravitaillement.remplir(15, 3));
        assertEquals(20, Ravitaillement.remplir(19, 1));
    }

    @Test
    void aucunBidonOuReservoirPlein() {
        assertEquals(8, Ravitaillement.remplir(8, 0));
        assertEquals(20, Ravitaillement.remplir(20, 1));
        assertEquals(9, Ravitaillement.remplir(0, 3));
    }
}
