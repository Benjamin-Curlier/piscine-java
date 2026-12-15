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
            Resultat precedent = meilleurs.get(resultat.pseudo());
            if (precedent == null || resultat.points() > precedent.points()) {
                meilleurs.put(resultat.pseudo(), resultat);
            }
        }

        List<Resultat> classement = new ArrayList<>(meilleurs.values());
        classement.sort(Comparator.comparingInt(Resultat::points).reversed()
            .thenComparing(Resultat::pseudo));
        return classement;
    }
}
