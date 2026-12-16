package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegistreTest {
    @Test
    void memeContenuDansDeuxObjets() {
        assertTrue(Registre.inscrit(List.of("Noa", "Lise"), new String("Lise")));
    }

    @Test
    void lePseudoDoitEtreExact() {
        assertFalse(Registre.inscrit(List.of("Lise"), "lise"));
        assertFalse(Registre.inscrit(List.of(), "Noa"));
    }
}
