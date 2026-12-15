package fr.piscine.taches;

import java.util.Scanner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DureesTest {
    @Test
    void quinzeMinutesRestentCourtes() {
        assertEquals("courte", Durees.categorie(15));
    }

    @Test
    void seizeMinutesFontUneTacheLongue() {
        assertEquals("longue", Durees.categorie(16));
    }

    @Test
    void lireIgnoreLesDureesInvalidesEtSArreteAuPremierPositif() {
        Scanner clavier = new Scanner("0 -2 1 4");
        assertEquals(1, Durees.lireDuree(clavier));
        assertEquals(4, clavier.nextInt());
    }
}
