package fr.piscine.escale;

public class Veille {
    public static int compter(boolean[] lampes) {
        int total = 0;
        for (int i = 0; i < lampes.length - 1; i++) {
            if (lampes[i]) {
                total++;
            }
        }
        return total;
    }
}
