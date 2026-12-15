package piscine.moulinette.console.ateliers;

import piscine.moulinette.console.checkers.JavaToolkit;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.runner.ProcessRunner;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Étapes 1 à 6. Les classes des missions suivantes et les outils Spring ne sont pas nécessaires. */
public final class EarlyCheck {
    private EarlyCheck() {}

    public static CommandResult verify(Mission mission, Path content, Path workspace) throws IOException {
        var tools = new JavaToolkit(new ProcessRunner(Duration.ofSeconds(18)));
        Path project = mission.folder(workspace);
        Path reference = mission.folder(content);
        List<Path> sources = new ArrayList<>();
        List<String> tests = new ArrayList<>();
        if (mission.game()) {
            for (int step = 1; step <= mission.step(); step++) {
                var stage = new Mission("luciole", step);
                sources.add(project.resolve(stage.gameFile()));
                sources.add(reference.resolve(stage.gameTest()));
                tests.add("fr.piscine.luciole.Etape" + step + "Test");
            }
            Path classes = project.resolve("src/main/java/" + Mission.PACKAGE);
            if (mission.step() >= 4) sources.add(classes.resolve("Itineraire.java"));
            if (mission.step() >= 5) sources.add(classes.resolve("Resultat.java"));
        } else {
            Path testDir = reference.resolve("src/test/java");
            sources.add(project.resolve("src/main/java"));
            sources.add(testDir);
            try (var files = Files.walk(testDir)) {
                files.filter(p -> p.toString().endsWith("Test.java")).sorted()
                    .map(p -> testDir.relativize(p).toString().replace(File.separatorChar, '.').replaceFirst("\\.java$", ""))
                    .forEach(tests::add);
            }
        }
        if (tests.isEmpty() || sources.stream().anyMatch(Files::notExists)) {
            return CommandResult.error("Des sources ou des tests sont absents. Vérifiez le dossier de la mission.\n");
        }
        Path output = Files.createTempDirectory("pj-verification-");
        try {
            var compilation = tools.compile(sources, output, tools.toolingClasspath());
            if (!compilation.success()) return CommandResult.error("Compilation interrompue.\n" + compilation.stderr());
            var result = tools.runJUnit(output, output + File.pathSeparator + tools.toolingClasspath(), tests, true);
            if (result.timedOut()) return CommandResult.error("Le délai est dépassé. Revoyez les conditions de boucle.\n");
            if (!result.success()) {
                return CommandResult.error(result.stdout() + "Comparez le premier cas en échec au sujet.\n");
            }
            if (mission.game() && mission.step() >= 4) {
                // Seulement le moteur testé. Le plateau n'évalue pas les fichiers d'une étape ultérieure.
                Path runtime = project.resolve("target/classes/" + Mission.PACKAGE);
                Files.createDirectories(runtime);
                for (String name : List.of("Depart", "Navigation", "Eclairage", "Traversee", "Itineraire")) {
                    Path folder = output.resolve(Mission.PACKAGE);
                    try (var files = Files.list(folder)) {
                        for (Path file : files.filter(p -> p.getFileName().toString()
                            .matches(name + "(\\$.*)?\\.class")).toList()) {
                            Files.copy(file, runtime.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                }
            }
            return CommandResult.ok(result.stdout());
        } finally {
            try (var files = Files.walk(output)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(file);
            }
        }
    }
}
