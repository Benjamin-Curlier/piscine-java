package fr.piscine.escale;

public class Manifeste {
    public static boolean valide(String ligne) {
        String[] champs = ligne.split(",", -1);
        return champs.length == 2 && !champs[0].isBlank() && !champs[1].isBlank();
    }
}
