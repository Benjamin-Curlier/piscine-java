package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    @Test void premierChangementSeulement() {
        Balise nord = new Balise("Nord");
        assertFalse(nord.estAllumee());
        assertTrue(nord.allumer());
        assertTrue(nord.estAllumee());
        assertFalse(nord.allumer());
        assertTrue(nord.estAllumee());
        assertEquals("Nord", nord.nom());
    }
    @Test void deuxObjetsDuMemeNom() {
        Balise une = new Balise("Port");
        Balise autre = new Balise("Port");
        une.allumer();
        assertFalse(autre.estAllumee());
        assertTrue(autre.allumer());
    }
}
