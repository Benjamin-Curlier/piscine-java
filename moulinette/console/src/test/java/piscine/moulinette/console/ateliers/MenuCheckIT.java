package piscine.moulinette.console.ateliers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Le contrôle du projet individuel joue ses scénarios sur un menu minimal écrit pour le test. */
@Tag("tools")
@DisplayName("MenuCheck — scénarios du menu CSV")
class MenuCheckIT {
    private static final String MENU = """
        package fr.piscine.taches;

        import java.nio.file.*;
        import java.util.*;

        public class Main {
            public static void main(String[] args) throws Exception {
                Path csv = Path.of("donnees/taches.csv");
                Map<Long, String[]> taches = new LinkedHashMap<>();
                if (Files.exists(csv)) {
                    List<String> lignes = Files.readAllLines(csv);
                    for (int i = 0; i < lignes.size(); i++) {
                        String[] champs = lignes.get(i).split(",");
                        if (champs.length == 3 && champs[0].matches("\\\\d+")) taches.put(Long.parseLong(champs[0]), champs);
                        else System.out.println("SIGNALEMENT");
                    }
                }
                Scanner clavier = new Scanner(System.in);
                while (clavier.hasNextLine()) {
                    String commande = clavier.nextLine();
                    if (commande.equals("ajouter")) {
                        long id = taches.keySet().stream().mapToLong(Long::longValue).max().orElse(0) + 1;
                        taches.put(id, new String[] {String.valueOf(id), clavier.nextLine(), "A_FAIRE"});
                    } else if (commande.startsWith("fait ")) {
                        String[] tache = taches.get(Long.parseLong(commande.substring(5)));
                        if (tache == null) System.out.println("Tâche introuvable pour le numéro " + commande.substring(5) + ".");
                        else tache[2] = "FAITE";
                    } else if (commande.equals("lister")) {
                        taches.values().forEach(t -> System.out.println(String.join(" | ", t)));
                    } else if (commande.equals("sauver") || commande.equals("quitter")) {
                        Files.createDirectories(csv.getParent());
                        Files.write(csv, taches.values().stream().map(t -> String.join(",", t)).toList());
                        if (commande.equals("quitter")) return;
                    }
                }
            }
        }
        """;

    @Test
    @DisplayName("un menu complet réussit les quatre scénarios")
    void menuComplet(@TempDir Path project) throws IOException {
        write(project, MENU.replace("\"SIGNALEMENT\"", "\"Ligne \" + (i + 1) + \" ignorée.\""));

        var result = MenuCheck.check(project);

        assertThat(result.output()).startsWith("4/4 scénarios réussis.\n");
        assertThat(result.exitCode()).isZero();
    }

    @Test
    @DisplayName("une ligne abîmée non signalée arrête le contrôle au deuxième scénario")
    void ligneNonSignalee(@TempDir Path project) throws IOException {
        write(project, MENU);

        var result = MenuCheck.check(project);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith("1/4 scénarios réussis.\n")
            .contains("Deux titres identiques ont deux numéros.", "Signalez la ligne 2 illisible au chargement");
    }

    @Test
    @DisplayName("une erreur de compilation est rapportée sans jouer de scénario")
    void compilation(@TempDir Path project) throws IOException {
        write(project, MENU.replace("public class Main {", "public class Main { oups"));

        var result = MenuCheck.check(project);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith("Compilation interrompue.\n").contains("Main.java");
        assertThat(project.resolve("donnees")).doesNotExist();
    }

    private static void write(Path project, String source) throws IOException {
        Path file = project.resolve("src/main/java/fr/piscine/taches/Main.java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
    }
}
