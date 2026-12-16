package fr.piscine.taches;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FichierTaches {
    public Chargement charger(Path fichier) throws IOException {
        List<Tache> taches = new ArrayList<>();
        List<Integer> erreurs = new ArrayList<>();
        Set<Long> numeros = new HashSet<>();
        long maximum = 0;
        if (Files.notExists(fichier)) {
            return new Chargement(taches, erreurs, 1);
        }

        List<String> lignes = new ArrayList<>(Files.readAllLines(fichier, StandardCharsets.UTF_8));
        // Excel ou le Bloc-notes peuvent placer une marque invisible (BOM) avant la première ligne.
        if (!lignes.isEmpty() && lignes.getFirst().startsWith("\uFEFF")) {
            lignes.set(0, lignes.getFirst().substring(1));
        }
        for (int i = 0; i < lignes.size(); i++) {
            try {
                Tache tache = decoder(lignes.get(i));
                if (!numeros.add(tache.id())) {
                    erreurs.add(i + 1);
                    continue;
                }
                taches.add(tache);
                maximum = Math.max(maximum, tache.id());
            } catch (IllegalArgumentException e) {
                erreurs.add(i + 1);
            }
        }
        return new Chargement(taches, erreurs, maximum + 1);
    }

    private Tache decoder(String ligne) {
        String[] champs = ligne.split(",", -1);
        if (champs.length != 3 || champs[1].isBlank()) {
            throw new IllegalArgumentException("Ligne ou titre incorrect");
        }
        long id = Long.parseLong(champs[0]);
        if (id <= 0 || id == Long.MAX_VALUE) {
            throw new IllegalArgumentException("Numéro hors limites");
        }
        return new Tache(id, champs[1], Statut.valueOf(champs[2]));
    }

    public void sauver(Path fichier, List<Tache> taches) throws IOException {
        List<String> lignes = new ArrayList<>();
        for (Tache tache : taches) {
            String titre = tache.titre();
            if (titre.isBlank() || titre.contains(",") || titre.contains("\r") || titre.contains("\n")) {
                throw new IllegalArgumentException("Titre incompatible avec le format du fichier");
            }
            lignes.add(tache.id() + "," + titre + "," + tache.statut());
        }
        Files.write(fichier, lignes, StandardCharsets.UTF_8);
    }
}
