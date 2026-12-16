package piscine.moulinette.console.ateliers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Missions 1 à 6 et escales 1 à 6 sur le vrai contenu, compilées et testées sans Maven. */
@Tag("tools")
@DisplayName("EarlyCheck — tests du stagiaire, tests d’origine et classes ajoutées")
class EarlyCheckIT {
    private static final Path GAME = Path.of("ateliers/luciole");
    private static final String MAIN = "src/main/java/" + Mission.PACKAGE;
    private static final String TESTS = "src/test/java/" + Mission.PACKAGE;
    private Path content;
    @TempDir Path workspace;

    @BeforeEach
    void contenu() throws IOException {
        content = ReferenceTestsTest.repository();
        assumeTrue(Files.isRegularFile(content.resolve(GAME).resolve("pom.xml")), "contenu du jeu absent");
        copy(content.resolve(GAME), workspace.resolve(GAME));
    }

    @Test
    @DisplayName("une classe d’aide créée par le stagiaire est compilée, une mission future ne bloque pas")
    void classeAjoutee() throws IOException {
        Files.writeString(game(MAIN + "Depart.java"), solution("Depart").replace("= 20;", "= Reglages.RESERVE;"));
        Files.writeString(game(MAIN + "Reglages.java"),
            "package fr.piscine.luciole;\n\nclass Reglages {\n    static final int RESERVE = 20;\n}\n");
        Files.writeString(game(MAIN + "Navigation.java"), "package fr.piscine.luciole;\nclass Navigation { en cours\n");

        var result = EarlyCheck.verify(new Mission("luciole", 1), content, workspace);

        assertThat(result.output()).isEqualTo("2/2 tests réussis.\n");
        assertThat(result.exitCode()).isZero();
        try (var jar = new JarFile(workspace.resolve(".piscine/luciole/moteur-1.jar").toFile())) {
            assertThat(jar.getEntry(Mission.PACKAGE + "Reglages.class")).isNotNull();
            assertThat(jar.getEntry(Mission.PACKAGE + "Etape1Test.class")).isNull();
        }
    }

    @Test
    @DisplayName("un test ajouté à la mission 3 compte tout de suite, et un test faux échoue tout de suite")
    void testAjoute() throws IOException {
        for (String name : new String[] {"Depart", "Navigation", "Eclairage"}) {
            Files.writeString(game(MAIN + name + ".java"), solution(name));
        }
        Path test = game(TESTS + "Etape3Test.java");
        String original = Files.readString(test).stripTrailing();
        String added = original.substring(0, original.length() - 1)
            + "\n    @Test\n    void caseVingtDeuxApresTroisVisites() {\n"
            + "        assertEquals(\"ABC\", Eclairage.apres(\"ABC\", 22));\n    }\n}\n";
        Files.writeString(test, added);

        var success = EarlyCheck.verify(new Mission("luciole", 3), content, workspace);
        assertThat(success.exitCode()).isZero();
        assertThat(success.output()).isEqualTo(count(original, 1) + "/" + count(original, 1) + " tests réussis.\n");
        try (var jar = new JarFile(workspace.resolve(".piscine/luciole/moteur-3.jar").toFile())) {
            assertThat(jar.stream().map(e -> e.getName()).filter(n -> n.contains("Etape"))).isEmpty();
        }

        Files.writeString(test, added.replace("assertEquals(\"ABC\"", "assertEquals(\"FAUX_EXPRES\""));
        var failure = EarlyCheck.verify(new Mission("luciole", 3), content, workspace);
        assertThat(failure.exitCode()).isOne();
        assertThat(failure.output()).startsWith((count(original, 1) - 1) + "/" + count(original, 1) + " tests réussis.\n")
            .contains("caseVingtDeuxApresTroisVisites", "FAUX_EXPRES").doesNotContain("d’origine");
    }

    @Test
    @DisplayName("un test affaibli ne valide pas un fichier de départ")
    void testAffaibli() throws IOException {
        Path test = game(TESTS + "Etape1Test.java");
        String weakened = Pattern.compile("assert\\w+\\((?:[^;]|;(?!\\s*\\n))*\\);").matcher(Files.readString(test))
            .replaceAll("assertTrue(true);");
        Files.writeString(test, weakened);

        var result = EarlyCheck.verify(new Mission("luciole", 1), content, workspace);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith("2/2 tests réussis.\n"
            + "Votre fichier Etape1Test.java a été modifié. Sa version d’origine échoue :\n")
            .contains("✗ ");
        assertThat(workspace.resolve(".piscine/luciole/moteur-1.jar")).doesNotExist();
        assertThat(Files.readString(test)).isEqualTo(weakened);
    }

    @Test
    @DisplayName("un test supprimé dans une escale est remplacé par l’original")
    void testSupprime() throws IOException {
        var escale = new Mission("defi", 1);
        Path project = escale.folder(workspace);
        copy(escale.folder(content), project);
        try (Stream<Path> tests = Files.walk(project.resolve("src/test/java"))) {
            for (Path file : tests.filter(Files::isRegularFile).toList()) Files.delete(file);
        }

        var starter = EarlyCheck.verify(escale, content, workspace);
        assertThat(starter.exitCode()).isOne();
        assertThat(starter.output()).contains("manquait. Sa version d’origine a été utilisée.");

        copy(escale.folder(content).resolve("solution"), project.resolve("src/main/java"));
        var solved = EarlyCheck.verify(escale, content, workspace);
        assertThat(solved.exitCode()).isZero();
        assertThat(solved.output()).contains("tests réussis.\n", "manquait. Sa version d’origine a été utilisée.");
        try (Stream<Path> tests = Files.walk(project.resolve("src/test/java"))) {
            assertThat(tests.filter(Files::isRegularFile)).isEmpty();
        }
    }

    @Test
    @DisplayName("un System.exit dans le code vérifié est un échec expliqué, pas une panne")
    void arretDeJava() throws IOException {
        Files.writeString(game(MAIN + "Depart.java"), solution("Depart")
            .replace("public static final int RESERVE = 20;",
                "public static final int RESERVE = arret();\n"
                + "    static int arret() { System.exit(0); return 20; }"));

        var result = EarlyCheck.verify(new Mission("luciole", 1), content, workspace);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith("Les tests se sont arrêtés avant leur verdict")
            .contains("System.exit").doesNotContain("formateur");
        assertThat(workspace.resolve(".piscine/luciole/moteur-1.jar")).doesNotExist();
    }

    private Path game(String name) {
        return workspace.resolve(GAME).resolve(name);
    }

    private String solution(String name) throws IOException {
        return Files.readString(content.resolve(GAME).resolve("solution/" + Mission.PACKAGE + name + ".java"));
    }

    /** Tests livrés pour les missions 1 à 3, plus ceux ajoutés par le stagiaire. */
    private int count(String etape3, int added) throws IOException {
        int total = added;
        for (int step = 1; step <= 3; step++) {
            String source = step == 3 ? etape3 : Files.readString(content.resolve(GAME).resolve(TESTS + "Etape" + step + "Test.java"));
            total += source.split("@Test\\b", -1).length - 1;
        }
        return total;
    }

    private static void copy(Path source, Path target) throws IOException {
        try (Stream<Path> walk = Files.walk(source)) {
            for (Path file : walk.toList()) {
                Path relative = source.relativize(file);
                if (relative.startsWith("solution") && !source.endsWith("solution")) continue;
                Path destination = target.resolve(relative.toString());
                if (Files.isDirectory(file)) Files.createDirectories(destination);
                else Files.copy(file, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
}
