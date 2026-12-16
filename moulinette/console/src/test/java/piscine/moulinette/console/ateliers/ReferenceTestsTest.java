package piscine.moulinette.console.ateliers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@DisplayName("Tests d’origine — assemblage avec les tests du stagiaire")
class ReferenceTestsTest {
    private static final String PACKAGE = "fr/piscine/escale/";
    private static final String DEPARTS = """
        package fr.piscine.escale;

        import org.springframework.boot.test.context.SpringBootTest;

        @SpringBootTest(classes = DepartsTest.Application.class,
            properties = "spring.datasource.url=jdbc:h2:mem:defi9;DB_CLOSE_DELAY=-1")
        class DepartsTest {
            static class Application {}

            @Test
            void tri() throws Exception {
                try (var base = java.sql.DriverManager.getConnection("jdbc:h2:mem:departs")) {
                    DepartsTestsOutils.verifier(DepartsTest.class, base);
                }
                var anonyme = "jdbc:h2:mem:;INIT=RUNSCRIPT";
            }
        }
        """;

    @Test
    @DisplayName("un fichier identique sert tel quel, même avec d’autres fins de ligne")
    void identique(@TempDir Path tmp) throws IOException {
        Path reference = write(tmp.resolve("ref"), PACKAGE + "DepartsTest.java", DEPARTS);
        Path learner = write(tmp.resolve("ws"), PACKAGE + "DepartsTest.java", "\uFEFF" + DEPARTS.replace("\n", "\r\n"));

        var plan = ReferenceTests.assemble(reference, learner, tmp.resolve("extra"), name -> true);

        assertThat(plan.sources()).containsExactly(learner.resolve(PACKAGE + "DepartsTest.java"));
        assertThat(plan.tests()).containsExactly("fr.piscine.escale.DepartsTest");
        assertThat(plan.copies()).isEmpty();
        assertThat(plan.restored()).isEmpty();
        assertThat(tmp.resolve("extra")).doesNotExist();
    }

    @Test
    @DisplayName("un fichier supprimé est remplacé par l’original, compté comme celui du stagiaire")
    void supprime(@TempDir Path tmp) throws IOException {
        Path reference = write(tmp.resolve("ref"), PACKAGE + "DepartsTest.java", DEPARTS);
        Path learner = Files.createDirectories(tmp.resolve("ws"));
        Path extra = tmp.resolve("extra");

        var plan = ReferenceTests.assemble(reference, learner, extra, name -> true);

        assertThat(extra.resolve(PACKAGE + "DepartsTest.java")).hasContent(DEPARTS);
        assertThat(plan.sources()).containsExactly(extra.resolve(PACKAGE + "DepartsTest.java"));
        assertThat(plan.tests()).containsExactly("fr.piscine.escale.DepartsTest");
        assertThat(plan.restored()).containsExactly("DepartsTest");
        assertThat(plan.restoredNote())
            .isEqualTo("Le fichier DepartsTest.java manquait. Sa version d’origine a été utilisée.\n");
        assertThat(learner.resolve(PACKAGE + "DepartsTest.java")).doesNotExist();
    }

    @Test
    @DisplayName("un fichier modifié reste exécuté et reçoit une copie renommée de l’original")
    void modifie(@TempDir Path tmp) throws IOException {
        Path reference = write(tmp.resolve("ref"), PACKAGE + "DepartsTest.java", DEPARTS);
        String weakened = DEPARTS.replace("DepartsTestsOutils.verifier(DepartsTest.class, base);", "");
        Path learner = write(tmp.resolve("ws"), PACKAGE + "DepartsTest.java", weakened);
        Path extra = tmp.resolve("extra");

        var plan = ReferenceTests.assemble(reference, learner, extra, name -> true);

        Path copy = extra.resolve(PACKAGE + "ReferenceDepartsTest.java");
        assertThat(plan.sources()).containsExactly(learner.resolve(PACKAGE + "DepartsTest.java"), copy);
        assertThat(plan.tests()).containsExactly("fr.piscine.escale.DepartsTest");
        assertThat(plan.copies()).isEqualTo(Map.of("fr.piscine.escale.ReferenceDepartsTest", "fr.piscine.escale.DepartsTest"));
        String renamed = Files.readString(copy);
        assertThat(renamed)
            .contains("class ReferenceDepartsTest {", "classes = ReferenceDepartsTest.Application.class",
                "verifier(ReferenceDepartsTest.class, base)", "static class Application {}")
            // Bases nommées séparées de celles du stagiaire, base anonyme déjà privée.
            .contains("jdbc:h2:mem:reference_defi9;DB_CLOSE_DELAY=-1", "jdbc:h2:mem:reference_departs",
                "\"jdbc:h2:mem:;INIT=RUNSCRIPT\"")
            // Les noms qui contiennent seulement le nom de la classe restent intacts.
            .contains("DepartsTestsOutils.verifier");
        assertThat(Files.readString(learner.resolve(PACKAGE + "DepartsTest.java"))).isEqualTo(weakened);
    }

