package fr.piscine.taches;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Path fichier = Path.of("donnees", "taches.csv");
        ServiceTaches service = new ServiceTaches();
        // TODO Chargez les tâches avant la boucle avec votre FichierTaches de l’atelier 6.

        try (Scanner clavier = new Scanner(System.in, StandardCharsets.UTF_8)) {
            System.out.println("Commandes disponibles : ajouter, lister, fait <id>, sauver, quitter");
            while (clavier.hasNextLine()) {
                String commande = clavier.nextLine().strip();
                if (commande.equals("quitter")) {
                    // TODO Sauvegardez avant de sortir.
                    System.out.println("Fin de session.");
                    return;
                } else if (commande.equals("ajouter") && clavier.hasNextLine()) {
                    String titre = clavier.nextLine();
                    // TODO Demandez au service de créer une tâche et affichez son numéro.
                    System.out.println("Titre reçu : " + titre);
                } else if (commande.equals("lister")) {
                    // TODO Affichez les numéros, les titres et les statuts.
                    System.out.println("Liste à compléter.");
                } else {
                    // TODO Traitez aussi les commandes « fait <id> » et « sauver ».
                    System.out.println("Commande non reconnue : " + commande);
                }
            }
        }
    }
}
