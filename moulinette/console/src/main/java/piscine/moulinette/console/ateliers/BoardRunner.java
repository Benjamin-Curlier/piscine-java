package piscine.moulinette.console.ateliers;

import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.runner.ProcessRunner;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

/** Le plateau utilise la dernière version validée de la mission choisie, même après un nettoyage Maven. */
public final class BoardRunner {
    private BoardRunner() {}

    private static Path file(Path root, int step) {
        return root.resolve(".piscine/luciole/moteur-" + step + ".jar");
    }

    public static void keep(Path root, Path classes, int step) throws IOException {
        Path dest = file(root, step);
        Files.createDirectories(dest.getParent());
        Path tmp = Files.createTempFile(dest.getParent(), ".jeu-", ".tmp");
        try {
            try (var jar = new JarOutputStream(Files.newOutputStream(tmp));
                 var files = Files.list(classes.resolve(Mission.PACKAGE))) {
                for (Path entry : files.sorted().toList()) {
                    String name = entry.getFileName().toString();
                    if (!name.endsWith(".class") || name.matches("(" + ReferenceTests.PREFIX + ")?Etape\\d+Test.*")) continue;
                    jar.putNextEntry(new JarEntry(Mission.PACKAGE + name));
                    Files.copy(entry, jar);
                    jar.closeEntry();
                }
            }
            Files.move(tmp, dest, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /** Aucun chemin ni nom de classe n’est fourni par le navigateur. */
    public static CommandResult run(Path root, MavenTool maven, List<String> args) throws IOException {
        boolean race = "regate".equals(args.getFirst());
        boolean trajet = "trajet".equals(args.getFirst());
        int offset = trajet ? 1 : 2;
        if (args.size() < offset || args.size() > offset + 1
                || (!trajet && !args.get(1).matches(race ? "[5-7]" : "[1-7]"))) {
            return CommandResult.error("Utilisez luciole pont 1 à 7 ou luciole regate 5 à 7, puis les caps.\n");
        }
        int step = trajet ? 4 : Integer.parseInt(args.get(1));
        String caps = args.size() == offset ? "" : args.getLast();
        if (!caps.matches("[NESO]{0,20}")) return CommandResult.error("Utilisez au plus vingt caps N, E, S ou O.\n");
        Path jar = file(root, step);
        if (!Files.isRegularFile(jar)) {
            return CommandResult.error("Validez la mission " + step + " pour utiliser ce plateau.\n");
        }
        String classpath = jar.toString();
        if (race && step == 7) classpath += File.pathSeparator + maven.h2Driver(root);
        String program = race ? "Regate" : step < 4 ? "PremiersCaps" : "Itineraire";
        var cmd = new ArrayList<>(List.of(MavenTool.java(), "-Xmx96m",
            "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp", classpath,
            "fr.piscine.luciole." + program));
        if (race || step < 4) cmd.add(String.valueOf(step));
        cmd.add(caps);
        Path project = new Mission("luciole", step).folder(root);
        var run = new ProcessRunner(Duration.ofSeconds(8)).run(project, cmd);
        if (run.timedOut()) return CommandResult.error("Le programme ne s’arrête pas. Revoyez vos boucles.\n");
        return run.success() ? CommandResult.ok(run.stdout()) : CommandResult.error(run.stderr());
    }
}
