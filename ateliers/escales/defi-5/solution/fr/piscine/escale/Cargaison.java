package fr.piscine.escale;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Cargaison {
    public static List<String> charger(List<String> lectures) {
        Set<String> vus = new HashSet<>();
        List<String> cale = new ArrayList<>();
        for (String reference : lectures) {
            if (vus.add(reference)) {
                cale.add(reference);
            }
        }
        return cale;
    }
}
