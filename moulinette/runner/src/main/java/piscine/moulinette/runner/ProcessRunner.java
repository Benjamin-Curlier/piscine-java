package piscine.moulinette.runner;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Commandes locales non interactives. Le délai et la taille de capture sont bornés.
 * Le programme conserve les permissions de l'utilisateur sur les fichiers et le réseau.
 */
public class ProcessRunner {
    private static final int MAX_BYTES = 256 * 1024;
    private final Duration timeout;

    public ProcessRunner() { this(Duration.ofSeconds(30)); }

    public ProcessRunner(Duration timeout) {
        if (timeout.isNegative() || timeout.isZero()) throw new IllegalArgumentException("Délai non positif");
        this.timeout = timeout;
    }

    public ProcessResult run(Path workDir, List<String> command) throws IOException {
        return run(workDir, command, Map.of());
    }

    public ProcessResult run(Path workDir, List<String> command, Map<String, String> env) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command).directory(workDir.toFile());
        builder.environment().putAll(env);
        return run(builder);
    }

    /** Rejoue les saisies d'un fichier UTF-8 comme si elles venaient du clavier. */
    public ProcessResult runWithInput(Path workDir, List<String> command, Path input) throws IOException {
        return run(new ProcessBuilder(command).directory(workDir.toFile()).redirectInput(input.toFile()));
    }

    private ProcessResult run(ProcessBuilder builder) throws IOException {
        Process process = builder.start();
        try {
            process.getOutputStream().close();
            // Chaque flux est lu pendant l'attente, y compris au-delà de la taille conservée.
            Capture out = new Capture(process.getInputStream());
            Capture err = new Capture(process.getErrorStream());
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                stop(process);
                return new ProcessResult(ProcessResult.TIMEOUT, out.text(),
                    "Délai dépassé (" + timeout.toMillis() + " ms).\n" + err.text());
            }
            out.finish();
            err.finish();
            return new ProcessResult(process.exitValue(), out.text(), err.text());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Commande interrompue", e);
        } finally {
            if (process.isAlive()) stop(process);
        }
    }

    private static void stop(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    private static final class Capture {
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        private final Thread reader;
        private volatile boolean truncated;
        private IOException failure;

        Capture(InputStream input) {
            reader = Thread.startVirtualThread(() -> {
                try (input) {
                    byte[] bytes = new byte[8192];
                    int n;
                    while ((n = input.read(bytes)) != -1) {
                        int count = Math.min(n, MAX_BYTES - buffer.size());
                        if (count > 0) buffer.write(bytes, 0, count);
                        if (count < n) truncated = true;
                    }
                } catch (IOException e) {
                    failure = e;
                }
            });
        }

        void finish() throws InterruptedException, IOException {
            if (!reader.join(Duration.ofSeconds(2))) throw new IOException("Un flux est resté ouvert.");
            if (failure != null) throw failure;
        }

        String text() {
            return buffer.toString(StandardCharsets.UTF_8) + (truncated ? "\n… (sortie tronquée)" : "");
        }
    }
}
