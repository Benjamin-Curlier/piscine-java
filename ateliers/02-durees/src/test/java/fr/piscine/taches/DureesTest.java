package fr.piscine.taches;

import java.io.OutputStream;
import java.io.PrintStream;
import java.time.Duration;
import java.util.Scanner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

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
        // Une boucle sans nouvelle lecture ne s’arrêterait jamais : le test abandonne après 2 secondes.
        // Pendant l’appel, les messages de la boucle sont écartés pour ne pas remplir l’écran.
        PrintStream ecran = System.out;
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        try {
            int minutes = assertTimeoutPreemptively(Duration.ofSeconds(2), () -> Durees.lireDuree(clavier),
                "lireDuree ne s’arrête pas. Lisez un nouveau nombre à chaque tour de boucle.");
            assertEquals(1, minutes);
        } finally {
            System.setOut(ecran);
        }
        assertEquals(4, clavier.nextInt());
    }
}
