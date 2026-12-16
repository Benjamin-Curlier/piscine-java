package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    @TempDir Path dossier;

    @Test void continuerApresUneErreurSansReecrire() throws IOException {
        Path fichier = dossier.resolve("relevé du jour.txt");
        String texte = "4\nbrume\n-2\n 7 \n\n21\n20\n";
        Files.writeString(fichier, texte);
        assertEquals(31, new Releves().total(fichier));
        assertEquals(texte, Files.readString(fichier));
    }
    @Test void deuxRelevesIdentiquesComptent() throws IOException {
        Path fichier = dossier.resolve("repetitions");
        Files.writeString(fichier, "0\n9\n9\n");
        assertEquals(18, new Releves().total(fichier));
        Files.writeString(fichier, "");
        assertEquals(0, new Releves().total(fichier));
    }
    @Test void distinguerFichierAbsentEtLigneInvalide() {
        assertThrows(IOException.class, () -> new Releves().total(dossier.resolve("absent")));
    }
}
