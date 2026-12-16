package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import java.sql.DriverManager;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DepartsTest {
    @Test
    void destinationExacteAvecApostropheEtTri() throws Exception {
        try (var base = DriverManager.getConnection("jdbc:h2:mem:departs")) {
            base.createStatement().execute("CREATE TABLE depart(numero INT, bateau VARCHAR, port VARCHAR)");
            base.createStatement().execute("INSERT INTO depart VALUES (5,'Brise','L''Île'),"
                + "(9,'Halo','Cap'),(2,'Corail','L''Île')");
            assertEquals(List.of("Corail", "Brise"), Departs.chercher(base, "L'Île"));
        }
    }

    @Test
    void portSansDepart() throws Exception {
        try (var base = DriverManager.getConnection("jdbc:h2:mem:vide")) {
            base.createStatement().execute("CREATE TABLE depart(numero INT, bateau VARCHAR, port VARCHAR)");
            base.createStatement().execute("INSERT INTO depart VALUES(5,'Brise','Cap')");
            assertTrue(Departs.chercher(base, "Est").isEmpty());
        }
    }
}
