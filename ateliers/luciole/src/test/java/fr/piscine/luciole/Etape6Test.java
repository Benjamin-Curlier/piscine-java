package fr.piscine.luciole;

import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class Etape6Test {
    @Test
    void enTeteVirgulePuisRetourALaLigne() {
        assertEquals("pseudo,points\nÉlie,120\nNoa,100\n",
            Carnet.exporter(List.of(new Resultat("Élie", 120), new Resultat("Noa", 100))));
    }

    @Test
    void lesLignesIncorrectesNArretentPasLaLecture(@TempDir Path dossier) throws Exception {
        Path fichier = dossier.resolve("scores.csv");
        Files.writeString(fichier, "pseudo,points\nÉlie,120\nX,100\nNoa,abc\nLina,100,\n"
            + "Ali,121\nBea,0\n,120\nNoa,110\nLou,99\nMia,100\n", StandardCharsets.UTF_8);
        assertEquals(List.of(new Resultat("Élie", 120), new Resultat("Noa", 110), new Resultat("Mia", 100)),
            Carnet.lire(fichier));
    }

    @Test
    void lesDeuxVictoiresSurviventAuChangementDePartie(@TempDir Path dossier) throws Exception {
        Path fichier = dossier.resolve("jeu.csv");
        assertTrue(Carnet.lire(fichier).isEmpty());
        Carnet.ajouter(fichier, new Resultat("Aube", 110));
        Carnet.ajouter(fichier, new Resultat("Aube", 120));
        assertEquals(2, Carnet.lire(fichier).size());
    }
}
