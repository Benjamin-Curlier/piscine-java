package piscine.moulinette.console.ateliers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import piscine.moulinette.runner.ProcessResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("WorkshopReport — rapports Surefire du stagiaire et des tests d’origine")
class WorkshopReportTest {
    private static final String LEARNER = "fr.piscine.escale.DepartsTest";
    private static final String COPY = "fr.piscine.escale.ReferenceDepartsTest";
    private static final ReferenceTests.Plan PLAN =
        new ReferenceTests.Plan(List.of(), List.of(LEARNER), Map.of(COPY, LEARNER), List.of());
    private static final ProcessResult SUCCESS = new ProcessResult(0, "", "");
    private static final ProcessResult FAILURE = new ProcessResult(1, "[ERROR] Tests run: 4, Failures: 1", "");

    @Test
    @DisplayName("tous les tests du stagiaire réussissent")
    void reussite(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"), pass("portSansDepart"), skipped("plusTard"));

        var result = WorkshopReport.summarize(project, SUCCESS);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).isEqualTo("2/2 tests réussis.\nEssayez maintenant une variante sans regarder le corrigé.\n");
    }

    @Test
    @DisplayName("un échec du stagiaire est détaillé")
    void echecDuStagiaire(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"), fail("portSansDepart", "expected: &lt;true&gt; but was: &lt;false&gt;"));

        var result = WorkshopReport.summarize(project, FAILURE);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("1/2 tests réussis.\n• portSansDepart\n  expected: <true> but was: <false>\n"
            + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("un test affaibli réussit, mais sa version d’origine bloque la réussite")
    void testAffaibli(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"), pass("portSansDepart"));
        suite(project, COPY, fail("destination", "expected: &lt;[Corail, Brise]&gt;"), pass("portSansDepart"));

        var result = WorkshopReport.summarize(project, FAILURE, PLAN);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("2/2 tests réussis.\n"
            + "Votre fichier DepartsTest.java a été modifié. Sa version d’origine échoue :\n"
            + "• destination\n  expected: <[Corail, Brise]>\n"
            + "Le test d’origine reste exigé. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("un test ajouté compte, et un échec déjà signalé n’est pas répété")
    void testAjoute(@TempDir Path project) throws IOException {
        suite(project, LEARNER, fail("destination", "attendu 2"), pass("portSansDepart"), pass("monTest"));
        suite(project, COPY, fail("destination", "attendu 2"), pass("portSansDepart"));

        var result = WorkshopReport.summarize(project, FAILURE, PLAN);

        assertThat(result.output()).isEqualTo("2/3 tests réussis.\n• destination\n  attendu 2\n"
            + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("des tests d’origine qui réussissent n’apparaissent pas dans le compte")
    void originesReussies(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"), pass("portSansDepart"), pass("monTest"), pass("monAutreTest"));
        suite(project, COPY, pass("destination"), pass("portSansDepart"));

        var result = WorkshopReport.summarize(project, SUCCESS, PLAN);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).startsWith("4/4 tests réussis.\n");
    }

    @Test
    @DisplayName("un fichier vidé de ses tests est représenté par sa version d’origine")
    void fichierVide(@TempDir Path project) throws IOException {
        suite(project, COPY, fail("destination", "attendu 2"), pass("portSansDepart"));

        var result = WorkshopReport.summarize(project, FAILURE, PLAN);

        assertThat(result.output()).startsWith("1/2 tests réussis.\n• destination\n  attendu 2\n")
            .doesNotContain("a été modifié");
    }

    @Test
    @DisplayName("un fichier restauré est signalé sans changer le verdict")
    void fichierRestaure(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"));
        var plan = new ReferenceTests.Plan(List.of(), List.of(LEARNER), Map.of(), List.of("DepartsTest"));

        var result = WorkshopReport.summarize(project, SUCCESS, plan);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).isEqualTo("1/1 tests réussis.\n"
            + "Le fichier DepartsTest.java manquait. Sa version d’origine a été utilisée.\n"
            + "Essayez maintenant une variante sans regarder le corrigé.\n");
    }

    @Test
    @DisplayName("délai dépassé et construction interrompue restent distincts des assertions")
    void diagnostics(@TempDir Path project) throws IOException {
        assertThat(WorkshopReport.summarize(project, new ProcessResult(-1, "", "", true)).output())
            .startsWith("Le délai est dépassé.");
        var build = new ProcessResult(1, "[INFO] Compiling\n[ERROR] /ws/src/test/java/fr/piscine/escale/"
            + "ReferenceDepartsTest.java:[15,40] cannot find symbol\n", "");

        var result = WorkshopReport.summarize(project, build, PLAN);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith("Vérification interrompue.")
            .contains("ReferenceDepartsTest.java:[15,40] cannot find symbol")
            .contains("ReferenceDepartsTest.java est la version d’origine de votre fichier DepartsTest.java")
            .doesNotContain("[INFO]");
    }

    private static void suite(Path project, String className, String... cases) throws IOException {
        Path reports = Files.createDirectories(project.resolve("target/surefire-reports"));
        Files.writeString(reports.resolve("TEST-" + className + ".xml"), """
            <?xml version="1.0" encoding="UTF-8"?>
            <testsuite name="%s" tests="%d">
            %s</testsuite>
            """.formatted(className, cases.length, String.join("\n", cases).replace("CLASSE", className)));
    }

    private static String pass(String name) {
        return "  <testcase name=\"" + name + "\" classname=\"CLASSE\" time=\"0.01\"/>";
    }

    private static String skipped(String name) {
        return "  <testcase name=\"" + name + "\" classname=\"CLASSE\" time=\"0\"><skipped/></testcase>";
    }

    private static String fail(String name, String message) {
        return "  <testcase name=\"" + name + "\" classname=\"CLASSE\" time=\"0.01\"><failure message=\"" + message
            + "\" type=\"org.opentest4j.AssertionFailedError\">trace</failure></testcase>";
    }
}
