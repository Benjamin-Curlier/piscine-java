package fr.piscine.escale;

public class Ravitaillement {
    public static int remplir(int energie, int bidons) {
        while (energie < 20 && bidons > 0) {
            energie = energie + 3;
            bidons--;
        }
        if (energie > 20) {
            energie = 20;
        }
        return energie;
    }
}
