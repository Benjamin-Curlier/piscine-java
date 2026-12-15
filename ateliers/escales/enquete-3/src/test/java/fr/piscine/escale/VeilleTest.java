package fr.piscine.escale;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class VeilleTest {
    @Test
    void uneUniqueLampe() {
        assertEquals(1, Veille.compter(new boolean[] {true}));
        assertEquals(0, Veille.compter(new boolean[] {false}));
    }

    @Test
    void plusieursEtAucune() {
        assertEquals(2, Veille.compter(new boolean[] {true, false, true}));
        assertEquals(0, Veille.compter(new boolean[] {}));
    }
}
