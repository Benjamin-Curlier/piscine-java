package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class EtiquetteTest {
    private String affichage() {
        var sortie = new ByteArrayOutputStream();
        var console = System.out;
        try {
            System.setOut(new PrintStream(sortie, true, StandardCharsets.UTF_8));
            Etiquette.main(new String[0]);
        } finally {
            System.setOut(console);
        }
        return sortie.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    void laCaissePorteLeNomDuBateau() {
        assertEquals("Lune\n", affichage());
    }

    @Test
    void laCaisseSuitLeContenuDeLaVariable() {
        String depart = Etiquette.bateau;
        try {
            Etiquette.bateau = "Marin";
            assertEquals("Marin\n", affichage(),
                "Le test a remplacé Lune par Marin. L’affichage doit suivre la variable bateau.");
        } finally {
            Etiquette.bateau = depart;
        }
    }
}
