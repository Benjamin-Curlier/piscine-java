package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.*;

class AmarrageTest {
    @Test
    void seuleLaPlaceDemandeeEstOccupee() throws Exception {
        try (var base = DriverManager.getConnection("jdbc:h2:mem:quais")) {
            base.createStatement().execute("CREATE TABLE quai(numero INT PRIMARY KEY, libre BOOLEAN)");
            base.createStatement().execute("INSERT INTO quai VALUES(2,TRUE), (7,TRUE)");
            assertEquals(1, Amarrage.reserver(base, 7));
            assertEquals(0, Amarrage.reserver(base, 7));
            assertEquals(1, Amarrage.reserver(base, 2));
        }
    }

    @Test
    void aucunQuaiDeCeNumero() throws Exception {
        try (var base = DriverManager.getConnection("jdbc:h2:mem:aucun")) {
            base.createStatement().execute("CREATE TABLE quai(numero INT PRIMARY KEY, libre BOOLEAN)");
            base.createStatement().execute("INSERT INTO quai VALUES(2,TRUE)");
            assertEquals(0, Amarrage.reserver(base, 88));
        }
    }
}
