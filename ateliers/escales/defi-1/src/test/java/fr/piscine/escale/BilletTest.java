package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class BilletTest {
    private String affichage() {
        var sortie = new ByteArrayOutputStream();
        var console = System.out;
        try {
            System.setOut(new PrintStream(sortie, true, StandardCharsets.UTF_8));
            Billet.main(new String[0]);
        } finally {
            System.setOut(console);
        }
        return sortie.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    void destinationPuisPlacesRestantes() {
        assertEquals("Brume\n7\n", affichage());
    }

    @Test
    void leBilletSuitChaqueVariable() {
        String destination = Billet.destination;
        int places = Billet.places;
        int visiteurs = Billet.visiteurs;
        try {
            Billet.destination = "Corail";
            Billet.places = 30;
            Billet.visiteurs = 18;
            assertEquals("Corail\n12\n", affichage(),
                "Le test a changé destination, places et visiteurs en haut de la classe, mais le billet n’a pas "
                + "suivi. Calculez avec ces variables, sans écrire directement Brume ou 7. Vérifiez aussi que main "
                + "ne les déclare pas une deuxième fois et ne leur donne pas de valeur écrite directement : les "
                + "valeurs de départ s’écrivent en haut de la classe.");
        } finally {
            Billet.destination = destination;
            Billet.places = places;
            Billet.visiteurs = visiteurs;
        }
    }
}
