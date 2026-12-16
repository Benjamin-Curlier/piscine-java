package fr.piscine.luciole;

public class Navigation {
    // Les cases sont numérotées de 0 à 24, ligne par ligne.
    public static int destination(int position, String cap) {
        int cible = position;
        if ("N".equals(cap) && position >= 5) {
            cible = position - 5;
        }
        if ("S".equals(cap) && position < 20) {
            cible = position + 5;
        }
        if ("E".equals(cap) && position % 5 < 4) {
            cible = position + 1;
        }
        if ("O".equals(cap) && position % 5 > 0) {
            cible = position - 1;
        }

        if (cible == 11 || cible == 13) {
            return position; // Deux récifs infranchissables.
        }
        return cible;
    }
}
