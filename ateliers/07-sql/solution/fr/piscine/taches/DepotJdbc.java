package fr.piscine.taches;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DepotJdbc {
    private final Connection connexion;

    public DepotJdbc(Connection connexion) {
        this.connexion = connexion;
    }

    public long ajouter(String titre) throws SQLException {
        String sql = "INSERT INTO tache (titre, statut) VALUES (?, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            requete.setString(1, titre);
            requete.setString(2, Statut.A_FAIRE.name());
            requete.executeUpdate();
            try (ResultSet cles = requete.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new SQLException("La base n’a renvoyé aucun identifiant");
                }
                return cles.getLong(1);
            }
        }
    }

    public List<Tache> lister(Statut statut) throws SQLException {
        List<Tache> taches = new ArrayList<>();
        String sql = "SELECT id, titre, statut FROM tache WHERE statut = ? ORDER BY id";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setString(1, statut.name());
            try (ResultSet lignes = requete.executeQuery()) {
                while (lignes.next()) {
                    taches.add(lire(lignes));
                }
            }
        }
        return taches;
    }

    private Tache lire(ResultSet ligne) throws SQLException {
        return new Tache(ligne.getLong("id"), ligne.getString("titre"),
            Statut.valueOf(ligne.getString("statut")));
    }

    public int terminer(long id) throws SQLException {
        String sql = "UPDATE tache SET statut = ? WHERE id = ?";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setString(1, Statut.FAITE.name());
            requete.setLong(2, id);
            return requete.executeUpdate();
        }
    }
}
