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

/** Retour court. Un échec de construction reste distinct d’une assertion du stagiaire. */
public final class WorkshopReport {
    private WorkshopReport() {}

    public static CommandResult summarize(Path project, ProcessResult execution) throws IOException {
        if (execution.timedOut()) {
            return CommandResult.error("Le délai est dépassé. Vérifiez la condition d’arrêt des boucles "
                + "et l’absence de lecture au clavier dans les tests.\n");
        }
        Path reports = project.resolve("target/surefire-reports");
        if (!Files.isDirectory(reports)) return diagnostic(execution);
        var factory = DocumentBuilderFactory.newInstance();
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setExpandEntityReferences(false);
        var failures = new ArrayList<String>();
        int total = 0;
        try (var paths = Files.newDirectoryStream(reports, "TEST-*.xml")) {
            for (Path path : paths) {
                var document = factory.newDocumentBuilder().parse(path.toFile());
                var cases = document.getElementsByTagName("testcase");
                for (int i = 0; i < cases.getLength(); i++) {
                    var test = (Element) cases.item(i);
                    if (test.getElementsByTagName("skipped").getLength() > 0) continue;
                    total++;
                    for (String tag : java.util.List.of("failure", "error")) {
                        if (test.getElementsByTagName(tag).item(0) instanceof Element failure) {
                            String message = failure.getAttribute("message");
                            if (message.isBlank()) message = failure.getAttribute("type");
                            failures.add("• " + test.getAttribute("name") + "\n  "
                                + message.substring(0, Math.min(message.length(), 500)) + "\n");
                        }
                    }
                }
            }
        } catch (org.xml.sax.SAXException | javax.xml.parsers.ParserConfigurationException e) {
            throw new IOException("Rapport de tests illisible", e);
        }
        if (total == 0 || (!execution.success() && failures.isEmpty())) return diagnostic(execution);
        String score = (total - failures.size()) + "/" + total + " tests réussis.\n";
        if (!failures.isEmpty()) {
            return CommandResult.error(score + String.join("", failures)
                + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
        }
        return CommandResult.ok(score + "Essayez maintenant une variante sans regarder le corrigé.\n");
    }

    public static CommandResult diagnostic(ProcessResult execution) {
        String output = execution.stdout() + "\n" + execution.stderr();
        String error = output.lines().filter(line -> line.startsWith("[ERROR]"))
            .limit(10).collect(java.util.stream.Collectors.joining("\n"));
        if (error.isBlank()) error = output.substring(Math.max(0, output.length() - 1500)).strip();
        return CommandResult.error("Vérification interrompue. Lisez la première erreur. Vérifiez le fichier, le numéro de ligne et les outils disponibles.\n"
            + error + "\n");
    }
}
