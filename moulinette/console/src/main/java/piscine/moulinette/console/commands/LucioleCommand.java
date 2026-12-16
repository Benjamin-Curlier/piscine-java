package piscine.moulinette.console.commands;

import piscine.moulinette.console.ateliers.MavenTool;
import piscine.moulinette.console.ateliers.BoardRunner;
import piscine.moulinette.console.ateliers.EarlyCheck;
import piscine.moulinette.console.ateliers.Mission;
import piscine.moulinette.console.ateliers.PracticeServer;
import piscine.moulinette.console.ateliers.ProjectCopy;
import piscine.moulinette.console.ateliers.ReferenceTests;
import piscine.moulinette.console.ateliers.WorkshopReport;
import piscine.moulinette.console.repl.ReplContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
            + "luciole pont 1 à 7, luciole regate 5 à 7, luciole 8 demarrer, luciole 9 demarrer ou luciole arreter";
    }

    @Override public CommandResult execute(ReplContext ctx, List<String> args) {
        Path root = ctx.repoRoot();
        try {
            if (args.equals(List.of("arreter"))) return server.stop(root);
            if (!args.isEmpty() && List.of("trajet", "pont", "regate").contains(args.getFirst())) {
                return BoardRunner.run(root, maven, args);
            }
            if (args.isEmpty() || args.size() > 2) return CommandResult.error(shortHelp() + "\n");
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
            if (start) {
                // Essai manuel : le JAR reste dans le projet du stagiaire. Aucun résultat n’est enregistré.
                String previous = server.stopPrevious(root);
                var run = maven.run(root, project, true);
                CommandResult launched = run.success() ? server.start(root, project, mission.id())
                    : WorkshopReport.diagnostic(run);
                return new CommandResult(launched.exitCode(), previous + launched.output(), false);
            }
            CommandResult result = mission.step() <= 6 ? EarlyCheck.verify(mission, content, root) : verify(mission, root);
            if (result.exitCode() == 0) {
                String note = switch (mission.type()) {
                    case "enquete" -> "Expliquez la cause et donnez un second exemple qui aurait échoué.";
                    case "defi" -> "Défi réussi. Inventez une variante et prévoyez son résultat avant de la tester.";
                    default -> mission.step() == 4 ? "Votre moteur est prêt. Prenez la barre avec votre code."
                        : "Mission réussie. Essayez une variante de votre choix avant de continuer.";
                };
                result = CommandResult.ok(result.output().lines().findFirst().orElse("") + "\n" + note + "\n");
            }
            mission.recordResult(root, result.exitCode() == 0, result.output());
            return result;
        } catch (IOException e) {
            return CommandResult.error("Vérification impossible. " + e.getMessage()
                + "\nVérifiez les fichiers de la mission avec Mes fichiers, puis réessayez.\n");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return CommandResult.error("Mission interrompue.\n");
        }
    }

    /** Étapes 7 à 9 et escales correspondantes : Maven sur une copie, avec les tests d’origine. */
    private CommandResult verify(Mission mission, Path root) throws IOException {
        try (var copy = ProjectCopy.create(content, root, mission.folder(root))) {
            Path project = copy.project();
            var run = maven.run(root, project, false, mission.game() ? copy.plan().filter(mission.testFilter()) : null);
            CommandResult result = copy.clean(WorkshopReport.summarize(project, run, copy.plan()));
            if (result.exitCode() != 0 || !mission.game()) return result;
            for (int step = 1; step <= mission.step(); step++) {
                Path reports = project.resolve("target/surefire-reports");
                String name = "TEST-" + Mission.PACKAGE.replace('/', '.') + "%sEtape" + step + "Test.xml";
                // Un fichier vidé de ses tests est représenté par sa version d’origine.
                if (!Files.isRegularFile(reports.resolve(name.formatted("")))
                        && !Files.isRegularFile(reports.resolve(name.formatted(ReferenceTests.PREFIX)))) {
                    return CommandResult.error("Tests de la mission " + step + " introuvables.\n");
                }
            }
            if (mission.step() == 7) BoardRunner.keep(root, project.resolve("target/classes"), mission.step());
            return result;
        }
    }
}
