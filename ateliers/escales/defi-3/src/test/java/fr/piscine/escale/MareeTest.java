package fr.piscine.escale;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class MareeTest {
    @Test
    void egaliteEtPremiereOccurrence() {
        assertEquals(1, Maree.ouverture(new int[] {2, 4, 4, 7}, 4));
        assertEquals(0, Maree.ouverture(new int[] {3, 5}, 2));
        assertEquals(2, Maree.ouverture(new int[] {1, 1, 4}, 2));
    }

    @Test
    void pasDePassage() {
        assertEquals(-1, Maree.ouverture(new int[] {}, 1));
        assertEquals(-1, Maree.ouverture(new int[] {2, 3}, 4));
    }
}
