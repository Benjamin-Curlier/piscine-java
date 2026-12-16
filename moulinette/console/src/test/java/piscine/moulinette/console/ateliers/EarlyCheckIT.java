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
import java.util.List;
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
        // Le bilan des tests du stagiaire ne se lit pas comme une réussite : un test fourni échoue encore.
        assertThat(result.output()).startsWith("Vos tests : 2/2 réussis, mais des tests fournis échouent.\n"
                + "Vous avez modifié Etape1Test.java : c’est permis, mais la version fournie de ce fichier "
                + "s’exécute aussi, et elle échoue :\n✗ ")
            .endsWith("Les tests fournis restent exigés. Comparez le premier cas en échec au sujet.\n")
            .doesNotContain("tests réussis");
        assertThat(workspace.resolve(".piscine/luciole/moteur-1.jar")).doesNotExist();
        assertThat(Files.readString(test)).isEqualTo(weakened);
    }

    @Test
    @DisplayName("deux fichiers de test modifiés : seul celui dont la version fournie échoue est nommé")
    void seuleLaVersionEnEchecEstNommee() throws IOException {
        Files.writeString(game(MAIN + "Depart.java"), solution("Depart"));
        // Etape1Test reçoit un test de plus : sa version fournie réussit, puisque Depart est terminé.
        Path first = game(TESTS + "Etape1Test.java");
        String original = Files.readString(first).stripTrailing();
        Files.writeString(first, original.substring(0, original.length() - 1)
            + "\n    @Test\n    void reserveSuffisante() {\n        assertTrue(Depart.RESERVE > 3);\n    }\n}\n");
        // Etape2Test est affaibli : sa version fournie échoue, Navigation n’étant pas écrite.
        Path second = game(TESTS + "Etape2Test.java");
        Files.writeString(second, Pattern.compile("assert\\w+\\((?:[^;]|;(?!\\s*\\n))*\\);")
            .matcher(Files.readString(second)).replaceAll("assertTrue(true);"));

        var result = EarlyCheck.verify(new Mission("luciole", 2), content, workspace);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith("Vos tests : ")
            .contains("Vous avez modifié Etape2Test.java : c’est permis, mais la version fournie de ce fichier "
                + "s’exécute aussi, et elle échoue :\n✗ ")
            .doesNotContain("Etape1Test", "ces fichiers", "elles échouent");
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
        assertThat(starter.output()).contains("manquait. Sa version fournie a été utilisée.");

        copy(escale.folder(content).resolve("solution"), project.resolve("src/main/java"));
        var solved = EarlyCheck.verify(escale, content, workspace);
        assertThat(solved.exitCode()).isZero();
        assertThat(solved.output()).contains("tests réussis.\n", "manquait. Sa version fournie a été utilisée.");
        try (Stream<Path> tests = Files.walk(project.resolve("src/test/java"))) {
            assertThat(tests.filter(Files::isRegularFile)).isEmpty();
        }
    }

    @Test
    @DisplayName("un départ 1.0.0 déjà réparé ne compile pas avec le test d’origine : l’explication passe en premier")
    void departAncienModifie() throws IOException {
        var escale = new Mission("enquete", 1);
        Path project = escale.folder(workspace);
        copy(escale.folder(content), project);
        String note = ReferenceTests.updateNote("enquete-1");
        // Réparation du départ 1.0.0, avec une variable locale : la mise à jour au démarrage le laisse intact.
        Path depart = project.resolve("src/main/java/fr/piscine/escale/Etiquette.java");
        Files.writeString(depart, """
            package fr.piscine.escale;

            public class Etiquette {
                public static void main(String[] args) {
                    String bateau = "Lune";
                    System.out.println(bateau);
                }
            }
            """);

        // Le test du stagiaire est resté l’original, déjà remplacé par sa nouvelle version.
        var refreshed = EarlyCheck.verify(escale, content, workspace);
        assertThat(refreshed.exitCode()).isOne();
        assertThat(refreshed.output()).startsWith(explained(note)).contains("EtiquetteTest.java", "Etiquette.bateau");

        // Le stagiaire a écrit son propre test : seule la copie du test d’origine ne compile pas.
        Path test = project.resolve("src/test/java/fr/piscine/escale/EtiquetteTest.java");
        Files.writeString(test, """
            package fr.piscine.escale;

            import org.junit.jupiter.api.Test;

            import static org.junit.jupiter.api.Assertions.assertNotNull;

            class EtiquetteTest {
                @Test
                void laClasseExiste() {
                    assertNotNull(new Etiquette());
                }
            }
            """);
        var copied = EarlyCheck.verify(escale, content, workspace);
        assertThat(copied.output()).startsWith(explained(note)).contains("ReferenceEtiquetteTest.java:")
            .endsWith("ReferenceEtiquetteTest.java est la version fournie de votre fichier EtiquetteTest.java, "
                + "ajoutée pour la vérification. Gardez les noms de classes et de méthodes demandés par le sujet.\n");
        copy(escale.folder(content).resolve("src/test/java"), project.resolve("src/test/java"));

        // Départ actuel, mais variable finale ou privée : la même explication, toujours avant javac.
        String current = Files.readString(escale.folder(content).resolve("solution/fr/piscine/escale/Etiquette.java"));
        for (String modifier : List.of("static final String bateau", "private static String bateau")) {
            Files.writeString(depart, current.replace("static String bateau", modifier));
            var result = EarlyCheck.verify(escale, content, workspace);
            assertThat(result.exitCode()).as(modifier).isOne();
            assertThat(result.output()).as(modifier).startsWith(explained(note));
            // Le compilateur, en anglais ou en français, cite bien le mot ajouté.
            assertThat(result.output().substring(explained(note).length())).as(modifier)
                .contains("EtiquetteTest.java:", modifier.startsWith("private") ? "private" : "final");
        }

        // Les variables partagées sont là, mais main est privée : seule l’erreur du compilateur est donnée.
        Files.writeString(depart, """
            package fr.piscine.escale;

            public class Etiquette {
                static String bateau = "Lune";

                private static void main(String[] args) {
                    System.out.println(bateau);
                }
            }
            """);
        assertThat(EarlyCheck.verify(escale, content, workspace).output())
            .startsWith("Compilation interrompue.\n").contains("EtiquetteTest.java:", "private")
            .doesNotContain(note, "Détail du compilateur", "Remontez");

        // Une erreur dans le code du stagiaire ne reçoit pas cette explication.
        Files.writeString(depart, Files.readString(depart).replace("println(bateau);", "println(bateau)"));
        assertThat(EarlyCheck.verify(escale, content, workspace).output())
            .startsWith("Compilation interrompue.\n").doesNotContain(note, "Détail du compilateur", "Remontez");
    }

    @Test
    @DisplayName("défi 1 : les trois variables d’un départ 1.0.0 réparé sont citées avant javac")
    void defiAncienModifie() throws IOException {
        var escale = new Mission("defi", 1);
        Path project = escale.folder(workspace);
        copy(escale.folder(content), project);
        Files.writeString(project.resolve("src/main/java/fr/piscine/escale/Billet.java"), """
            package fr.piscine.escale;

            public class Billet {
                public static void main(String[] args) {
                    String destination = "Brume";
                    int places = 12;
                    int visiteurs = 5;
                    System.out.println(destination);
                    System.out.println(places - visiteurs);
                }
            }
            """);

        var result = EarlyCheck.verify(escale, content, workspace);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith(explained(ReferenceTests.updateNote("defi-1")))
            .contains("BilletTest.java:", "Billet.destination").endsWith(ReferenceTests.REMINDER);
    }

    @Test
    @DisplayName("épreuve 1 : un départ 1.0.0 déjà modifié reçoit la même explication, avant javac")
    void epreuveAncienneModifiee() throws IOException {
        var exam = new Assessment("epreuve-1");
        String note = ReferenceTests.updateNote("epreuve-1");
        Path depart = exam.folder(workspace).resolve("src/main/java/fr/piscine/releve/Affiche.java");
        Files.createDirectories(depart.getParent());
        Files.writeString(depart, """
            package fr.piscine.releve;

            public class Affiche {
                public static void main(String[] args) {
                    String phare = "Aube";
                    int reserve = 20;
                    System.out.println(phare);
                    System.out.println(reserve - 3);
                }
            }
            """);

        var result = exam.check(content, workspace, null);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith(explained(note)).contains("EpreuveTest.java:", "Affiche.phare")
            .endsWith(ReferenceTests.REMINDER);

        // Départ actuel, mais variables finales ou privées.
        String current = Files.readString(exam.folder(content).resolve("solution/fr/piscine/releve/Affiche.java"));
        for (String modifier : List.of("static final", "private static")) {
            Files.writeString(depart, current.replace("static String", modifier + " String")
                .replace("static int", modifier + " int"));
            var changed = exam.check(content, workspace, null);
            assertThat(changed.exitCode()).as(modifier).isOne();
            assertThat(changed.output()).as(modifier).startsWith(explained(note));
            assertThat(changed.output().substring(explained(note).length())).as(modifier)
                .contains("EpreuveTest.java:", modifier.startsWith("private") ? "private" : "final");
        }

        Files.writeString(depart, Files.readString(depart).replace("public class", "public klass"));
        assertThat(exam.check(content, workspace, null).output())
            .startsWith("Compilation interrompue.\n").doesNotContain(note, "Détail du compilateur", "Remontez");
    }

    /** Début attendu quand l’explication s’applique : elle précède les erreurs de javac, sous leur titre. */
    private static String explained(String note) {
        return "Compilation interrompue.\n" + note + "Détail du compilateur :\n";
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
