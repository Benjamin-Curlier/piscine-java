package piscine.moulinette.console;

import piscine.moulinette.console.checkers.CompileChecker;
import piscine.moulinette.console.checkers.JavaToolkit;
import piscine.moulinette.console.checkers.MutationChecker;
import piscine.moulinette.console.checkers.PrivateTestChecker;
import piscine.moulinette.console.checkers.PublicTestChecker;
import piscine.moulinette.console.checkers.StyleChecker;
import piscine.moulinette.console.commands.AtelierCommand;
import piscine.moulinette.console.commands.CommandRegistry;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.console.git.ProcessGitClient;
import piscine.moulinette.console.repl.ReplContext;
import piscine.moulinette.console.trigger.MoulinetteRunner;
import piscine.moulinette.console.trigger.SubmissionTrigger;
import piscine.moulinette.console.workspace.ExerciseCatalog;
import piscine.moulinette.console.workspace.LocalWorkspaceInitializer;
import piscine.moulinette.console.workspace.PreviousVersions;
import piscine.moulinette.framework.Checker;
import piscine.moulinette.runner.ProcessRunner;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Façade « bibliothèque » de la console : une session = un workspace stagiaire câblé
 * (git, catalogue d'exos, checkers, trigger d'évaluation). Tout front (REPL terminal,
 * GUI web) exécute des lignes de commande via {@link #execute(String)} et reçoit un
 * {@link CommandResult} — aucune écriture directe sur stdout.
 */
public final class ConsoleSession {

    private final ReplContext ctx;
    private final CommandRegistry registry;
    private final List<String> notices;

    private ConsoleSession(ReplContext ctx, CommandRegistry registry, List<String> notices) {
        this.ctx = ctx;
        this.registry = registry;
        this.notices = List.copyOf(notices);
    }

    /** Câblage complet sur un workspace réel (extrait de Main.runRepl). */
    public static ConsoleSession open(Path repo, Path piscineRepo) {
        // Les processus javac/JUnit changent de dossier de travail.
        repo = repo.toAbsolutePath().normalize();
        piscineRepo = piscineRepo.toAbsolutePath().normalize();
        var git = new ProcessGitClient();
        ExerciseCatalog catalog = ExerciseCatalog.scan(piscineRepo.resolve("exercises"));
        String refreshed = PreviousVersions.summary(LocalWorkspaceInitializer.supplyPublicFiles(repo, catalog, git));
        var toolkit = new JavaToolkit(new ProcessRunner());
        Path styleConfig = StyleChecker.extractBundledConfig();
        List<Checker> checkers = List.of(
            new CompileChecker(toolkit),
            new PublicTestChecker(toolkit),
            new PrivateTestChecker(toolkit),
            new MutationChecker(toolkit), // ne s'active que sur les exos « écriture de tests » (mutants/)
            new StyleChecker(toolkit, styleConfig));
        var runner = new MoulinetteRunner.Default(catalog, checkers, repo.resolve(".piscine/reports"));
        var trigger = new SubmissionTrigger(runner);
        var ctx = new ReplContext(repo, git, catalog, Mode.LOCAL);
        var registry = CommandRegistry.defaults(trigger);
        if (java.nio.file.Files.isDirectory(piscineRepo.resolve("ateliers"))) {
            var workshop = new AtelierCommand(piscineRepo);
            registry.register(workshop);
            if (java.nio.file.Files.isDirectory(piscineRepo.resolve("ateliers/luciole"))) {
                registry.register(workshop.gameCommand(piscineRepo));
            }
        }
        return new ConsoleSession(ctx, registry, refreshed.isEmpty() ? List.of() : List.of(refreshed));
    }

    /** Assemblage manuel (tests, fronts custom) : contexte et registry fournis par l'appelant. */
    public static ConsoleSession of(ReplContext ctx, CommandRegistry registry) {
        return new ConsoleSession(ctx, registry, List.of());
    }

    /** Messages du démarrage à montrer une fois au stagiaire, par exemple les fichiers d’origine mis à jour. */
    public List<String> notices() { return notices; }

    /** Tokenise (guillemets doubles respectés) puis dispatch une ligne de commande. */
    public synchronized CommandResult execute(String line) {
        return registry.dispatch(ctx, tokenize(line));
    }

    public boolean serverRunning() {
        return registry.all().stream().anyMatch(c -> c instanceof AtelierCommand lab && lab.serverRunning());
    }

    public String activeLesson() {
        return registry.all().stream().filter(AtelierCommand.class::isInstance)
            .map(AtelierCommand.class::cast).map(AtelierCommand::activeLesson).findFirst().orElse("");
    }

    public String currentBranch() { return ctx.currentBranch(); }

    public Path repoRoot() { return ctx.repoRoot(); }

    /** Catalogue des exercices (peut être null sur un assemblage manuel de test). */
    public ExerciseCatalog catalog() { return ctx.catalog(); }

    /**
     * Découpe une ligne en jetons, en respectant les guillemets doubles.
     * Exemple : {@code git commit -m "mon message"} → [git, commit, -m, mon message].
     */
    static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        boolean hasToken = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
                hasToken = true;
            } else if (Character.isWhitespace(c) && !inQuotes) {
                if (hasToken) { tokens.add(cur.toString()); cur.setLength(0); hasToken = false; }
            } else {
                cur.append(c);
                hasToken = true;
            }
        }
        if (hasToken) tokens.add(cur.toString());
        return tokens;
    }
}
