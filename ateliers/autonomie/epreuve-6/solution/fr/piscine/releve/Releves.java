package fr.piscine.releve;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class Releves {
    public int total(Path fichier) throws IOException {
        int somme = 0;
        for (String ligne : Files.readAllLines(fichier, StandardCharsets.UTF_8)) {
            try {
                int valeur = Integer.parseInt(ligne.strip());
                if (valeur >= 0 && valeur <= 20) {
                    somme += valeur;
                }
            } catch (NumberFormatException invalide) {
                // Une ligne abîmée ne rend pas les suivantes illisibles.
            }
        }
        return somme;
    }
}
