package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    @Test
    void leNomPuisLaReserveApresLeTrajet() {
        var sortie = new ByteArrayOutputStream();
        var console = System.out;
        try {
            System.setOut(new PrintStream(sortie, true, StandardCharsets.UTF_8));
            Affiche.main(new String[0]);
        } finally {
            System.setOut(console);
        }
        assertEquals("Aube\n17\n", sortie.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"),
            "Respectez l’ordre des lignes, la majuscule et le coût de 3 unités.");
    }
}
