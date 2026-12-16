package fr.piscine.releve;

import java.sql.Connection;
import java.sql.SQLException;

public class Inventaire {
    public int unites(Connection base, String quai) throws SQLException {
        String sql = "SELECT COALESCE(SUM(quantite), 0) FROM stock WHERE quai = ? AND disponible = TRUE";
        try (var requete = base.prepareStatement(sql)) {
            requete.setString(1, quai);
            try (var lignes = requete.executeQuery()) {
                lignes.next();
                return lignes.getInt(1);
            }
        }
    }
}
