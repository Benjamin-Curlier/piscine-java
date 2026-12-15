package fr.piscine.escale;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class BaliseTest {
    @Test
    void conservationDuNumero() {
        Balise eteinte = new Balise(17, false);
        assertEquals(new Balise(17, true), eteinte.allumer());
        assertFalse(eteinte.allumee());
    }

    @Test
    void leSecondAllumageNeChangeRien() {
        Balise active = new Balise(54, true);
        assertEquals(active, active.allumer());
    }
}
