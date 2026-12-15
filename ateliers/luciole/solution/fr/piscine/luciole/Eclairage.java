package fr.piscine.luciole;

public class Eclairage {
    // La chaîne garde les lettres des phares dans l’ordre des visites.
    public static String apres(String phares, int position) {
        int[] cases = {15, 2, 19};
        String[] lettres = {"A", "B", "C"};
        for (int i = 0; i < cases.length; i++) {
            if (cases[i] == position && !phares.contains(lettres[i])) {
                return phares + lettres[i];
            }
        }
        return phares;
    }
}
