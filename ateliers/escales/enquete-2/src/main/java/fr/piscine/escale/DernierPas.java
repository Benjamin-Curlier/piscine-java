package fr.piscine.escale;

public class DernierPas {
    public static String bilan(boolean auPort, int phares, int energie) {
        if (energie == 0) {
            return "PANNE";
        }
        if (auPort && phares == 3) {
            return "GAGNÉ";
        }
        return "EN MER";
    }
}
