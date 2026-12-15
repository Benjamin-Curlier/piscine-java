package fr.piscine.escale;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class PontTest {
    @Test
    void lePontSeRemplitSansChangerLePremierEtat() {
        Pont depart = new Pont(7, 5);
        assertEquals(new Pont(7, 7), depart.accueillir(2));
        assertEquals(new Pont(7, 6), depart.accueillir(1));
        assertEquals(5, depart.presents());
    }

    @Test
    void aucunGroupePartielOuNegatif() {
        Pont pont = new Pont(7, 5);
        assertEquals(pont, pont.accueillir(3));
        assertEquals(pont, pont.accueillir(0));
        assertEquals(pont, pont.accueillir(-1));
        assertEquals(pont, pont.accueillir(Integer.MAX_VALUE));
    }
}
