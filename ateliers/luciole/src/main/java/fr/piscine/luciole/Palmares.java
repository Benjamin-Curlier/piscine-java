package fr.piscine.luciole;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Palmares {
    public static List<Resultat> classer(List<Resultat> victoires) {
        Map<String, Resultat> meilleurs = new HashMap<>();
        for (Resultat resultat : victoires) {
            // TODO Conservez le meilleur résultat de chaque pseudo exact.
        }

        List<Resultat> classement = new ArrayList<>(meilleurs.values());
        classement.sort(Comparator.comparingInt(Resultat::points).reversed()
            .thenComparing(Resultat::pseudo));
        return classement;
    }
}
