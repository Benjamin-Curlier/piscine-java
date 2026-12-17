package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class PluieTest {
    @Test
    void lesBonnesMesuresApresUneErreurComptent(@TempDir Path rep) throws Exception {
        Path fichier = rep.resolve("pluie.txt");
        Files.writeString(fichier, "8\nerreur\n-4\n500\n  2 \n\n501\n", StandardCharsets.UTF_8);
        assertEquals(510, Pluie.total(fichier));
    }

    @Test
    void distinguerAbsenceEtFichierVide(@TempDir Path rep) throws Exception {
        Path fichier = rep.resolve("absent.txt");
        assertThrows(IOException.class, () -> Pluie.total(fichier));
        Files.writeString(fichier, "", StandardCharsets.UTF_8);
        assertEquals(0, Pluie.total(fichier));
    }
}
