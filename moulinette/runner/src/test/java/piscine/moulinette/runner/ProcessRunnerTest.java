package piscine.moulinette.runner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Timeout(20)
class ProcessRunnerTest {
    @TempDir Path temp;

    private static List<String> command(String... args) throws Exception {
        Path classes = Path.of(ProcessRunnerTest.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-cp", classes.toString(), Child.class.getName()));
        command.addAll(List.of(args));
        return command;
    }

    @Test
    void rendLaMainMemeSiLesFluxRestentOuverts() throws Exception {
        var result = new ProcessRunner(Duration.ofMillis(900)).run(temp, command("pause"));
        assertThat(result.timedOut()).isTrue();
        assertThat(result.success()).isFalse();
        assertThat(result.stderr()).contains("Délai dépassé");
    }

    @Test
    void unCodeDeRetourNegatifNEstPasUnDelaiDepasse() throws Exception {
        // Sous Windows, exitValue() rend -1 ; sous Linux et macOS, 255.
        var result = new ProcessRunner().run(temp, command("sortie", "-1"));
        assertThat(result.timedOut()).isFalse();
        assertThat(result.success()).isFalse();
        assertThat(result.exitCode()).isIn(-1, 255);
        assertThat(result.stderr()).doesNotContain("Délai dépassé");
    }

    @Test
    void unResultatConstruitAvecMoinsUnNEstPasUnDelaiDepasse() {
        assertThat(new ProcessResult(-1, "", "").timedOut()).isFalse();
        assertThat(new ProcessResult(255, "", "").timedOut()).isFalse();
        assertThat(ProcessResult.timeout("", "").timedOut()).isTrue();
        assertThat(ProcessResult.timeout("", "").success()).isFalse();
    }

    @Test
    void draineLesDeuxFluxEtLimiteLaCapture() throws Exception {
        var result = new ProcessRunner().run(temp, command("sorties"));
        assertThat(result.success()).isTrue();
        assertThat(result.stdout()).hasSizeLessThan(300_000).contains("sortie tronquée");
        assertThat(result.stderr()).hasSizeLessThan(300_000).contains("sortie tronquée");
    }

    @Test
    void laTroncatureNeCoupePasUnCaractereAccentue() throws Exception {
        // 256 Kio - 1 octets ASCII : le premier « é » (deux octets) chevauche la limite.
        var result = new ProcessRunner().run(temp, command("accents", String.valueOf(256 * 1024 - 1)));
        assertThat(result.success()).isTrue();
        assertThat(result.stdout()).doesNotContain("�")
            .endsWith("a\n… (sortie tronquée)")
            .startsWith("aaa");
    }

    @Test
    void laTroncatureGardeUnCaractereCompletJusquALaLimite() {
        byte[] emoji = "😃".getBytes(StandardCharsets.UTF_8);
        assertThat(ProcessRunner.completeLength(new byte[0])).isZero();
        assertThat(ProcessRunner.completeLength("aé".getBytes(StandardCharsets.UTF_8))).isEqualTo(3);
        assertThat(ProcessRunner.completeLength(new byte[]{'a', (byte) 0xC3})).isEqualTo(1);
        assertThat(ProcessRunner.completeLength(new byte[]{'a', emoji[0], emoji[1], emoji[2]})).isEqualTo(1);
        assertThat(ProcessRunner.completeLength(new byte[]{'a', emoji[0], emoji[1], emoji[2], emoji[3]}))
            .isEqualTo(5);
    }

    @Test
    void fermeEntreeEtTransmetEnvironnement() throws Exception {
        var result = new ProcessRunner().run(temp, command("entree"), Map.of("MARQUEUR", "bonjour"));
        assertThat(result.stdout()).isEqualTo("bonjour -1");
    }

    @Test
    void rejoueUnFichierCommeSaisieClavier() throws Exception {
        Path input = Files.writeString(temp.resolve("saisies.txt"), "Léa\n42\nfin\n", StandardCharsets.UTF_8);
        var result = new ProcessRunner().runWithInput(temp, command("echo"), input);
        assertThat(result.success()).isTrue();
        assertThat(result.stdout()).isEqualTo("Léa\n42\nfin\n");
    }

    @Test
    void arreteAussiLesDescendantsApresLeDelai() throws Exception {
        Path pid = temp.resolve("petit-enfant.pid");
        var result = new ProcessRunner(Duration.ofSeconds(3)).run(temp, command("petit-enfant", pid.toString(), "attend"));
        assertThat(result.timedOut()).isTrue();
        assertThat(pid).exists();
        long grandChild = Long.parseLong(Files.readString(pid).strip());
        // Le verdict attend leur fin : sous Windows, un processus tué garde ses fichiers ouverts jusque-là.
        boolean aliveOnReturn = ProcessHandle.of(grandChild).map(ProcessHandle::isAlive).orElse(false);
        assertThat(terminated(grandChild)).isTrue();
        assertThat(aliveOnReturn).as("petit-enfant encore actif au retour du délai dépassé").isFalse();
    }

    @Test
    void rendLaMainSiUnPetitEnfantGardeLaSortieOuverte() throws Exception {
        Path pid = temp.resolve("petit-enfant.pid");
        long start = System.nanoTime();
        try {
            assertThatThrownBy(() -> new ProcessRunner().run(temp, command("petit-enfant", pid.toString(), "quitte")))
                .isInstanceOf(IOException.class).hasMessageContaining("flux est resté ouvert");
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(15));
        } finally {
            if (Files.exists(pid)) {
                ProcessHandle.of(Long.parseLong(Files.readString(pid).strip())).ifPresent(ProcessHandle::destroyForcibly);
            }
        }
    }

    /** Un processus tué peut rester un instant dans la table des processus. */
    private static boolean terminated(long pid) throws Exception {
        var handle = ProcessHandle.of(pid);
        if (handle.isEmpty()) return true;
        try {
            handle.get().onExit().get(5, TimeUnit.SECONDS);
            return true;
        } catch (java.util.concurrent.TimeoutException e) {
            handle.get().destroyForcibly();
            return false;
        }
    }

    public static final class Child {
        public static void main(String[] args) throws Exception {
            switch (args[0]) {
                case "pause" -> Thread.sleep(25_000);
                case "sortie" -> System.exit(Integer.parseInt(args[1]));
                case "sorties" -> {
                    System.err.print("e".repeat(500_000));
                    System.out.print("o".repeat(500_000));
                }
                case "accents" -> {
                    System.out.write("a".repeat(Integer.parseInt(args[1])).getBytes(StandardCharsets.US_ASCII));
                    System.out.write("éééé".getBytes(StandardCharsets.UTF_8));
                    System.out.flush();
                }
                case "entree" -> System.out.print(System.getenv("MARQUEUR") + " " + System.in.read());
                case "echo" -> {
                    System.in.transferTo(System.out);
                    System.out.flush();
                }
                case "petit-enfant" -> {
                    // Le petit-enfant hérite des flux : il garde la sortie capturée ouverte.
                    Process child = new ProcessBuilder(command("pause")).inheritIO().start();
                    Files.writeString(Path.of(args[1]), String.valueOf(child.pid()));
                    if (args[2].equals("attend")) Thread.sleep(25_000);
                }
                default -> throw new IllegalArgumentException(args[0]);
            }
        }
    }
}
