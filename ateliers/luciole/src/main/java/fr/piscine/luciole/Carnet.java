package fr.piscine.luciole;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Carnet {
    public static String exporter(List<Resultat> scores) {
        StringBuilder texte = new StringBuilder("pseudo,points\n");
        // TODO Écrivez un pseudo et son score par ligne, dans l’ordre reçu.
        return texte.toString();
    }

    public static List<Resultat> lire(Path fichier) throws IOException {
        List<Resultat> scores = new ArrayList<>();
        if (Files.notExists(fichier)) {
            return scores;
        }
        for (String ligne : Files.readAllLines(fichier, StandardCharsets.UTF_8)) {
            String[] champs = ligne.split(",", -1);
            // TODO Ignorez les lignes mal formées et conservez les victoires valides.
        }
        return scores;
    }

    public static void ajouter(Path fichier, Resultat resultat) throws IOException {
        List<Resultat> scores = lire(fichier);
        scores.add(resultat);
        Files.writeString(fichier, exporter(scores), StandardCharsets.UTF_8);
    }
}
