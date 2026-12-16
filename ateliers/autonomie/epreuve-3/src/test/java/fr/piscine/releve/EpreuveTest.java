package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    @Test void premierMessageLisible() {
        assertEquals("Cap sud", new Radio().premierSignal(new String[]{" ", "  Cap sud  ", "Port"}));
    }
    @Test void blancsOuTableauVide() {
        assertEquals("Silence", new Radio().premierSignal(new String[]{"\t", "", "  "}));
        assertEquals("Silence", new Radio().premierSignal(new String[]{}));
    }
    @Test void conserverLesEspacesInterieurs() {
        assertEquals("Oh  hé", new Radio().premierSignal(new String[]{" Oh  hé  "}));
    }
}
