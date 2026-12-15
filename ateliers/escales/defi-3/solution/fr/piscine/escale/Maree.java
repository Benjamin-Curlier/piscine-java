package fr.piscine.escale;

public class Maree {
    public static int ouverture(int[] hauteurs, int seuil) {
        for (int i = 0; i < hauteurs.length; i++) {
            if (hauteurs[i] >= seuil) {
                return i;
            }
        }
        return -1;
    }
}
