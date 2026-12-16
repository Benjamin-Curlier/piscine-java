package piscine.moulinette.console.checkers;

import piscine.moulinette.runner.ProcessResult;
import piscine.moulinette.runner.ProcessRunner;

import piscine.moulinette.console.git.ProcessGitClient;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Façade d'outillage Java (javac / JUnit Platform / Checkstyle) au-dessus de {@link ProcessRunner}. */
public final class JavaToolkit {

    private final ProcessRunner runner;

    public JavaToolkit(ProcessRunner runner) { this.runner = runner; }

    /** Chemin de l'exécutable {@code java} de la JVM courante. */
    public String javaExe() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    /** Chemin de l'exécutable {@code javac} de la JVM courante. */
    public String javacExe() {
        return Path.of(System.getProperty("java.home"), "bin", "javac").toString();
    }

    /**
     * Classpath d'outillage : l'uber-jar courant s'il s'agit d'un .jar (JUnit/AssertJ/Checkstyle shadés),
     * sinon {@code java.class.path} (dev / surefire).
     */
    public String toolingClasspath() {
        try {
            var loc = JavaToolkit.class.getProtectionDomain().getCodeSource().getLocation();
            Path p = Path.of(loc.toURI());
            if (p.toString().endsWith(".jar")) return p.toString();
        } catch (Exception ignore) {
            // retombe sur java.class.path
        }
        return System.getProperty("java.class.path");
    }

    /** {@code javac -d outDir -cp classpath <*.java sous srcDirs>}. */
    public ProcessResult compile(List<Path> srcDirs, Path outDir, String classpath) throws IOException {
        Files.createDirectories(outDir);
        List<String> files = javaFiles(srcDirs);
        if (files.isEmpty()) {
            return new ProcessResult(2, "", "aucun fichier .java à compiler dans " + srcDirs);
        }
        List<String> cmd = new ArrayList<>();
        cmd.add(javacExe());
        cmd.addAll(List.of("-J-Dstdout.encoding=UTF-8", "-J-Dstderr.encoding=UTF-8", "-encoding", "UTF-8"));
        cmd.add("-d"); cmd.add(outDir.toString());
        if (classpath != null && !classpath.isBlank()) { cmd.add("-cp"); cmd.add(classpath); }
        cmd.addAll(files);
        return runner.run(outDir, cmd);
    }

    /** JVM séparée. Le verdict est indépendant de la sortie du programme du stagiaire. */
    public ProcessResult runJUnit(Path workDir, String classpath, List<String> selectClasses) throws IOException {
        return runJUnit(workDir, classpath, selectClasses, false);
    }

    /** Le bilan chiffré est réservé aux missions. Les rapports du catalogue conservent leur protocole. */
    public ProcessResult runJUnit(Path workDir, String classpath, List<String> selectClasses, boolean counts) throws IOException {
        Path result = Files.createTempFile(workDir, "junit-", ".txt");
        try {
            List<String> cmd = new ArrayList<>(List.of(javaExe(), "-Xmx192m", "-cp", classpath,
                TestLauncher.class.getName(), result.toAbsolutePath().toString()));
            if (counts) cmd.add("--bilan");
            cmd.addAll(selectClasses);
            // Les exercices 6.2 appellent « git » eux-mêmes, dans la JVM de test.
            Path git = Path.of(ProcessGitClient.gitExecutable()).toAbsolutePath();
            Map<String, String> env = Files.isRegularFile(git)
                ? Map.of("PATH", git.getParent() + File.pathSeparator + System.getenv("PATH"))
                : Map.of();
            ProcessResult run = runner.run(workDir, cmd, env);
            if (run.timedOut()) return run;
            String text = Files.readString(result);
            if (text.isEmpty()) {
                throw new IOException("La JVM de test n’a pas démarré les tests (code " + run.exitCode() + ").\n"
                    + CompileChecker.tronquer(run.stderr()));
            }
            if (!run.success() || text.equals(TestLauncher.STARTED)) {
                throw new StoppedBeforeVerdictException(CompileChecker.tronquer(run.stderr()));
            }
            if (counts && text.startsWith("OK\n")) return new ProcessResult(0, text.substring(3), "");
            if (text.equals("OK")) return new ProcessResult(0, "", "");
            if (text.equals("EMPTY")) return new ProcessResult(2, "Aucun test exécuté.", "");
            return new ProcessResult(1, text, "");
        } finally {
            Files.deleteIfExists(result);
        }
    }

    /**
     * Les tests ont démarré mais la JVM s'est arrêtée avant leur verdict : le code testé a appelé
     * {@code System.exit}, épuisé la mémoire ou fait planter la JVM. Ce n'est pas une panne de l'outil.
     */
    public static final class StoppedBeforeVerdictException extends IOException {
        private final String details;

        StoppedBeforeVerdictException(String details) {
            super("Les tests se sont arrêtés avant le verdict. "
                + "Vérifiez les appels à System.exit et les erreurs de mémoire.\n" + details);
            this.details = details;
        }

        /** Sortie d'erreur de la JVM de test (tronquée), parfois vide. */
        public String details() { return details; }
    }

    /** {@code java -cp <toolingClasspath> com.puppycrawl.tools.checkstyle.Main -c config <fichiers>}. */
    public ProcessResult checkstyle(Path workDir, Path config, List<Path> srcDirs) throws IOException {
        List<String> files = javaFiles(srcDirs);
        List<String> cmd = new ArrayList<>();
        cmd.add(javaExe());
        cmd.addAll(List.of("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"));
        cmd.add("-cp"); cmd.add(toolingClasspath());
        cmd.add("com.puppycrawl.tools.checkstyle.Main");
        cmd.add("-c"); cmd.add(config.toString());
        cmd.addAll(files);
        return runner.run(workDir, cmd);
    }

    static List<String> javaFiles(List<Path> srcDirs) {
        List<String> out = new ArrayList<>();
        for (Path dir : srcDirs) {
            if (Files.isRegularFile(dir) && dir.toString().endsWith(".java")) {
                out.add(dir.toAbsolutePath().toString());
                continue;
            }
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> walk = Files.walk(dir)) {
                walk.filter(p -> p.getFileName().toString().endsWith(".java"))
                    .map(Path::toString).sorted().forEach(out::add);
            } catch (IOException e) {
                throw new UncheckedIOException("scan .java échoué : " + dir, e);
            }
        }
        return out;
    }
}
