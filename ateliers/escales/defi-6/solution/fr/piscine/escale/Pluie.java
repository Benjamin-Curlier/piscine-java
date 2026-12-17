package fr.piscine.escale;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class Pluie {
    public static long total(Path fichier) throws IOException {
        long somme = 0;
        for (String ligne : Files.readAllLines(fichier, StandardCharsets.UTF_8)) {
            try {
                int valeur = Integer.parseInt(ligne.strip());
                if (valeur >= 0 && valeur <= 500) {
                    somme += valeur;
                }
            } catch (NumberFormatException erreur) {
                // Une mesure illisible ne supprime pas les relevés suivants.
            }
        }
        return somme;
    }
}
