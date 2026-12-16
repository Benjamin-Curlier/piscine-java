package fr.piscine.escale;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class Departs {
    public static List<String> chercher(Connection base, String port) throws SQLException {
        List<String> bateaux = new ArrayList<>();
        String sql = "SELECT bateau FROM depart WHERE port = ? ORDER BY numero";
        try (var demande = base.prepareStatement(sql)) {
            demande.setString(1, port);
            try (var lignes = demande.executeQuery()) {
                while (lignes.next()) {
                    bateaux.add(lignes.getString("bateau"));
                }
            }
        }
        return bateaux;
    }
}
