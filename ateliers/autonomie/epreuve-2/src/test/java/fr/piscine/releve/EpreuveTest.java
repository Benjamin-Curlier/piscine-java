package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    @Test void garderUneUnite() {
        assertEquals(0, new Vigie().trajets(3));
        assertEquals(1, new Vigie().trajets(4));
    }
    @Test void aucunPassage() {
        assertEquals(0, new Vigie().trajets(-1));
        assertEquals(0, new Vigie().trajets(0));
    }
    @Test void plusieursPassages() {
        assertEquals(2, new Vigie().trajets(7));
        assertEquals(3, new Vigie().trajets(12));
    }
}
