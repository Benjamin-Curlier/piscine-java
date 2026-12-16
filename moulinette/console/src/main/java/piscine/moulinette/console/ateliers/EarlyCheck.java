package piscine.moulinette.console.ateliers;

import piscine.moulinette.console.checkers.JavaToolkit;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.runner.ProcessRunner;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Étapes 1 à 6. Le travail en cours sur les missions suivantes n’est jamais évalué. */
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
            if (mission.step() < 4) {
                sources.add(classes.resolve("PremiersCaps.java"));
                completeWithStarters(mission, reference, sources, 3);
            } else {
                sources.add(classes.resolve("Itineraire.java"));
            }
            if (mission.step() >= 5) {
                sources.add(classes.resolve("Resultat.java"));
                sources.add(classes.resolve("Regate.java"));
                completeWithStarters(mission, reference, sources, 7);
            }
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
            if (mission.game()) BoardRunner.keep(workspace, output, mission.step());
            return CommandResult.ok(result.stdout());
        } finally {
            try (var files = Files.walk(output)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(file);
            }
        }
    }

    // Une faute de frappe dans une mission future du stagiaire ne doit pas bloquer celle du jour.
    // Les signatures non encore utilisées par le plateau viennent des fichiers de départ fournis.
    private static void completeWithStarters(Mission mission, Path reference, List<Path> sources, int end) {
        for (int i = mission.step() + 1; i <= end; i++) {
            sources.add(reference.resolve(new Mission("luciole", i).gameFile()));
        }
    }
}
