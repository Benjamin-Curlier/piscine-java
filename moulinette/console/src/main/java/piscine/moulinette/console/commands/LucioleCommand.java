package piscine.moulinette.console.commands;

import piscine.moulinette.console.ateliers.MavenTool;
import piscine.moulinette.console.ateliers.EarlyCheck;
import piscine.moulinette.console.ateliers.Mission;
import piscine.moulinette.console.ateliers.PracticeServer;
import piscine.moulinette.console.ateliers.WorkshopReport;
import piscine.moulinette.console.repl.ReplContext;
import piscine.moulinette.runner.ProcessRunner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/** Cap Luciole et les 18 escales partagent le Maven embarqué et le serveur des ateliers. */
public final class LucioleCommand implements Command {
    private final Path content;
    private final MavenTool maven;
    private final PracticeServer server;

    LucioleCommand(Path content, MavenTool maven, PracticeServer server) {
        this.content = content;
        this.maven = maven;
        this.server = server;
    }

    @Override public String name() { return "luciole"; }

    @Override public String shortHelp() {
        return "luciole 1 à 9, luciole enquete 1 à 9, luciole defi 1 à 9, luciole trajet NEO, "
            + "luciole 8 demarrer, luciole 9 demarrer ou luciole arreter";
    }

    @Override public CommandResult execute(ReplContext ctx, List<String> args) {
        Path root = ctx.repoRoot();
        try {
            if (args.equals(List.of("arreter"))) return server.stop();
            if (args.isEmpty() || args.size() > 2) return CommandResult.error(shortHelp() + "\n");
            if (args.getFirst().equals("trajet")) {
                return travel(root, args.size() == 1 ? "" : args.get(1));
            }
            boolean start = args.size() == 2 && args.getLast().equals("demarrer");
            boolean independent = args.size() == 2 && List.of("enquete", "defi").contains(args.getFirst());
            String number = independent ? args.getLast() : args.getFirst();
            if (!number.matches("[1-9]") || (args.size() == 2 && !independent && !start)
                    || (start && !number.matches("[89]"))) return CommandResult.error(shortHelp() + "\n");
            var mission = new Mission(independent ? args.getFirst() : "luciole", Integer.parseInt(number));
            Path project = mission.folder(root);
            if (!Files.isDirectory(mission.folder(content)) || !Files.isRegularFile(project.resolve("pom.xml"))) {
                return CommandResult.error("Mission introuvable. Vérifiez le dossier ateliers.\n");
            }
            if (server.running() && (start || (mission.game() && server.lesson().startsWith("luciole-")))) {
                return CommandResult.error("Arrêtez d’abord le serveur avec luciole arreter.\n");
            }
            CommandResult result;
            if (mission.step() <= 6) {
                result = EarlyCheck.verify(mission, content, root);
            } else {
                var run = maven.run(root, project, start, mission.game() && !start ? mission.testFilter() : null);
                if (start) return run.success() ? server.start(project, mission.id()) : WorkshopReport.diagnostic(run);
                result = WorkshopReport.summarize(project, run);
            }
            if (result.exitCode() == 0) {
                if (mission.game() && mission.step() > 6) {
                    for (int step = 1; step <= mission.step(); step++) {
                        Path report = project.resolve("target/surefire-reports/TEST-fr.piscine.luciole.Etape" + step + "Test.xml");
                        if (!Files.isRegularFile(report)) {
                            return CommandResult.error("Tests de la mission " + step + " introuvables.\n");
                        }
                    }
                }
                String note = switch (mission.type()) {
                    case "enquete" -> "Expliquez la cause et donnez un second exemple qui aurait échoué.";
                    case "defi" -> "Défi réussi. Inventez une variante et montrez-la au formateur.";
                    default -> mission.step() == 4 ? "Votre moteur est prêt. Prenez la barre avec votre code."
                        : "Mission réussie. Présentez votre variante avant de continuer.";
                };
                result = CommandResult.ok(result.output().lines().findFirst().orElse("") + "\n" + note + "\n");
            }
            mission.recordResult(root, result.exitCode() == 0, result.output());
            return result;
        } catch (IOException e) {
            return CommandResult.error("Vérifiez les fichiers de la mission avec le formateur. " + e.getMessage() + "\n");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return CommandResult.error("Mission interrompue.\n");
        }
    }

    /** Le navigateur ne fournit qu’une suite de caps. Le processus isolé exécute le moteur du stagiaire. */
    private CommandResult travel(Path workspace, String route) throws IOException {
        if (!route.matches("[NESO]{0,20}")) return CommandResult.error("Utilisez au plus vingt caps N, E, S ou O.\n");
        Path project = new Mission("luciole", 4).folder(workspace);
        Path classes = project.resolve("target/classes");
        if (!Files.isRegularFile(classes.resolve(Mission.PACKAGE + "Itineraire.class"))) {
            return CommandResult.error("Lancez les tests de la mission 4 avant de prendre la barre.\n");
        }
        var run = new ProcessRunner(Duration.ofSeconds(6)).run(project,
            List.of(MavenTool.java(), "-Xmx96m", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", classes.toString(), "fr.piscine.luciole.Itineraire", route));
        if (run.timedOut()) return CommandResult.error("Le programme ne s’arrête pas. Revoyez vos boucles.\n");
        return run.success() ? CommandResult.ok(run.stdout()) : CommandResult.error(run.stderr());
    }
}
