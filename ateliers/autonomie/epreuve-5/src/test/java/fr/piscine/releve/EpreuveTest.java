package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    @Test void garderLePremierPassageSansTrier() {
        List<String> journal = List.of("Noa", "Kim", "Noa", "noa");
        assertEquals(List.of("Noa", "Kim", "noa"), new Relais().premiersPassages(journal));
    }
    @Test void videEtDeuxAppelsIndependants() {
        Relais relais = new Relais();
        assertTrue(relais.premiersPassages(List.of()).isEmpty());
        var a = relais.premiersPassages(List.of("A", "A"));
        var b = relais.premiersPassages(List.of("B"));
        assertEquals(List.of("A"), a);
        assertEquals(List.of("B"), b);
    }
    @Test void preserverLaSource() {
        var journal = new java.util.ArrayList<>(List.of("Z", "Z", "A"));
        var copie = new Relais().premiersPassages(journal);
        assertNotSame(journal, copie);
        assertEquals(List.of("Z", "Z", "A"), journal);
    }
}
