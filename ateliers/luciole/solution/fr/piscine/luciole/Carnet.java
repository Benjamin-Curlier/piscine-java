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
        for (Resultat score : scores) {
            texte.append(score.pseudo()).append(",").append(score.points()).append("\n");
        }
        return texte.toString();
    }

    public static List<Resultat> lire(Path fichier) throws IOException {
        List<Resultat> scores = new ArrayList<>();
        if (Files.notExists(fichier)) {
            return scores;
        }
        for (String ligne : Files.readAllLines(fichier, StandardCharsets.UTF_8)) {
            String[] champs = ligne.split(",", -1);
            if (champs.length == 2 && Resultat.pseudoValide(champs[0])) {
                try {
                    int points = Integer.parseInt(champs[1]);
                    if (points >= 100 && points <= 120) {
                        scores.add(new Resultat(champs[0], points));
                    }
                } catch (NumberFormatException erreur) {
                    // L’en-tête et les lignes sans score numérique sont écartés.
                }
            }
        }
        return scores;
    }

    public static void ajouter(Path fichier, Resultat resultat) throws IOException {
        List<Resultat> scores = lire(fichier);
        scores.add(resultat);
        Files.writeString(fichier, exporter(scores), StandardCharsets.UTF_8);
    }
}
