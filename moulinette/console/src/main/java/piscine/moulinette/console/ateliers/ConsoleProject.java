package piscine.moulinette.console.ateliers;

import piscine.moulinette.console.checkers.JavaToolkit;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.runner.ProcessRunner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/** Le projet réutilise le lecteur CSV du stagiaire et joue un scénario, sans attribuer de note. */
public final class ConsoleProject {
    private ConsoleProject() {}

    /** Lancement d’un exemple à partir d’une source connue, sans rendu ni modification du score. */
    public static CommandResult trySource(Path source, String lines) throws IOException {
        var runner = new ProcessRunner(java.time.Duration.ofSeconds(12));
        Path input = Files.createTempFile("piscine-saisie-", ".txt");
        try {
            Files.writeString(input, (lines.isEmpty() || lines.endsWith("\n")) ? lines : lines + "\n");
            var run = runner.runWithInput(source.getParent(), List.of(MavenTool.java(), "-Xmx128m",
                "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-Dstdin.encoding=UTF-8",
                source.toAbsolutePath().toString()), input);
            if (run.timedOut()) return CommandResult.error(
                "Le programme ne s’est pas arrêté en douze secondes. Vérifiez la condition de la boucle.\n");
            String transcript = run.stdout() + run.stderr();
            if (run.success()) return CommandResult.ok(transcript.isEmpty()
                ? "Aucune ligne affichée. Votre programme contient-il une instruction d’affichage ?\n" : transcript);
            if (run.stderr().contains("java.util.InputMismatchException")) {
                return CommandResult.error("Le type de la saisie ne correspond pas à la lecture demandée. "
                    + "Vérifiez par exemple si un entier est attendu.\n" + transcript);
            }
            if (run.stderr().contains("java.util.NoSuchElementException")) {
                return CommandResult.error("Il manque une saisie. Ajoutez une ligne pour chaque lecture attendue.\n"
                    + transcript);
            }
            return CommandResult.error(transcript);
        } finally {
            Files.deleteIfExists(input);
        }
    }

    public static CommandResult execute(Path six) throws IOException {
        Path project = six.resolve("projet");
        Path input = project.resolve("scenario.txt");
        if (!Files.isRegularFile(input)) return CommandResult.error("Fichier scenario.txt introuvable.\n");
        Files.createDirectories(project.resolve("donnees"));
        var runner = new ProcessRunner();
        var toolkit = new JavaToolkit(runner);
        Path output = Files.createTempDirectory("piscine-menu-");
        try {
            var compilation = toolkit.compile(List.of(six.resolve("src/main/java"), project.resolve("src")),
                output, null);
            if (!compilation.success()) return CommandResult.error("Compilation interrompue.\n" + compilation.stderr());
            var run = runner.runWithInput(project, List.of(toolkit.javaExe(), "-Xmx192m",
                "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-Dstdin.encoding=UTF-8",
                "-cp", output.toString(), "fr.piscine.taches.Main"), input);
            String transcript = run.stdout() + run.stderr();
            if (!run.success()) return CommandResult.error(transcript);
            return CommandResult.ok(transcript + "\nScénario terminé. Comparez le résultat avec votre prévision.\n");
        } finally {
            // Le dossier est neuf. Ne suivre aucun lien et conserver les sources ainsi que les données.
            try (var files = Files.walk(output)) {
                for (Path f : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(f);
            }
        }
    }
}
