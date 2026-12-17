package piscine.moulinette.console.ateliers;

import org.w3c.dom.Element;
import piscine.moulinette.console.checkers.FailureText;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.runner.ProcessResult;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Retour court. Un échec de construction reste distinct d’une assertion du stagiaire. */
public final class WorkshopReport {
    private static final String INTERRUPTED = "Vérification interrompue. Lisez la première erreur. "
        + "Vérifiez le fichier, le numéro de ligne et les outils disponibles.\n";
    /** Retrait des lignes sous le nom d’un test en échec. */
    private static final String MARGIN = "  ";
    /** Erreur de javac transmise par le plugin de compilation : « [ERROR] /…/Titres.java:[12,5] cannot find symbol ». */
    private static final Pattern COMPILER_ERROR = Pattern.compile("\\[ERROR] .+\\.java:\\[\\d+(?:,\\d+)?] .*");
    /** Suite d’une erreur de javac (« symbol: », « location: »), avec ou sans « [ERROR] » selon le bloc de Maven. */
    private static final Pattern CONTINUATION = Pattern.compile("(?:\\[ERROR] )?\\s{2}\\S.*");
    private static final int COMPILER_ERRORS_SHOWN = 5;
    /** Lignes de Maven qui n’expliquent rien au stagiaire : aide générale, liens et pile d’appels. */
    private static final Pattern BOILERPLATE = Pattern.compile("\\[ERROR]\\s*(?:-> \\[Help \\d+]"
        + "|To see the full stack trace of the errors.*|Re-run Maven using the -X switch.*"
        + "|For more information about the errors and possible solutions.*|\\[Help \\d+] .*"
        + "|After correcting the problems, you can resume the build.*|mvn <args> .*|at .*)?\\s*");
    private static final Pattern HELP_SUFFIX = Pattern.compile("\\s*-> \\[Help \\d+]\\s*$");
    /** Surefire signale une JVM de test arrêtée avant la fin : System.exit, Runtime.halt ou plantage. */
    private static final Pattern FORK_CRASH = Pattern.compile("(?m)^\\[ERROR] (?:ExecutionException )?"
        + "(?:The forked VM terminated without|.*VM crash or System\\.exit called|Crashed tests:)");
    /** Mémoire épuisée dans la JVM de test : JUnit laisse remonter l’erreur, Surefire la recopie. */
    private static final Pattern FORK_MEMORY = Pattern.compile(
        "(?m)^\\[ERROR] There was an error in the forked process\\R\\[ERROR] (?<error>java\\.lang\\.OutOfMemoryError.*)$");
    private static final Pattern CRASHED = Pattern.compile(
        "(?m)^\\[ERROR] Crashed tests:\\R(?<classes>(?:\\[ERROR] [\\w$.]+[ \\t]*(?:\\R|\\z))+)");
    /** Classe de test commencée dans la JVM de test. Sans elle, cette JVM n’a pas pu démarrer les tests. */
    private static final Pattern RUNNING = Pattern.compile("(?m)^\\[INFO] Running [\\w$.]+[ \\t]*$");
    /** Spring n’a pas pu démarrer le contexte d’un test : la cause n’est que dans la pile d’appels du rapport. */
    private static final String CONTEXT_FAILED = "Failed to load ApplicationContext";
    /** Tests suivants du même contexte : Spring ne retente pas le démarrage et ne redonne pas la cause. */
    private static final String CONTEXT_SKIPPED = "ApplicationContext failure threshold";

    private WorkshopReport() {}

    /**
     * Échec lu dans le rapport : message et type de l’exception, {@code assertion} pour un élément failure.
     * {@code context} vaut {@code null}, sauf si Spring n’a pas pu démarrer : il contient alors la cause lue
     * dans la pile d’appels, vide si ce rapport ne la donne pas.
     */
    private record Problem(String message, String type, boolean assertion, String context) {}

    private record Case(String owner, String name, Problem problem) {}

    public static CommandResult summarize(Path project, ProcessResult execution) throws IOException {
        return summarize(project, execution, ReferenceTests.Plan.NONE);
    }

