package fr.piscine.luciole;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class Etape3Test {
    @Test
    void premierPhare() {
        assertEquals("A", Eclairage.apres("", 15));
        assertEquals("B", Eclairage.apres("", 2));
        assertEquals("C", Eclairage.apres("", 19));
    }

    @Test
    void onGardeLOrdreEtChaqueLettreUneSeuleFois() {
        assertEquals("CB", Eclairage.apres("C", 2));
        assertEquals("CB", Eclairage.apres("CB", 19));
        assertEquals("CBA", Eclairage.apres("CB", 15));
    }

    @Test
    void aucunPhareSurLaMerOuAuPort() {
        assertEquals("", Eclairage.apres("", 0));
        assertEquals("AC", Eclairage.apres("AC", 22));
    }
}
