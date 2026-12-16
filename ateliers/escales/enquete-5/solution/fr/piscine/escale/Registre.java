package fr.piscine.escale;

import java.util.List;

public class Registre {
    public static boolean inscrit(List<String> passagers, String pseudo) {
        for (String nom : passagers) {
            if (nom.equals(pseudo)) {
                return true;
            }
        }
        return false;
    }
}
