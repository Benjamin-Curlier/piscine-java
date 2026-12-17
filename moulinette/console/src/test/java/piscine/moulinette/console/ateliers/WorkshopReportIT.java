package piscine.moulinette.console.ateliers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import piscine.moulinette.console.Mode;
import piscine.moulinette.console.commands.AtelierCommand;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.console.git.FakeGitClient;
import piscine.moulinette.console.repl.ReplContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Atelier 3 vérifié par la vraie commande, avec Maven et Surefire : arrêt de Java, test fourni, compilation. */
@Tag("tools")
@DisplayName("WorkshopReport — atelier 3 vérifié par Maven")
class WorkshopReportIT {
    private static final Path LAB = Path.of("ateliers/03-titres");
    private static final String MAIN = "src/main/java/fr/piscine/taches/Titres.java";
    private static final String TEST = "src/test/java/fr/piscine/taches/TitresTest.java";
    private Path content;
    @TempDir Path workspace;

    @BeforeEach
    void atelier() throws IOException {
        content = ReferenceTestsTest.repository();
        assumeTrue(Files.isRegularFile(content.resolve(LAB).resolve("pom.xml")), "atelier 3 absent");
        assumeTrue(Files.isRegularFile(content.resolve(".mvn/wrapper/maven-wrapper.jar")), "Maven Wrapper absent");
        copy(content.resolve(LAB), workspace.resolve(LAB));
    }

    @Test
    @DisplayName("System.exit dans la méthode testée : le message des escales, sans le détail de Surefire")
    void arretDeJava() throws IOException {
        Files.writeString(lab(MAIN), Files.readString(lab(MAIN))
            .replace("return !titre.isEmpty();", "if (titre.isBlank()) System.exit(0);\n        return !titre.isEmpty();"));

        var result = check();

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("Les tests se sont arrêtés avant leur verdict : votre code a arrêté Java "
            + "(appel à System.exit, mémoire épuisée ou plantage).\n"
            + "Arrêt pendant les tests de TitresTest.java.\n"
            + "Retirez les appels à System.exit et vérifiez qu’aucune boucle ne remplit la mémoire, puis relancez.\n");
        assertThat(workspace.resolve(".piscine/ateliers/3.ok")).doesNotExist();
    }

    @Test
    @DisplayName("TitresTest.java modifié et test fourni en échec : le bilan ne se lit pas comme une réussite")
    void testFourniEnEchec() throws IOException {
        Files.writeString(lab(TEST), Files.readString(lab(TEST))
            .replace("assertFalse(Titres.titreValide(\"   \"), \"Trois espaces ne décrivent aucune tâche\");",
                "assertTrue(Titres.titreValide(\"   \"));")
            .replace("    // À vous d’écrire un test pour \"  Lire  \".\n",
                "    @Test\n    void accepteUnTitreEntoureDEspaces() {\n        assertTrue(Titres.titreValide(\"  Lire  \"));\n    }\n"));

        var result = check();

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("Vos tests : 4/4 réussis, mais un test fourni échoue.\n"
            + "Vous avez modifié TitresTest.java : c’est permis, mais la version fournie de ce fichier "
            + "s’exécute aussi, et elle échoue :\n"
            + "• refuseUnTitreComposeDEspaces\n"
            + "  Trois espaces ne décrivent aucune tâche\n"
            + "  attendu : false\n"
            + "  obtenu  : true\n"
            + "Le test fourni reste exigé. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("erreur de compilation : l’erreur de javac dans le fichier du stagiaire, sans l’aide de Maven")
    void compilation() throws IOException {
        Files.writeString(lab(MAIN), Files.readString(lab(MAIN)).replace("titre.isEmpty()", "titre.estVide()"));

        var result = check();

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("Vérification interrompue. Lisez la première erreur. "
            + "Vérifiez le fichier, le numéro de ligne et les outils disponibles.\n"
            + "[ERROR] COMPILATION ERROR :\n"
            + "[ERROR] " + lab(MAIN) + ":[6,22] cannot find symbol\n"
            + "[ERROR]   symbol:   method estVide()\n"
            + "[ERROR]   location: variable titre of type java.lang.String\n");
    }

    private CommandResult check() {
        return new AtelierCommand(content).execute(new ReplContext(workspace, new FakeGitClient(), null, Mode.LOCAL),
            List.of("3"));
    }

    private Path lab(String file) {
        return workspace.resolve(LAB).resolve(file);
    }

    private static void copy(Path source, Path target) throws IOException {
        try (Stream<Path> walk = Files.walk(source)) {
            for (Path file : walk.toList()) {
                Path relative = source.relativize(file);
                if (relative.startsWith("solution") || relative.startsWith("target")) continue;
                Path destination = target.resolve(relative.toString());
                if (Files.isDirectory(file)) Files.createDirectories(destination);
                else Files.copy(file, destination);
            }
        }
    }
}