    /**
     * Les chiffres affichés sont ceux des fichiers du stagiaire. Une copie d’origine qui échoue empêche la
     * réussite et n’est détaillée que si le test du même nom ne l’a pas déjà signalé.
     */
    public static CommandResult summarize(Path project, ProcessResult execution, ReferenceTests.Plan plan)
            throws IOException {
        if (execution.timedOut()) {
            return CommandResult.error("Le délai est dépassé. Vérifiez la condition d’arrêt des boucles "
                + "et l’absence de lecture au clavier dans les tests.\n");
        }
        // Un arrêt de Java rend les rapports incomplets : les tests écrits avant ne donnent pas le verdict.
        String stop = execution.success() ? null : stopped(output(execution), plan);
        if (stop != null) return CommandResult.error(stop);
        Path reports = project.resolve("target/surefire-reports");
        if (!Files.isDirectory(reports)) return diagnostic(execution, plan);
        var learner = new ArrayList<Case>();
        var origin = new ArrayList<Case>();
        for (Case test : read(reports)) {
            String copied = plan.copies().get(test.owner());
            if (copied == null) learner.add(test);
            else origin.add(new Case(copied, test.name(), test.problem()));
        }
        // Un fichier du stagiaire sans aucun test exécuté est représenté par sa version d’origine.
        Set<String> present = new HashSet<>();
        learner.forEach(test -> present.add(test.owner()));
        for (Case test : List.copyOf(origin)) {
            if (!present.contains(test.owner())) {
                learner.add(test);
                origin.remove(test);
            }
        }
        var failed = new HashSet<String>();
        var failures = new StringBuilder();
        var start = new SpringStart(learner, origin);
        int passed = 0;
        for (Case test : learner) {
            if (test.problem() == null) {
                passed++;
            } else {
                failed.add(test.owner() + "#" + test.name());
                failures.append(bullet(test, start));
            }
        }
        var originFailures = new TreeMap<String, StringBuilder>();
        int originFailed = 0;
        for (Case test : origin) {
            if (test.problem() == null) continue;
            originFailed++;
            if (failed.contains(test.owner() + "#" + test.name())) continue;
            originFailures.computeIfAbsent(test.owner(), owner -> new StringBuilder()).append(bullet(test, start));
        }
        boolean anyFailure = !failures.isEmpty() || originFailed > 0;
        if (learner.isEmpty() || (!execution.success() && !anyFailure)) return diagnostic(execution, plan);
        // Tous les tests du stagiaire réussissent, mais pas un test fourni : le bilan ne doit pas se lire comme
        // une réussite. Les autres cas gardent la ligne « N/M tests réussis. » lue par les scripts de recette.
        boolean onlyProvided = failures.isEmpty() && originFailed > 0;
        String score = (onlyProvided ? providedScore(passed, learner.size(), originFailed)
            : passed + "/" + learner.size() + " tests réussis.\n") + plan.restoredNote();
        if (!anyFailure) return CommandResult.ok(score + "Essayez maintenant une variante sans regarder le corrigé.\n");
        var text = new StringBuilder(score).append(failures);
        if (!originFailures.isEmpty()) {
            text.append(modifiedHeader(List.copyOf(originFailures.keySet())));
            originFailures.values().forEach(text::append);
        }
        text.append(onlyProvided
            ? providedRequired(originFailed) + (originFailed == 1 ? "Comparez son exemple au résultat de votre méthode.\n"
                : "Comparez leurs exemples au résultat de votre méthode.\n")
            : "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
        return CommandResult.error(text.toString());
    }

    /** Bilan des tests du stagiaire, tous réussis, quand un test fourni échoue encore. */
    static String providedScore(long passed, long total, int failing) {
        return "Vos tests : " + passed + "/" + total + " réussis, mais "
            + (failing == 1 ? "un test fourni échoue.\n" : "des tests fournis échouent.\n");
    }

    /** Début de la dernière ligne quand seuls des tests fournis échouent. */
    static String providedRequired(int failing) {
        return failing == 1 ? "Le test fourni reste exigé. " : "Les tests fournis restent exigés. ";
    }

    /** Annonce les versions fournies en échec, pour des fichiers de test que le stagiaire a modifiés. */
    static String modifiedHeader(List<String> classes) {
        List<String> files = classes.stream().map(c -> ReferenceTests.simpleName(c) + ".java").sorted().toList();
        return files.size() == 1
            ? "Vous avez modifié " + files.getFirst() + " : c’est permis, mais la version fournie de ce fichier "
                + "s’exécute aussi, et elle échoue :\n"
            : "Vous avez modifié " + ReferenceTests.enumerate(files) + " : c’est permis, mais les versions fournies "
                + "de ces fichiers s’exécutent aussi, et elles échouent :\n";
    }

    private static String bullet(Case test, SpringStart start) {
        Problem problem = test.problem();
        String lines = problem.context() == null ? null : start.describe(problem);
        if (lines == null) lines = FailureText.describe(problem.message(), problem.type(), problem.assertion(), MARGIN);
        return "• " + test.name() + "\n" + lines;
    }

    /**
     * Démarrage de Spring impossible. Tous les tests du contexte échouent pour la même cause, que Spring ne donne
     * qu’une fois : dans la pile d’appels du premier test exécuté, qui n’est pas toujours le premier affiché.
     * Le premier test affiché reçoit cette cause, les suivants renvoient à lui.
     */
    private static final class SpringStart {
        /** Première cause lue dans les rapports, vide si aucun ne la donne. */
        private final String known;
        private final Set<String> shown = new HashSet<>();
        private boolean explained;

        SpringStart(List<Case> learner, List<Case> origin) {
            known = Stream.concat(learner.stream(), origin.stream())
                .map(Case::problem).filter(problem -> problem != null && problem.context() != null)
                .map(Problem::context).filter(cause -> !cause.isEmpty()).findFirst().orElse("");
        }

        /** Lignes sous le nom du test ; {@code null} pour garder le texte de l’exception. */
        String describe(Problem problem) {
            String cause = problem.context().isEmpty() ? known : problem.context();
            if (cause.isEmpty()) {
                // Aucun rapport ne donne la cause : le premier test garde le texte de Spring, les autres y renvoient.
                if (!explained) {
                    explained = true;
                    return null;
                }
                return FailureText.springFailed(null, MARGIN);
            }
            explained = true;
            return FailureText.springFailed(shown.add(cause) ? cause : null, MARGIN);
        }
    }

    private static List<Case> read(Path reports) throws IOException {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setExpandEntityReferences(false);
        var cases = new ArrayList<Case>();
        try (var paths = Files.newDirectoryStream(reports, "TEST-*.xml")) {
            var sorted = new ArrayList<Path>();
            paths.forEach(sorted::add);
            sorted.sort(null);
            for (Path path : sorted) {
                var document = factory.newDocumentBuilder().parse(path.toFile());
                var nodes = document.getElementsByTagName("testcase");
                for (int i = 0; i < nodes.getLength(); i++) {
                    var test = (Element) nodes.item(i);
                    if (test.getElementsByTagName("skipped").getLength() > 0) continue;
                    Problem problem = null;
                    // Surefire range les AssertionError dans failure, les autres exceptions dans error.
                    for (String tag : List.of("failure", "error")) {
                        if (problem == null && test.getElementsByTagName(tag).item(0) instanceof Element element) {
                            String message = element.getAttribute("message");
                            String type = element.getAttribute("type");
                            problem = new Problem(message, type, tag.equals("failure"), context(message, type, element));
                        }
                    }
                    String owner = test.getAttribute("classname");
                    int nested = owner.indexOf('$');
                    cases.add(new Case(nested < 0 ? owner : owner.substring(0, nested), test.getAttribute("name"), problem));
                }
            }
        } catch (org.xml.sax.SAXException | javax.xml.parsers.ParserConfigurationException e) {
            throw new IOException("Rapport de tests illisible", e);
        }
        return cases;
    }

    /**
     * Cause d’un démarrage de Spring impossible, lue dans la pile d’appels que Surefire range dans l’élément ;
     * vide pour un test suivant du même contexte ; {@code null} si l’échec ne vient pas du démarrage de Spring.
     */
    private static String context(String message, String type, Element element) {
        if (!type.equals("java.lang.IllegalStateException")) return null;
        if (message.startsWith(CONTEXT_FAILED)) return FailureText.rootCause(element.getTextContent());
        return message.startsWith(CONTEXT_SKIPPED) ? "" : null;
    }

    public static CommandResult diagnostic(ProcessResult execution) {
        return diagnostic(execution, ReferenceTests.Plan.NONE);
    }

    public static CommandResult diagnostic(ProcessResult execution, ReferenceTests.Plan plan) {
        String output = output(execution);
        String stop = execution.success() ? null : stopped(output, plan);
        if (stop != null) return CommandResult.error(stop);
        String error = compilerErrors(output);
        if (error.isEmpty()) error = otherErrors(output);
        if (error.isBlank()) error = output.substring(Math.max(0, output.length() - 1500)).strip();
        return CommandResult.error(INTERRUPTED + error + "\n" + plan.compilationNote(error));
    }

    private static String output(ProcessResult execution) {
        return execution.stdout() + "\n" + execution.stderr();
    }

    /**
     * Arrêt de Java pendant les tests, reconnu dans la sortie de Surefire : même texte que la vérification sans
     * Maven ({@link FailureText#stopped}), suivi du fichier de test concerné quand Surefire le nomme.
     * Une JVM de test qui n’a commencé aucun test (option refusée, Java introuvable) est une panne de l’outil,
     * comme pour la vérification sans Maven : ses lignes d’erreur restent données par {@link #diagnostic}.
     *
     * @return le retour au stagiaire, ou {@code null} si la sortie ne signale aucun arrêt
     */
    static String stopped(String output, ReferenceTests.Plan plan) {
        Matcher crashed = CRASHED.matcher(output);
        boolean started = crashed.find() || RUNNING.matcher(output).find();
        if (!started) return null;
        Matcher memory = FORK_MEMORY.matcher(output);
        if (memory.find()) return FailureText.stopped(memory.group("error").strip());
        if (!FORK_CRASH.matcher(output).find()) return null;
        var files = new LinkedHashSet<String>();
        for (crashed.reset(); crashed.find(); ) {
            for (String line : crashed.group("classes").lines().toList()) {
                String name = line.substring("[ERROR] ".length()).strip();
                if (name.contains("$")) name = name.substring(0, name.indexOf('$'));
                // Une copie d’origine désigne le fichier du stagiaire qu’elle double, dont elle est la version fournie.
                String learner = plan.copies().get(name);
                files.add(learner == null ? ReferenceTests.simpleName(name) + ".java"
                    : "la version fournie de " + ReferenceTests.simpleName(learner) + ".java");
            }
        }
        String detail = files.isEmpty() ? ""
            : "Arrêt pendant les tests de " + ReferenceTests.enumerate(List.copyOf(files)) + ".";
        return FailureText.stopped(detail);
    }

    /**
     * Erreurs de javac sans le texte général de Maven. Chacune apparaît deux fois dans la sortie : dans le bloc
     * « COMPILATION ERROR », puis après « Failed to execute goal ». Elle n’est gardée qu’une fois, avec ses lignes
     * « symbol: » et « location: ». Vide si la sortie ne contient aucune erreur de compilation.
     */
    private static String compilerErrors(String output) {
        List<String> lines = output.lines().map(String::stripTrailing).toList();
        var errors = new LinkedHashMap<String, List<String>>();
        for (int i = 0; i < lines.size(); i++) {
            if (!COMPILER_ERROR.matcher(lines.get(i)).matches()) continue;
            var entry = new ArrayList<String>(List.of(lines.get(i)));
            for (int j = i + 1; j < lines.size() && CONTINUATION.matcher(lines.get(j)).matches(); j++) {
                entry.add(lines.get(j).startsWith("[ERROR]") ? lines.get(j) : "[ERROR] " + lines.get(j));
            }
            errors.merge(lines.get(i), entry, (kept, other) -> other.size() > kept.size() ? other : kept);
        }
        if (errors.isEmpty()) return "";
        var text = new StringBuilder("[ERROR] COMPILATION ERROR :");
        errors.values().stream().limit(COMPILER_ERRORS_SHOWN).flatMap(List::stream)
            .forEach(line -> text.append('\n').append(line));
        int hidden = errors.size() - COMPILER_ERRORS_SHOWN;
        if (hidden > 0) {
            text.append("\n… et ").append(hidden).append(hidden == 1 ? " autre erreur du compilateur."
                : " autres erreurs du compilateur.");
        }
        return text.toString();
    }

    /** Premières lignes d’erreur de Maven, sans l’aide générale ni la pile d’appels. */
    private static String otherErrors(String output) {
        return output.lines().map(String::stripTrailing).filter(line -> line.startsWith("[ERROR]"))
            .filter(line -> !BOILERPLATE.matcher(line).matches())
            .map(line -> HELP_SUFFIX.matcher(line).replaceFirst("")).distinct().limit(10)
            .collect(Collectors.joining("\n"));
    }
}
