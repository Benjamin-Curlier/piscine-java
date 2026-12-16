package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = EpreuveTest.Application.class,
    properties = "spring.datasource.url=jdbc:h2:mem:releve;DB_CLOSE_DELAY=-1")
class EpreuveTest {
    @SpringBootApplication
    static class Application {}

    @Autowired TableGardes table;

    @Test void distinguerPhareEtStatut() {
        table.save(new Garde("Aube", false));
        table.save(new Garde("Aube", false));
        table.save(new Garde("Aube", true));
        table.save(new Garde("aube", false));
        assertEquals(2, table.ouvertes("Aube"));
        assertEquals(1, table.ouvertes("aube"));
        assertEquals(0, table.ouvertes("Brume"));
    }
    @Test void relireApresModification() {
        Garde garde = table.save(new Garde("Est", false));
        assertEquals(1, table.ouvertes("Est"));
        garde.terminer();
        table.saveAndFlush(garde);
        assertEquals(0, table.ouvertes("Est"));
    }
}
