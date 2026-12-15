package fr.piscine.luciole;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Scanner;

/** Un même moteur pour la console, le plateau local et le contrôleur Spring. */
public class ConsoleLuciole {
    public static void main(String[] args) throws IOException {
        Traversee jeu = Traversee.depart();
        if (args.length == 2 && "--trajet".equals(args[0])) {
            for (char cap : args[1].toCharArray()) {
                jeu = jeu.avancer(String.valueOf(cap));
            }
            System.out.println(jeu.position() + "|" + jeu.energie() + "|" + jeu.phares() + "|"
                + jeu.gagnee() + "|" + jeu.finie() + "|" + jeu.points());
            System.out.println(Depart.NOM);
            return;
        }
        System.out.println("Cap Luciole · " + Depart.NOM);
        System.out.println("Visitez les phares A, B et C puis revenez au port P.");
        System.out.println("N nord | E est | S sud | O ouest | Q quitter | # récif | @ bateau");
        boolean enregistrer = args.length == 2 && "--carnet".equals(args[0]);
        if (enregistrer && !Resultat.pseudoValide(args[1])) {
            System.out.println("Choisissez un pseudo de 2 à 16 lettres ou chiffres.");
            return;
        }
        Scanner clavier = new Scanner(System.in);
        dessiner(jeu);
        while (!jeu.finie() && clavier.hasNextLine()) {
            String cap = clavier.nextLine().strip().toUpperCase(Locale.ROOT);
            if ("Q".equals(cap)) {
                return;
            }
            Traversee suivante = jeu.avancer(cap);
            if (suivante.equals(jeu)) {
                System.out.println("Cap impossible. La réserve est intacte.");
            }
            jeu = suivante;
            dessiner(jeu);
        }
        if (jeu.gagnee()) {
            System.out.println("Retour au port avec " + jeu.points() + " points.");
            if (enregistrer) {
                Files.createDirectories(Path.of("donnees"));
                Path fichier = Path.of("donnees", "scores.csv");
                Carnet.ajouter(fichier, new Resultat(args[1], jeu.points()));
                for (Resultat resultat : Palmares.classer(Carnet.lire(fichier))) {
                    System.out.println(resultat.pseudo() + " · " + resultat.points());
                }
            }
        } else if (jeu.finie()) {
            System.out.println("Réserve épuisée. Essayez un trajet plus court.");
        }
    }

    private static void dessiner(Traversee jeu) {
        String carte = "..B.." + "....." + ".#.#." + "A...C" + "..P..";
        for (int i = 0; i < carte.length(); i++) {
            System.out.print(i == jeu.position() ? '@' : carte.charAt(i));
            System.out.print(i % 5 == 4 ? "\n" : " ");
        }
        System.out.println("Énergie " + jeu.energie() + " · Phares " + jeu.phares());
    }
}
