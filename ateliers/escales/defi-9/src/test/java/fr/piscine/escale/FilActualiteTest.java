package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = FilActualiteTest.Application.class,
    properties = "spring.datasource.url=jdbc:h2:mem:defi9;DB_CLOSE_DELAY=-1")
class FilActualiteTest {
    @SpringBootApplication
    static class Application {}

    @Autowired FilActualite fil;
    @Autowired TableAvis table;

    private Long publier(String port) {
        Avis avis = new Avis(port);
        avis.publier();
        return table.save(avis).getId();
    }

    @Test
    void brumeDansLeBonOrdreSansLesBrouillons() {
        Long premier = publier("Brume");
        publier("brume");
        Long dernier = publier("Brume");
        table.save(new Avis("Brume"));
        publier("Aube");
        assertEquals(java.util.List.of(dernier, premier), fil.numeros("Brume"));
    }

    @Test
    void portVideEtBrouillonSeul() {
        table.save(new Avis("Seul"));
        assertTrue(fil.numeros("Seul").isEmpty());
        assertTrue(fil.numeros("Inconnu").isEmpty());
    }
}
