package fr.piscine.luciole;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class Journal {
    public static List<Resultat> victoires(Connection base) throws SQLException {
        String sql = "SELECT pseudo, points FROM partie WHERE gagnee = TRUE ORDER BY id";
        List<Resultat> historique = new ArrayList<>();
        try (var requete = base.prepareStatement(sql); var lignes = requete.executeQuery()) {
            while (lignes.next()) {
                historique.add(new Resultat(lignes.getString("pseudo"), lignes.getInt("points")));
            }
        }
        return historique;
    }
}
