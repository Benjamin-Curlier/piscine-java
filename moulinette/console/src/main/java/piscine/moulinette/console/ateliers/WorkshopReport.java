package piscine.moulinette.console.ateliers;

import org.w3c.dom.Element;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.runner.ProcessResult;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

/** Retour court. Un échec de construction reste distinct d’une assertion du stagiaire. */
public final class WorkshopReport {
    private WorkshopReport() {}

    private record Case(String owner, String name, String failure) {}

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
        Path reports = project.resolve("target/surefire-reports");
        if (!Files.isDirectory(reports)) return diagnostic(execution, plan);
        var learner = new ArrayList<Case>();
        var origin = new ArrayList<Case>();
        for (Case test : read(reports)) {
            String copied = plan.copies().get(test.owner());
            if (copied == null) learner.add(test);
            else origin.add(new Case(copied, test.name(), test.failure()));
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
        int passed = 0;
        for (Case test : learner) {
            if (test.failure() == null) {
                passed++;
            } else {
                failed.add(test.owner() + "#" + test.name());
                failures.append(bullet(test));
            }
        }
        var originFailures = new TreeMap<String, StringBuilder>();
        boolean originFailed = false;
        for (Case test : origin) {
            if (test.failure() == null) continue;
            originFailed = true;
            if (failed.contains(test.owner() + "#" + test.name())) continue;
            originFailures.computeIfAbsent(test.owner(), owner -> new StringBuilder()).append(bullet(test));
        }
        boolean anyFailure = !failures.isEmpty() || originFailed;
        if (learner.isEmpty() || (!execution.success() && !anyFailure)) return diagnostic(execution, plan);
        String score = passed + "/" + learner.size() + " tests réussis.\n" + plan.restoredNote();
        if (!anyFailure) return CommandResult.ok(score + "Essayez maintenant une variante sans regarder le corrigé.\n");
        var text = new StringBuilder(score).append(failures);
        if (!originFailures.isEmpty()) {
            text.append(modifiedHeader(List.copyOf(originFailures.keySet())));
            originFailures.values().forEach(text::append);
        }
        text.append(failures.isEmpty()
            ? "Le test d’origine reste exigé. Comparez son exemple au résultat de votre méthode.\n"
            : "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
        return CommandResult.error(text.toString());
    }

    /** Annonce les versions d’origine en échec, pour des fichiers que le stagiaire a modifiés. */
    static String modifiedHeader(List<String> classes) {
        List<String> files = classes.stream().map(c -> ReferenceTests.simpleName(c) + ".java").sorted().toList();
        return files.size() == 1
            ? "Votre fichier " + files.getFirst() + " a été modifié. Sa version d’origine échoue :\n"
            : "Vos fichiers " + ReferenceTests.enumerate(files) + " ont été modifiés. Leur version d’origine échoue :\n";
    }

    private static String bullet(Case test) {
        return "• " + test.name() + "\n  " + test.failure().substring(0, Math.min(test.failure().length(), 500)) + "\n";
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
                    String failure = null;
                    for (String tag : List.of("failure", "error")) {
                        if (failure == null && test.getElementsByTagName(tag).item(0) instanceof Element problem) {
                            failure = problem.getAttribute("message");
                            if (failure.isBlank()) failure = problem.getAttribute("type");
                        }
                    }
                    String owner = test.getAttribute("classname");
                    int nested = owner.indexOf('$');
                    cases.add(new Case(nested < 0 ? owner : owner.substring(0, nested), test.getAttribute("name"), failure));
                }
            }
        } catch (org.xml.sax.SAXException | javax.xml.parsers.ParserConfigurationException e) {
            throw new IOException("Rapport de tests illisible", e);
        }
        return cases;
    }

    public static CommandResult diagnostic(ProcessResult execution) {
        return diagnostic(execution, ReferenceTests.Plan.NONE);
    }

    public static CommandResult diagnostic(ProcessResult execution, ReferenceTests.Plan plan) {
        String output = execution.stdout() + "\n" + execution.stderr();
        String error = output.lines().filter(line -> line.startsWith("[ERROR]"))
            .limit(10).collect(java.util.stream.Collectors.joining("\n"));
        if (error.isBlank()) error = output.substring(Math.max(0, output.length() - 1500)).strip();
        return CommandResult.error("Vérification interrompue. Lisez la première erreur. Vérifiez le fichier, le numéro de ligne et les outils disponibles.\n"
            + error + "\n" + plan.compilationNote(error));
    }
}
