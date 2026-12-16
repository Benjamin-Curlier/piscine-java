package piscine.moulinette.gui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class MainTest {

    /** L’application installée n’a pas de fenêtre : un échec au démarrage doit fermer la JVM. */
    @Test void unEchecAuDemarrageArreteAussiLeSiteDeCours(@TempDir Path temp) throws Exception {
        Path exercises = Files.createDirectories(temp.resolve("piscine/exercises/module-1/1.1.1-bonjour"));
        Files.writeString(exercises.resolve("metadata.yml"),
            "slug: bonjour\nmodule: 1\nsous_groupe: \"1.1\"\nposition: 1\nnotions: []\n");
        Path site = Files.createDirectories(temp.resolve("site"));
        Files.writeString(site.resolve("index.html"), "<h1>Cours</h1>");
        Path log = temp.resolve("gui.log");
        try (var busy = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            Process gui = new ProcessBuilder(List.of(java, "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                    "-cp", System.getProperty("java.class.path"),
                    Main.class.getName(), "--repo", Files.createDirectories(temp.resolve("espace")).toString(),
                    "--piscine-repo", temp.resolve("piscine").toString(), "--site", site.toString(),
                    "--port", String.valueOf(busy.getLocalPort()), "--headless"))
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            boolean stopped = gui.waitFor(60, TimeUnit.SECONDS);
            if (!stopped) gui.destroyForcibly().waitFor();
            assertThat(stopped).as("JVM encore active après l’échec :%n%s",
                Files.readString(log, StandardCharsets.UTF_8)).isTrue();
            assertThat(gui.exitValue()).isEqualTo(1);
            assertThat(Files.readString(log, StandardCharsets.UTF_8)).contains("[gui] Démarrage impossible");
        }
    }

    private final ByteArrayOutputStream err = new ByteArrayOutputStream();
    private final PrintStream stream = new PrintStream(err, true, StandardCharsets.UTF_8);

    private String warnings() {
        return err.toString(StandardCharsets.UTF_8);
    }

    @Test void sansVariableLaCleEstTireeAuHasard() {
        String cle = Main.sessionKey(null, stream);
        assertThat(cle).hasSize(43).matches(GuiServer.KEY);
        assertThat(Main.sessionKey(null, stream)).isNotEqualTo(cle);
        assertThat(warnings()).isEmpty();
    }

    /** Les bancs de test fixent la clé avec PISCINE_GUI_CLE pour appeler l’API locale. */
    @Test void uneCleImposeeBienFormeeEstReprise() {
        String imposee = "banc-de-test_" + "0123456789abcdefghijKLMNOPQRST";
        assertThat(Main.sessionKey(imposee, stream)).isEqualTo(imposee);
        String longue = "a".repeat(128);
        assertThat(Main.sessionKey(longue, stream)).isEqualTo(longue);
        assertThat(warnings()).isEmpty();
    }

    @Test void uneCleImposeeMalFormeeEstIgnoreeAvecUnAvertissement() {
        for (String invalide : new String[] {"", "courte", "a".repeat(31), "a".repeat(129),
                "a".repeat(40) + "=", "a".repeat(40) + " ", "é".repeat(40), "a".repeat(40) + "\n"}) {
            String cle = Main.sessionKey(invalide, stream);
            assertThat(cle).as(invalide).isNotEqualTo(invalide).hasSize(43).matches(GuiServer.KEY);
        }
        assertThat(warnings()).contains("PISCINE_GUI_CLE ignorée").doesNotContain("courte");
        assertThat(warnings().lines()).hasSize(8);
    }
}
