package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    private Connection ouvrir() throws SQLException {
        Connection base = DriverManager.getConnection("jdbc:h2:mem:");
        try (var sql = base.createStatement()) {
            sql.execute("CREATE TABLE stock(quai VARCHAR, quantite INT, disponible BOOLEAN)");
            sql.execute("INSERT INTO stock VALUES ('Est', 4, TRUE), ('Est', 7, TRUE), ('Est', 9, FALSE), "
                + "('L''île', 8, TRUE), ('Ouest', 3, FALSE)");
        }
        return base;
    }

    @Test void sommeParQuaiEtDisponibilite() throws SQLException {
        try (var base = ouvrir()) {
            assertEquals(11, new Inventaire().unites(base, "Est"));
            assertFalse(base.isClosed());
            assertEquals(8, new Inventaire().unites(base, "L'île"));
        }
    }
    @Test void sansLigneOuSansLotDisponible() throws SQLException {
        try (var base = ouvrir()) {
            assertEquals(0, new Inventaire().unites(base, "Ouest"));
            assertEquals(0, new Inventaire().unites(base, "Sud"));
        }
    }
}
