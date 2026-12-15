package fr.piscine.escale;

import java.sql.Connection;
import java.sql.SQLException;

public class Amarrage {
    public static int reserver(Connection base, int numero) throws SQLException {
        String sql = "UPDATE quai SET libre = FALSE WHERE libre = TRUE AND numero = ?";
        try (var demande = base.prepareStatement(sql)) {
            demande.setInt(1, numero);
            return demande.executeUpdate();
        }
    }
}
