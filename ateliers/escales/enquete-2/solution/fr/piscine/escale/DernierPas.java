package fr.piscine.escale;

public class DernierPas {
    public static String bilan(boolean auPort, int phares, int energie) {
        if (auPort && phares == 3) {
            return "GAGNÉ";
        }
        if (energie == 0) {
            return "PANNE";
        }
        return "EN MER";
    }
}
