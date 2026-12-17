package piscine.moulinette.console.ateliers;

import piscine.moulinette.console.checkers.FailureText;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Étapes 1 à 6. Le travail en cours sur les missions suivantes n’est jamais évalué.
 * Les tests du stagiaire sont exécutés et comptés. Les tests fournis décident aussi du verdict.
 */
public final class EarlyCheck {
    /** Dernière mission dont le plateau rejoue le code : les suivantes appartiennent au serveur Spring. */
    private static final int LAST_BOARD_STEP = 7;
    /** Première ligne du bilan écrit par la JVM de test ({@code TestLauncher.count}). */
    private static final Pattern SCORE = Pattern.compile("(\\d+)/(\\d+) tests réussis\\.\\n");

    private EarlyCheck() {}

    public static CommandResult verify(Mission mission, Path content, Path workspace) throws IOException {
        var tools = new JavaToolkit(new ProcessRunner(Duration.ofSeconds(18)));
        Path project = mission.folder(workspace);
        Path reference = mission.folder(content);
        Path main = project.resolve("src/main/java");
        Path learnerTests = project.resolve("src/test/java");
        Path temporary = Files.createTempDirectory("pj-verification-");
        try {
            Path output = Files.createDirectories(temporary.resolve("classes"));
            Path added = temporary.resolve("tests");
            List<Path> sources = new ArrayList<>();
            String classpath = tools.toolingClasspath();
            ReferenceTests.Plan plan;
            if (mission.game()) {
                Set<String> steps = new HashSet<>();
                for (int step = 1; step <= mission.step(); step++) {
                    sources.add(project.resolve(new Mission("luciole", step).gameFile()));
                    steps.add(Mission.PACKAGE + "Etape" + step + "Test.java");
                }
                // Une faute de frappe dans une mission future ne bloque pas celle du jour : les signatures
                // encore inutilisées viennent des fichiers de départ, prioritaires sur ceux du stagiaire.
                for (int step = mission.step() + 1; step <= LAST_BOARD_STEP; step++) {
                    sources.add(reference.resolve(new Mission("luciole", step).gameFile()));
                }
                for (String program : boardPrograms(mission.step())) {
                    sources.add(main.resolve(Mission.PACKAGE + program + ".java"));
                }
                plan = ReferenceTests.assemble(reference.resolve("src/test/java"), learnerTests, added, steps::contains);
                // Les classes ajoutées par le stagiaire sont compilées dès qu’un fichier vérifié les utilise.
                // Les classes Spring des missions 8 et 9 ne sont jamais demandées par le moteur.
                classpath = main + File.pathSeparator + learnerTests + File.pathSeparator + classpath;
            } else {
                sources.add(main);
                plan = ReferenceTests.assemble(reference.resolve("src/test/java"), learnerTests, added, name -> true);
            }
            sources.addAll(plan.sources());
            if (plan.tests().isEmpty() || sources.stream().anyMatch(Files::notExists)) {
                return CommandResult.error("Des sources ou des tests sont absents. Vérifiez le dossier de la mission.\n");
            }
            var compilation = tools.compile(sources, output, classpath);
            if (!compilation.success()) {
                String errors = compilation.stderr().replace(added.toString(), learnerTests.toString());
                String update = "";
                if (!mission.game() && ReferenceTests.updated(mission.id(), errors)) {
                    // Sans les tests d’origine, le code et les tests propres au stagiaire compilent-ils ?
                    var own = new ArrayList<Path>(List.of(main));
                    own.addAll(plan.learner());
                    Path alone = Files.createDirectories(temporary.resolve("stagiaire"));
                    if (tools.compile(own, alone, classpath).success()) {
                        update = ReferenceTests.updateNote(mission.id());
                    }
                }
                return CommandResult.error(ReferenceTests.interrupted(update, errors) + plan.compilationNote(errors));
            }
            String runtime = output + File.pathSeparator + tools.toolingClasspath();
            var result = tools.runJUnit(output, runtime, plan.tests(), true);
            if (result.timedOut()) return CommandResult.error("Le délai est dépassé. Revoyez les conditions de boucle.\n");
            if (!result.success()) {
                return CommandResult.error(result.stdout() + plan.restoredNote() + "Comparez le premier cas en échec au sujet.\n");
            }
            if (!plan.copies().isEmpty()) {
                // Seconde JVM : les compteurs restent ceux des fichiers du stagiaire.
                var origin = tools.runJUnit(output, runtime, List.copyOf(plan.copies().keySet()), false);
                if (origin.timedOut()) return CommandResult.error("Le délai est dépassé. Revoyez les conditions de boucle.\n");
                if (!origin.success()) {
                    int failing = (int) origin.stdout().lines().filter(line -> line.startsWith("✗ ")).count();
                    if (origin.stdout().contains("… Les cinq premiers échecs")) failing = Math.max(failing, 2);
                    return CommandResult.error(providedScore(result.stdout(), failing) + plan.restoredNote()
                        + WorkshopReport.modifiedHeader(failingFiles(tools, output, runtime, plan)) + origin.stdout()
                        + WorkshopReport.providedRequired(failing) + "Comparez le premier cas en échec au sujet.\n");
                }
            }
            if (mission.game()) BoardRunner.keep(workspace, output, mission.step());
            return CommandResult.ok(result.stdout() + plan.restoredNote());
        } catch (JavaToolkit.StoppedBeforeVerdictException e) {
            return stopped(e);
        } finally {
            try (var files = Files.walk(temporary)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(file);
            }
        }
    }

    /**
     * Le code vérifié a arrêté la JVM de test avant le verdict (System.exit, mémoire, plantage) :
     * c'est un échec du rendu, expliqué au stagiaire, et non une panne de l'outil.
     */
    static CommandResult stopped(JavaToolkit.StoppedBeforeVerdictException e) {
        return CommandResult.error(FailureText.stopped(e.details()));
    }

    /**
     * Fichiers du stagiaire dont la version fournie échoue. La seconde JVM ne dit pas quelle copie a échoué :
     * avec plusieurs copies, chacune est relancée seule, pour ne pas annoncer l’échec d’un fichier qui réussit.
     */
    private static List<String> failingFiles(JavaToolkit tools, Path classes, String runtime, ReferenceTests.Plan plan)
            throws IOException {
        if (plan.copies().size() == 1) return List.copyOf(plan.copies().values());
        var failing = new ArrayList<String>();
        for (var copy : new TreeMap<>(plan.copies()).entrySet()) {
            var run = tools.runJUnit(classes, runtime, List.of(copy.getKey()), false);
            if (run.timedOut() || run.exitCode() == 1) failing.add(copy.getValue());
        }
        // Des copies qui n’échouent qu’ensemble : aucune ne peut être désignée seule.
        return failing.isEmpty() ? List.copyOf(plan.copies().values()) : failing;
    }

    /**
     * Les tests du stagiaire réussissent tous, mais un test fourni échoue : comme aux ateliers, leur bilan
     * « N/M tests réussis. » ne doit pas se lire comme une réussite.
     */
    private static String providedScore(String learner, int failing) {
        Matcher score = SCORE.matcher(learner);
        if (!score.lookingAt()) return learner;
        return WorkshopReport.providedScore(Long.parseLong(score.group(1)), Long.parseLong(score.group(2)), failing)
            + learner.substring(score.end());
    }

    /** Programmes du plateau conservés avec le moteur validé. */
    private static List<String> boardPrograms(int step) {
        if (step < 4) return List.of("PremiersCaps");
        if (step == 4) return List.of("Itineraire");
        return List.of("Itineraire", "Resultat", "Regate");
    }
}
