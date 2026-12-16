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
                "Le test a placé Marin dans la variable bateau du haut de la classe, mais l’affichage n’a pas "
                + "suivi. Affichez la variable bateau, sans guillemets. Vérifiez aussi que main ne déclare pas une "
                + "deuxième fois bateau et ne lui affecte pas de valeur fixe comme « Lune » : la valeur de départ "
                + "s’écrit en haut de la classe.");
        } finally {
            Etiquette.bateau = depart;
        }
    }
}
