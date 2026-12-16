package fr.piscine.taches;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitresTest {
    @Test
    void accepteUnTitreLisible() {
        assertTrue(Titres.titreValide("Lire"));
    }

    @Test
    void refuseLeTexteVide() {
        assertFalse(Titres.titreValide(""));
    }

    @Test
    void refuseUnTitreComposeDEspaces() {
        assertFalse(Titres.titreValide("   "), "Trois espaces ne décrivent aucune tâche");
    }

    // À vous d’écrire un test pour "  Lire  ".
}
