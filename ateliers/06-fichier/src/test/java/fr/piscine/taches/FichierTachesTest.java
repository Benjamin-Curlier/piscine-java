package fr.piscine.taches;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class FichierTachesTest {
    @TempDir Path dossier;
    private final FichierTaches stockage = new FichierTaches();

    @Test
    void premierLancementSansFichier() throws IOException {
        var resultat = stockage.charger(dossier.resolve("absent.csv"));
        assertTrue(resultat.taches().isEmpty());
        assertEquals(1, resultat.prochainId());
    }

    @Test
    void continueApresUneErreurEtReprendAuMaximumPlusUn() throws IOException {
        Path csv = dossier.resolve("taches.csv");
        Files.write(csv, List.of("7,Écrire,FAITE", "8,Erreur,", "2,Lire,A_FAIRE", "2,Copie,FAITE",
            "x,Illisible,FAITE", "9,Champ,FAITE,", "11,  ,FAITE"), StandardCharsets.UTF_8);
        var resultat = stockage.charger(csv);
        assertEquals(List.of(2, 4, 5, 6, 7), resultat.lignesIgnorees());
        assertEquals(List.of(new Tache(7, "Écrire", Statut.FAITE), new Tache(2, "Lire", Statut.A_FAIRE)),
            resultat.taches());
        assertEquals(8, resultat.prochainId());
    }

    /** Un fichier FichierTaches.java commencé avec une version précédente n’a pas encore ce retrait. */
    private static final String MARQUE_EXCEL = "La première ligne commence par une marque invisible (BOM) "
        + "qu’Excel ou le Bloc-notes ajoutent parfois au début d’un fichier. Retirez-la avant de lire le numéro. "
        + "Dans la méthode charger, juste après la ligne qui appelle Files.readAllLines, ajoutez :\n"
        + "    if (!lignes.isEmpty() && lignes.getFirst().startsWith(\"\\uFEFF\"))\n"
        + "        lignes.set(0, lignes.getFirst().substring(1));\n";

    @Test
    void ignoreLaMarqueInvisibleAjouteeParExcel() throws IOException {
        Path csv = dossier.resolve("taches.csv");
        Files.writeString(csv, "\uFEFF7,Écrire,FAITE\r\n2,Lire,A_FAIRE\r\n", StandardCharsets.UTF_8);
        var resultat = stockage.charger(csv);
        // Tant que la boucle de lecture reste à écrire, la ligne 2 manque aussi : la marque n’est pas en cause.
        String message = resultat.taches().contains(new Tache(2, "Lire", Statut.A_FAIRE)) ? MARQUE_EXCEL : null;
        assertEquals(List.of(), resultat.lignesIgnorees(), message);
        // Sans message ici : la moulinette coupe le texte à 500 caractères et masquerait la liste obtenue.
        assertEquals(List.of(new Tache(7, "Écrire", Statut.FAITE), new Tache(2, "Lire", Statut.A_FAIRE)),
            resultat.taches());
    }

    @Test
    void ecrirePuisRelireAvecLesAccents() throws IOException {
        Path csv = dossier.resolve("taches.csv");
        List<Tache> taches = List.of(new Tache(7, "Vérifier l'école", Statut.A_FAIRE));
        stockage.sauver(csv, taches);
        assertEquals(taches, new FichierTaches().charger(csv).taches());
    }
}
