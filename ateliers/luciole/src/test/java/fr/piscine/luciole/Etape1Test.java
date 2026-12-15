package fr.piscine.luciole;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class Etape1Test {
    @Test
    void choisissezUnNomDeDeuxASeizeCaracteres() {
        assertTrue(Depart.NOM != null && Depart.NOM.strip().length() >= 2 && Depart.NOM.length() <= 16,
            "Donnez un nom au bateau, par exemple Aube.");
    }

    @Test
    void vingtUnitesAuDepart() {
        assertEquals(20, Depart.RESERVE, "Repérez l’entier qui alimente la dernière ligne.");
    }
}
