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
        assertThat(node("aide.test.cjs")).contains("Règles de diagnostic vérifiées");
    }

    /**
     * La clé de l’adresse de lancement est rangée, retirée de l’adresse et renvoyée à chaque appel.
     * Si le stockage est refusé, les liens du plateau en mode Java la portent.
     */
    @Test void laCleDeSessionEstCaptureeEtEnvoyee() throws Exception {
        assertThat(node("cle.test.cjs")).contains("Clé de session vérifiée");
    }

    /**
     * Les messages du démarrage s’affichent en tête des pages comme du texte, jusqu’au clic sur « Compris ».
     * Ce clic vaut pour le lancement en cours, même si le navigateur refuse le stockage.
     */
    @Test void lesMessagesDuDemarrageRestentJusquAuClicSurCompris() throws Exception {
        assertThat(node("avis.test.cjs")).contains("Messages du démarrage vérifiés");
    }

    private static String node(String script) throws Exception {
        Process node;
        try {
            node = new ProcessBuilder(List.of("node", Path.of("src/test/js", script).toString(),
                Path.of("src/main/resources/web").toString())).redirectErrorStream(true).start();
        } catch (IOException missing) {
            abort("Node.js absent : " + missing.getMessage());
            return "";
        }
        assertThat(node.waitFor(60, TimeUnit.SECONDS)).isTrue();
        String output = new String(node.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(node.exitValue()).as(output).isZero();
        return output;
    }
}
