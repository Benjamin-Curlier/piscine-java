package fr.piscine.taches;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Path fichier = Path.of("donnees", "taches.csv");
        FichierTaches stockage = new FichierTaches();
        Chargement chargement;
        try {
            Files.createDirectories(fichier.getParent());
            chargement = stockage.charger(fichier);
        } catch (IOException e) {
            System.out.println("Lecture impossible. Le fichier est conservé. Vérifiez le dossier donnees.");
            return;
        }
        for (int numero : chargement.lignesIgnorees()) {
            System.out.println("Ligne " + numero + " ignorée.");
        }
        ServiceTaches service = new ServiceTaches(chargement);
        try (Scanner clavier = new Scanner(System.in, StandardCharsets.UTF_8)) {
            System.out.println("Commandes disponibles : ajouter, lister, fait <id>, sauver, quitter");
            while (clavier.hasNextLine()) {
                String commande = clavier.nextLine().strip();
                try {
                    if (commande.equals("ajouter")) {
                        System.out.println("Titre de la tâche ?");
                        if (!clavier.hasNextLine()) return;
                        Tache nouvelle = service.ajouter(clavier.nextLine());
                        System.out.println("Tâche " + nouvelle.id() + " créée.");
                    } else if (commande.equals("lister")) {
                        for (Tache t : service.lister()) {
                            System.out.println(t.id() + " | " + t.titre() + " | " + t.statut());
                        }
                    } else if (commande.startsWith("fait ")) {
                        service.terminer(Long.parseLong(commande.substring(5).strip()));
                    } else if (commande.equals("sauver") || commande.equals("quitter")) {
                        stockage.sauver(fichier, service.lister());
                        System.out.println("Tâches enregistrées.");
                        if (commande.equals("quitter")) return;
                    } else {
                        System.out.println("Commande inconnue. Essayez lister ou fait 1.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Indiquez un nombre après fait.");
                } catch (IllegalArgumentException | TacheIntrouvableException | IllegalStateException e) {
                    System.out.println(e.getMessage());
                } catch (IOException e) {
                    System.out.println("Sauvegarde impossible. Vérifiez les droits puis réessayez.");
                }
            }
        }
    }
}
