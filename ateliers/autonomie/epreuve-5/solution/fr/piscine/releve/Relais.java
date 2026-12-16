package fr.piscine.releve;

import java.util.ArrayList;
import java.util.List;

public class Relais {
    public List<String> premiersPassages(List<String> journal) {
        List<String> resultat = new ArrayList<>();
        for (String nom : journal) {
            if (!resultat.contains(nom)) {
                resultat.add(nom);
            }
        }
        return resultat;
    }
}
