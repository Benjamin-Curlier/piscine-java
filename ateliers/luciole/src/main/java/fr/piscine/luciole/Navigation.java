package fr.piscine.luciole;

public class Navigation {
    // Les cases sont numérotées de 0 à 24, ligne par ligne.
    public static int destination(int position, String cap) {
        int cible = position;
        if ("N".equals(cap) && position >= 5) {
            cible = position - 5;
        }
        // TODO Ajoutez le sud, l’est et l’ouest. Restez sur la carte.

        if (cible == 11 || cible == 13) {
            return position; // Deux récifs infranchissables.
        }
        return cible;
    }
}