    @Test
    @DisplayName("deux originaux modifiés du même paquetage se citent par leurs copies")
    void copiesLiees(@TempDir Path tmp) throws IOException {
        Path reference = tmp.resolve("ref");
        write(reference, PACKAGE + "ATest.java", "package fr.piscine.escale;\nclass ATest { BTest b; }\n");
        write(reference, PACKAGE + "BTest.java", "package fr.piscine.escale;\nclass BTest {}\nrecord Aide(int n) {}\n");
        Path learner = tmp.resolve("ws");
        write(learner, PACKAGE + "ATest.java", "package fr.piscine.escale;\nclass ATest {}\n");
        write(learner, PACKAGE + "BTest.java", "package fr.piscine.escale;\nclass BTest { Aide a; }\nrecord Aide(int n) {}\n");

        var plan = ReferenceTests.assemble(reference, learner, tmp.resolve("extra"), name -> true);

        assertThat(plan.copies()).containsOnlyKeys("fr.piscine.escale.ReferenceATest", "fr.piscine.escale.ReferenceBTest");
        assertThat(tmp.resolve("extra/" + PACKAGE + "ReferenceATest.java")).content().contains("ReferenceBTest b;");
        // Un second type de premier niveau ne doit pas entrer en conflit avec celui du stagiaire.
        assertThat(tmp.resolve("extra/" + PACKAGE + "ReferenceBTest.java")).content().contains("record ReferenceAide(int n)");
    }

    @Test
    @DisplayName("seuls les fichiers sélectionnés sont assemblés et le filtre Surefire suit les copies")
    void selectionEtFiltre(@TempDir Path tmp) throws IOException {
        Path reference = tmp.resolve("ref");
        Path learner = tmp.resolve("ws");
        for (int step = 1; step <= 3; step++) {
            String name = "fr/piscine/luciole/Etape" + step + "Test.java";
            write(reference, name, "package fr.piscine.luciole;\nclass Etape" + step + "Test {}\n");
            write(learner, name, "package fr.piscine.luciole;\nclass Etape" + step + "Test {}\n" + (step > 1 ? "// ajout\n" : ""));
        }
        Set<String> selected = Set.of("fr/piscine/luciole/Etape1Test.java", "fr/piscine/luciole/Etape2Test.java");

        var plan = ReferenceTests.assemble(reference, learner, tmp.resolve("extra"), selected::contains);

        assertThat(plan.tests()).containsExactly("fr.piscine.luciole.Etape1Test", "fr.piscine.luciole.Etape2Test");
        assertThat(plan.copies()).containsOnlyKeys("fr.piscine.luciole.ReferenceEtape2Test");
        assertThat(plan.filter("Etape1Test,Etape2Test")).isEqualTo("Etape1Test,Etape2Test,ReferenceEtape2Test");
        assertThat(ReferenceTests.Plan.NONE.filter("Etape1Test")).isEqualTo("Etape1Test");
    }

    @Test
    @DisplayName("une erreur de compilation dans une copie est expliquée")
    void noteDeCompilation() {
        var plan = new ReferenceTests.Plan(List.of(), List.of(), Map.of("p.ReferenceTitresTest", "p.TitresTest"), List.of());
        assertThat(plan.compilationNote("[ERROR] /ws/src/test/java/p/ReferenceTitresTest.java:[4,9] cannot find symbol"))
            .startsWith("ReferenceTitresTest.java est la version d’origine de votre fichier TitresTest.java");
        assertThat(plan.compilationNote("[ERROR] /ws/src/main/java/p/Titres.java:[4,9] ';' expected")).isEmpty();
    }

    @Test
    @DisplayName("chaque test livré déclare sa classe en début de ligne, comme l’attend le renommage")
    void contenuReel() throws IOException {
        Path labs = repository().resolve("ateliers");
        assumeTrue(Files.isDirectory(labs), "contenu des ateliers absent");
        List<Path> tests;
        try (var walk = Files.walk(labs)) {
            tests = walk.filter(p -> p.toString().replace('\\', '/').contains("/src/test/java/"))
                .filter(p -> p.toString().endsWith(".java")).toList();
        }
        assertThat(tests).hasSizeGreaterThan(30);
        for (Path test : tests) {
            String name = test.getFileName().toString().replace(".java", "");
            String source = Files.readString(test);
            assertThat(ReferenceTests.declaredTypes(source)).as(test.toString()).contains(name);
            String copy = ReferenceTests.rename(source, ReferenceTests.declaredTypes(source));
            assertThat(copy).as(test.toString()).contains("class Reference" + name + " ").doesNotContain("class " + name + " ");
        }
    }

