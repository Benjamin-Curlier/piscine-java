package piscine.moulinette.runner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Timeout(12)
class ProcessRunnerTest {
    @TempDir Path temp;

    private List<String> command(String mode) throws Exception {
        Path classes = Path.of(ProcessRunnerTest.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        return List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-cp", classes.toString(), Child.class.getName(), mode);
    }

    @Test
    void rendLaMainMemeSiLesFluxRestentOuverts() throws Exception {
        var result = new ProcessRunner(Duration.ofMillis(900)).run(temp, command("pause"));
        assertThat(result.timedOut()).isTrue();
        assertThat(result.stderr()).contains("Délai dépassé");
    }

    @Test
    void draineLesDeuxFluxEtLimiteLaCapture() throws Exception {
        var result = new ProcessRunner().run(temp, command("sorties"));
        assertThat(result.success()).isTrue();
        assertThat(result.stdout()).hasSizeLessThan(300_000).contains("sortie tronquée");
        assertThat(result.stderr()).hasSizeLessThan(300_000).contains("sortie tronquée");
    }

    @Test
    void fermeEntreeEtTransmetEnvironnement() throws Exception {
        var result = new ProcessRunner().run(temp, command("entree"), Map.of("MARQUEUR", "bonjour"));
        assertThat(result.stdout()).isEqualTo("bonjour -1");
    }

    public static final class Child {
        public static void main(String[] args) throws IOException, InterruptedException {
            switch (args[0]) {
                case "pause" -> Thread.sleep(25_000);
                case "sorties" -> {
                    System.err.print("e".repeat(500_000));
                    System.out.print("o".repeat(500_000));
                }
                case "entree" -> System.out.print(System.getenv("MARQUEUR") + " " + System.in.read());
            }
        }
    }
}
