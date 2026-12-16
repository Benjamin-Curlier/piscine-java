package piscine.moulinette.console.commands;

import piscine.moulinette.console.ateliers.Assessment;
import piscine.moulinette.console.ateliers.MavenTool;
import piscine.moulinette.console.ateliers.ConsoleProject;
import piscine.moulinette.console.ateliers.PracticeServer;
import piscine.moulinette.console.ateliers.ProjectCopy;
import piscine.moulinette.console.ateliers.WorkshopReport;
import piscine.moulinette.console.repl.ReplContext;
import piscine.moulinette.runner.ProcessRunner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Exercices du fil rouge. Ils ne modifient ni les branches Git ni les points des 66 exercices. */
public final class AtelierCommand implements Command {
    private final Path content;
    private final MavenTool maven;
    private final PracticeServer server = new PracticeServer();

    public AtelierCommand(Path contentRoot) {
        content = contentRoot;
        maven = new MavenTool(contentRoot);
    }

    public boolean serverRunning() { return server.running(); }
    public String activeLesson() { return server.lesson(); }
    public LucioleCommand gameCommand(Path content) { return new LucioleCommand(content, maven, server); }

    @Override public String name() { return "atelier"; }

    @Override public String shortHelp() {
        return "atelier <1 à 9> — exécuter ou vérifier un atelier. Menu CSV avec atelier projet. Serveur local avec atelier 8 demarrer, "
            + "atelier 9 demarrer ou atelier arreter. Évaluations avec atelier epreuve <1 à 9>, "
            + "atelier projet verifier et atelier final. Essai manuel avec atelier final demarrer";
    }

    @Override
    public CommandResult execute(ReplContext ctx, List<String> args) {
        try {
            if (args.equals(List.of("arreter"))) return server.stop(ctx.repoRoot());
            if (args.equals(List.of("projet", "verifier"))) {
                return new Assessment("projet-2").check(content, ctx.repoRoot(), maven);
            }
            if (args.equals(List.of("final", "demarrer"))) {
                return new Assessment("projet-final").startApi(content, ctx.repoRoot(), maven, server);
            }
            if (args.equals(List.of("final"))) {
                return new Assessment("projet-final").check(content, ctx.repoRoot(), maven);
            }
            if (args.size() == 2 && args.getFirst().equals("epreuve") && args.getLast().matches("[1-9]")) {
                return new Assessment("epreuve-" + args.getLast()).check(content, ctx.repoRoot(), maven);
            }
            if (args.equals(List.of("projet"))) {
                Path six = folder(ctx.repoRoot(), 6);
                if (six == null || !Files.isDirectory(six.resolve("projet"))) {
                    return CommandResult.error("Le dossier projet de l’atelier 6 est introuvable.\n");
                }
                CommandResult run = ConsoleProject.execute(six);
                Path history = ctx.repoRoot().resolve(".piscine/ateliers");
                Files.createDirectories(history);
                Files.writeString(history.resolve("projet-2.txt"), run.output());
                return run;
            }
            if (args.isEmpty() || !args.getFirst().matches("[1-9]")) return CommandResult.error(shortHelp() + "\n");
            int number = Integer.parseInt(args.getFirst());
            boolean start = args.size() == 2 && number >= 8 && args.getLast().equals("demarrer");
            if (args.size() > 1 && !start) return CommandResult.error(shortHelp() + "\n");
            Path project = folder(ctx.repoRoot(), number);
            if (project == null) return CommandResult.error("Atelier introuvable. Vérifiez le dossier ateliers.\n");
            CommandResult result;
            if (number == 1) {
                var run = new ProcessRunner().run(project, List.of(MavenTool.java(),
                    "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "MesTaches.java"));
                result = run.success() ? CommandResult.ok(run.stdout()) : CommandResult.error(run.stderr());
            } else {
                if (number >= 8 && server.running()) {
                    return CommandResult.error("Arrêtez d’abord l’application avec atelier arreter.\n");
                }
                if (start) return start(ctx.repoRoot(), project, number);
                // Les tests du stagiaire comptent, ceux de la distribution décident aussi du verdict.
                try (var copy = ProjectCopy.create(content, ctx.repoRoot(), project)) {
                    var run = maven.run(ctx.repoRoot(), copy.project(), false);
                    result = copy.clean(WorkshopReport.summarize(copy.project(), run, copy.plan()));
                }
            }
            Path history = ctx.repoRoot().resolve(".piscine/ateliers");
            Files.createDirectories(history);
            Files.writeString(history.resolve(number + ".txt"), result.output());
            if (result.exitCode() == 0) Files.writeString(history.resolve(number + ".ok"), "ok");
            else Files.deleteIfExists(history.resolve(number + ".ok"));
            return result;
        } catch (IOException e) {
            return CommandResult.error("Impossible de lancer l’atelier. " + e.getMessage() + "\n");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return CommandResult.error("Atelier interrompu.\n");
        }
    }

    /** Essai manuel : le JAR reste dans le dossier de l’atelier. Aucun résultat n’est enregistré. */
    private CommandResult start(Path root, Path project, int number) throws IOException, InterruptedException {
        String previous = server.stopPrevious(root);
        var run = maven.run(root, project, true);
        CommandResult launched = run.success() ? server.start(root, project, "atelier-" + number)
            : WorkshopReport.diagnostic(run);
        return new CommandResult(launched.exitCode(), previous + launched.output(), false);
    }

    public static Path folder(Path root, int number) throws IOException {
        Path dirs = root.resolve("ateliers");
        if (!Files.isDirectory(dirs)) return null;
        try (var stream = Files.list(dirs)) {
            return stream.filter(Files::isDirectory)
                .filter(p -> p.getFileName().toString().matches("0" + number + "-[a-z]+"))
                .sorted().findFirst().orElse(null);
        }
    }
}
