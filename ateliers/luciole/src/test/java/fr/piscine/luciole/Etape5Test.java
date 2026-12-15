package fr.piscine.luciole;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Etape5Test {
    @Test
    void leRecordResteMemeApresUnScoreInferieur() {
        var essais = List.of(new Resultat("Noa", 100), new Resultat("Noa", 120), new Resultat("Noa", 110));
        assertEquals(List.of(new Resultat("Noa", 120)), Palmares.classer(essais));
    }

    @Test
    void ordreDesScoresEtDepartageAlphabetique() {
        var lea = new Resultat("Lea", 110);
        var alix = new Resultat("Alix", 110);
        var sami = new Resultat("Sami", 120);
        assertEquals(List.of(sami, alix, lea), Palmares.classer(List.of(lea, alix, sami)));
    }

    @Test
    void aucunScoreEtPseudosDistincts() {
        assertTrue(Palmares.classer(List.of()).isEmpty());
        assertEquals(2, Palmares.classer(List.of(new Resultat("Noa", 110), new Resultat("noa", 100))).size());
    }
}
