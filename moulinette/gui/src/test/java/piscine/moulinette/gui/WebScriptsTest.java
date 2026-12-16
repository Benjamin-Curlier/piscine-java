package piscine.moulinette.gui;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.abort;

/** Les scripts de l’interface sont vérifiés avec Node.js quand il est installé (CI Linux). */
class WebScriptsTest {

    @Test void lesReglesDeDiagnosticSontPartageesEtAtteignables() throws Exception {
        Process node;
        try {
            node = new ProcessBuilder(List.of("node", Path.of("src/test/js/aide.test.cjs").toString(),
                Path.of("src/main/resources/web").toString())).redirectErrorStream(true).start();
        } catch (IOException missing) {
            abort("Node.js absent : " + missing.getMessage());
            return;
        }
        assertThat(node.waitFor(60, TimeUnit.SECONDS)).isTrue();
        String output = new String(node.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(node.exitValue()).as(output).isZero();
        assertThat(output).contains("Règles de diagnostic vérifiées");
    }
}
