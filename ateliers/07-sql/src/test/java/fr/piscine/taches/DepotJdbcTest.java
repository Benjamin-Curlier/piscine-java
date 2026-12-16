package fr.piscine.taches;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DepotJdbcTest {
    private Connection connexion;
    private DepotJdbc depot;

    @BeforeEach
    void ouvrirUneBaseVide() throws SQLException {
        connexion = DriverManager.getConnection("jdbc:h2:mem:;INIT=RUNSCRIPT FROM 'classpath:schema.sql'");
        // Avec cet index, H2 rend les lignes dans l’ordre des titres si la requête ne demande aucun tri.
        try (var requete = connexion.createStatement()) {
            requete.execute("CREATE INDEX tache_statut_titre ON tache (statut, titre)");
        }
        depot = new DepotJdbc(connexion);
    }

    @AfterEach
    void fermer() throws SQLException {
        if (connexion != null) {
            connexion.close();
        }
    }

    @Test
    void sansTacheLaListeEstVide() throws SQLException {
        assertTrue(depot.lister(Statut.A_FAIRE).isEmpty());
    }

    @Test
    void retrouveLesTitresEtLesIdentifiantsDansLOrdre() throws SQLException {
        long a = depot.ajouter("Lire l'article");
        long b = depot.ajouter("L’équipe d’Ana");
        long c = depot.ajouter("Appeler Zoé");
        assertNotEquals(a, b);
        assertEquals(List.of(new Tache(a, "Lire l'article", Statut.A_FAIRE),
            new Tache(b, "L’équipe d’Ana", Statut.A_FAIRE), new Tache(c, "Appeler Zoé", Statut.A_FAIRE)),
            depot.lister(Statut.A_FAIRE), "Les tâches à faire doivent suivre les identifiants croissants.");
    }

    @Test
    void terminerNeChangeQueLaLigneDemandee() throws SQLException {
        long a = depot.ajouter("Lire");
        long b = depot.ajouter("Tester");
        assertEquals(1, depot.terminer(b));
        assertEquals(List.of(new Tache(a, "Lire", Statut.A_FAIRE)), depot.lister(Statut.A_FAIRE));
        assertEquals(List.of(new Tache(b, "Tester", Statut.FAITE)), depot.lister(Statut.FAITE));
    }

    @Test
    void unNumeroInconnuNeModifieRien() throws SQLException {
        depot.ajouter("Lire");
        assertEquals(0, depot.terminer(999));
        assertEquals(1, depot.lister(Statut.A_FAIRE).size());
    }

    @Test
    void laBaseRefuseUnStatutInconnu() throws SQLException {
        try (var requete = connexion.createStatement()) {
            assertThrows(SQLException.class, () -> requete.executeUpdate(
                "INSERT INTO tache (titre, statut) VALUES ('Test', 'INCONNU')"));
        }
    }
}
