package fr.piscine.luciole;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class Etape4Test {
    @Test
    void aucunCoutSiLeMouvementEstBloque() {
        var port = Traversee.depart();
        assertEquals(port, port.avancer("S"));
        var bateau = new Traversee(12, 4, "B");
        assertEquals(bateau, bateau.avancer("E"));
    }

    @Test
    void uneNouvellePositionConserveLAncienne() {
        var avant = new Traversee(20, 10, "C");
        assertEquals(new Traversee(15, 9, "CA"), avant.avancer("N"));
        assertEquals(10, avant.energie());
    }

    @Test
    void dernierCoupAuPortEtFinDefinitive() {
        var retour = new Traversee(21, 1, "CAB").avancer("E");
        assertTrue(retour.gagnee(), "Le retour au port est prioritaire sur la panne.");
        assertEquals(100, retour.points());
        assertEquals(retour, retour.avancer("N"));
        var panne = new Traversee(3, 0, "C");
        assertEquals(panne, panne.avancer("O"));
        assertFalse(panne.gagnee());
    }

    @Test
    void unePartieCompleteVautCentVingtPoints() {
        var etat = Traversee.depart();
        for (String cap : "OONNNNEEEESSSSOO".split("")) {
            etat = etat.avancer(cap);
        }
        assertEquals(120, etat.points(), "Vérifiez aussi les missions 1 à 3.");
    }
}
