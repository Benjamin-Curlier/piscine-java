package fr.piscine.taches;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class TacheTest {
    @Test
    void terminerConserveLeTitreEtLIdentifiant() {
        Tache initiale = new Tache(7, "Lire", Statut.A_FAIRE);
        Tache resultat = initiale.terminer();
        assertEquals(new Tache(7, "Lire", Statut.FAITE), resultat);
        assertEquals(Statut.A_FAIRE, initiale.statut());
    }

    @Test
    void terminerDeuxFoisDonneLeMemeResultat() {
        Tache faite = new Tache(2, "Tester", Statut.FAITE);
        assertEquals(faite, faite.terminer());
    }

    @Test
    void deuxTachesDeMemeTitreRestentDistinctes() {
        Tache a = new Tache(2, "Lire", Statut.A_FAIRE);
        Tache b = new Tache(7, "Lire", Statut.A_FAIRE);
        assertNotEquals(a, b);
        a.terminer();
        assertEquals(Statut.A_FAIRE, b.statut());
    }
}
