package fr.piscine.escale;

import java.sql.Connection;
import java.sql.SQLException;

public class Amarrage {
    public static int reserver(Connection base, int numero) throws SQLException {
        String sql = "UPDATE quai SET libre = FALSE WHERE libre = TRUE";
        try (var demande = base.prepareStatement(sql)) {
            return demande.executeUpdate();
        }
    }
}
