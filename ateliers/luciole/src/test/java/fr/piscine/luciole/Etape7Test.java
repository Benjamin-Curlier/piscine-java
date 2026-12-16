package fr.piscine.luciole;

import org.junit.jupiter.api.Test;
import java.sql.DriverManager;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Etape7Test {
    @Test
    void niLesPartiesEnCoursNiLesDefaites() throws Exception {
        try (var base = DriverManager.getConnection("jdbc:h2:mem:phare")) {
            base.createStatement().execute("CREATE TABLE partie (id INT, pseudo VARCHAR, points INT, gagnee BOOLEAN)");
            // Eve a des points sans victoire. Seule la colonne gagnee décide du classement.
            base.createStatement().execute("INSERT INTO partie VALUES "
                + "(9,'Lise',110,TRUE), (2,'Noa',0,FALSE), (1,'Noa',120,TRUE), (3,'Ali',0,FALSE), "
                + "(5,'Eve',110,FALSE)");
            assertEquals(List.of(new Resultat("Noa", 120), new Resultat("Lise", 110)), Journal.victoires(base));
        }
    }

    @Test
    void tableVide() throws Exception {
        try (var base = DriverManager.getConnection("jdbc:h2:mem:port")) {
            base.createStatement().execute("CREATE TABLE partie (id INT, pseudo VARCHAR, points INT, gagnee BOOLEAN)");
            assertTrue(Journal.victoires(base).isEmpty());
        }
    }
}