    static Path repository() {
        for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve("ateliers/luciole/pom.xml"))) return dir;
        }
        return Path.of("").toAbsolutePath();
    }

    private static Path write(Path base, String name, String content) throws IOException {
        Path file = base.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        return base;
    }

    @Test
    @DisplayName("la note de mise à jour ne suit que les erreurs sur les variables partagées")
    void noteDeMiseAJour() {
        assertThat(ReferenceTests.updated("enquete-1", """
            EtiquetteTest.java:30: error: cannot find symbol
                    String depart = Etiquette.bateau;
              symbol:   variable bateau
              location: class Etiquette""")).isTrue();
        assertThat(ReferenceTests.updated("defi-1", "Test.java:9: erreur : symbole introuvable\n  symbole :   variable places")).isTrue();
        assertThat(ReferenceTests.updated("defi-1", "error: non-static variable visiteurs cannot be referenced")).isTrue();
        assertThat(ReferenceTests.updated("epreuve-1", "erreur : impossible d'affecter une valeur à la variable finale reserve")).isTrue();
        assertThat(ReferenceTests.updated("epreuve-1", "error: phare has private access in Affiche")).isTrue();
        // Autres causes : signature de main, paquetage retiré. La ligne citée contient le nom, pas le message.
        assertThat(ReferenceTests.updated("enquete-1", """
            EtiquetteTest.java:16: error: method main in class Etiquette cannot be applied to given types;
                        Etiquette.main(new String[0]);
              required: no arguments""")).isFalse();
        assertThat(ReferenceTests.updated("enquete-1", """
            EtiquetteTest.java:30: error: cannot find symbol
                    String depart = Etiquette.bateau;
              symbol:   variable Etiquette""")).isFalse();
        assertThat(ReferenceTests.updated("enquete-2", "symbol:   variable bateau")).isFalse();
    }

    @Test
    @DisplayName("l’explication nomme la variable, la ligne à écrire et la ligne à retirer de main")
    void noteEnquete() {
        assertThat(ReferenceTests.updateNote("enquete-1")).isEqualTo("""
            Le test de cette activité lit et modifie lui-même la variable bateau. Dans Etiquette.java, déclarez-la \
            en haut de la classe, juste au-dessus de main, avec static, sans final ni private :
                static String bateau = "Lune";
            Si main déclare encore String bateau, supprimez cette ligne. Les fichiers commencés avec une version \
            précédente de Piscine Java déclaraient cette variable dans main.
            """);
    }

    @Test
    @DisplayName("au défi 1 et à l’épreuve 1, l’explication cite chaque variable et chaque déclaration")
    void notesAuPluriel() {
        assertThat(ReferenceTests.updateNote("defi-1"))
            .startsWith("Le test de cette activité lit et modifie lui-même les variables destination, places et "
                + "visiteurs. Dans Billet.java, déclarez-les en haut de la classe")
            .contains("""
                :
                    static String destination = "Brume";
                    static int places = 12;
                    static int visiteurs = 5;
                Si main déclare encore String destination, int places ou int visiteurs, supprimez ces lignes.\s""")
            .endsWith("déclaraient ces variables dans main.\n");
        assertThat(ReferenceTests.updateNote("epreuve-1"))
            .startsWith("Le test de cette activité lit et modifie lui-même les variables phare et reserve. "
                + "Dans Affiche.java, déclarez-les")
            .contains("""
                :
                    static String phare = "Aube";
                    static int reserve = 20;
                Si main déclare encore String phare ou int reserve, supprimez ces lignes.\s""");
        for (String activity : List.of("enquete-1", "defi-1", "epreuve-1")) {
            String note = ReferenceTests.updateNote(activity);
            // Vraie aussi pour qui n’a jamais utilisé la 1.0.0 : la version précédente n’est qu’une explication finale.
            assertThat(note.lines().findFirst().orElseThrow()).as(activity)
                .doesNotContain("mise à jour", "version", "d’origine");
            assertThat(note).as(activity).contains("avec static, sans final ni private").doesNotContain("`", "\u00A0");
        }
    }

    @Test
    @DisplayName("l’explication passe avant les erreurs de javac, un rappel les suit ; sans explication, javac seul")
    void ordreDuRetour() {
        String errors = "EtiquetteTest.java:30: error: cannot find symbol\n1 error\n";
        String reminder = "Remontez au début de ce message : la correction à faire est expliquée avant le détail du "
            + "compilateur.\n";
        assertThat(ReferenceTests.interrupted("", errors)).isEqualTo("Compilation interrompue.\n" + errors);
        assertThat(ReferenceTests.interrupted("Explication.\n", errors))
            .isEqualTo("Compilation interrompue.\nExplication.\nDétail du compilateur :\n" + errors + reminder);
        // Le rappel commence toujours sa propre ligne.
        assertThat(ReferenceTests.interrupted("Explication.\n", "1 error"))
            .endsWith("1 error\n" + reminder);
    }
}
