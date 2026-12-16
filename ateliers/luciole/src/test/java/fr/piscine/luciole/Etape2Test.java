package fr.piscine.luciole;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class Etape2Test {
    @Test
    void departDansTroisDirections() {
        assertEquals(17, Navigation.destination(22, "N"));
        assertEquals(23, Navigation.destination(22, "E"));
        assertEquals(21, Navigation.destination(22, "O"));
        assertEquals(22, Navigation.destination(17, "S"));
    }

    @Test
    void pasDeChangementDeLigneParLeCote() {
        assertEquals(4, Navigation.destination(4, "E"));
        assertEquals(5, Navigation.destination(5, "O"));
        assertEquals(1, Navigation.destination(1, "N"));
        assertEquals(24, Navigation.destination(24, "S"));
    }

    @Test
    void recifsEtCapInconnu() {
        assertEquals(12, Navigation.destination(12, "O"));
        assertEquals(18, Navigation.destination(18, "N"));
        assertEquals(22, Navigation.destination(22, "X"));
    }
}
