package fr.piscine.escale;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class ManifesteTest {
    @Test
    void leChampFinalCompteMemeVide() {
        assertFalse(Manifeste.valide("A,bleu,"));
        assertFalse(Manifeste.valide("A,bleu,,"));
        assertFalse(Manifeste.valide("A,bleu,vert"));
    }

    @Test
    void deuxChampsSontDemandes() {
        assertTrue(Manifeste.valide("A,bleu"));
        assertFalse(Manifeste.valide(",bleu"));
        assertFalse(Manifeste.valide("A, "));
    }
}
