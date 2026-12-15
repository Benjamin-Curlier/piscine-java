package fr.piscine.escale;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class Departs {
    public static List<String> chercher(Connection base, String port) throws SQLException {
        List<String> bateaux = new ArrayList<>();
        // TODO Filtrez, triez et associez le port au paramètre de la requête.
        String sql = "SELECT bateau FROM depart";
        try (var demande = base.prepareStatement(sql)) {
            try (var lignes = demande.executeQuery()) {
                while (lignes.next()) {
                    bateaux.add(lignes.getString("bateau"));
                }
            }
        }
        return bateaux;
    }
}
