package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    private String affichage() {
        var sortie = new ByteArrayOutputStream();
        var console = System.out;
        try {
            System.setOut(new PrintStream(sortie, true, StandardCharsets.UTF_8));
            Affiche.main(new String[0]);
        } finally {
            System.setOut(console);
        }
        return sortie.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    void leNomPuisLaReserveApresLeTrajet() {
        assertEquals("Aube\n17\n", affichage(),
            "Respectez l’ordre des lignes, la majuscule et le coût de 3 unités.");
    }

    @Test
    void leCalculSuitLaReserve() {
        String phare = Affiche.phare;
        int reserve = Affiche.reserve;
        try {
            Affiche.phare = "Cap";
            Affiche.reserve = 12;
            assertEquals("Cap\n9\n", affichage(),
                "Le test a placé Cap et 12 dans les variables. Calculez la deuxième ligne à partir de reserve.");
        } finally {
            Affiche.phare = phare;
            Affiche.reserve = reserve;
        }
    }
}
