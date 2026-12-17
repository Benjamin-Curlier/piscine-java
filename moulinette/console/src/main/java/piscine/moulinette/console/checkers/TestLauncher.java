package piscine.moulinette.console.checkers;

import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.opentest4j.AssertionFailedError;
import org.opentest4j.MultipleFailuresError;
import org.opentest4j.ValueWrapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Point d'entrée de la JVM de test. Lit les échecs de JUnit directement, sans dépendre
 * de l'indentation, de la langue ou des couleurs du rapport texte de la console.
 *
 * <p>Le fichier de verdict contient {@link #STARTED} pendant les tests, puis le verdict.
 * Un fichier vide signale une JVM qui n'a pas démarré les tests ; {@link #STARTED} seul,
 * une JVM arrêtée par le code testé ({@code System.exit}, mémoire épuisée, plantage).
 */
public final class TestLauncher {
    /** Contenu provisoire du fichier de verdict pendant l'exécution des tests. */
    static final String STARTED = "EN COURS";
    /** Retrait des lignes sous le titre d’un test en échec. */
    private static final String MARGIN = "   ";

    private TestLauncher() {}

    /**
     * Arrête la JVM dès le verdict écrit : un thread non démon laissé par le code testé
     * (Timer, ExecutorService, serveur) la garderait sinon en vie jusqu'au délai.
     */
    public static void main(String[] args) {
        int status = 1;
        try {
            Path file = Path.of(args[0]);
            Files.writeString(file, STARTED);
            Files.writeString(file, verdict(args));
            status = 0;
        } catch (Throwable e) {
            System.err.println(e);
        } finally {
            System.out.flush();
            System.err.flush();
            Runtime.getRuntime().halt(status);
        }
    }

    private static String verdict(String[] args) {
        boolean counts = args.length > 1 && args[1].equals("--bilan");
        var request = LauncherDiscoveryRequestBuilder.request().selectors(
            Arrays.stream(args).skip(counts ? 2 : 1).map(DiscoverySelectors::selectClass).toList()).build();
        var listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(request, listener);
        var summary = listener.getSummary();
        String verdict;
        if (summary.getTotalFailureCount() > 0) {
            var text = new StringBuilder();
            summary.getFailures().stream().limit(5).forEach(failure ->
                text.append(describe(failure.getTestIdentifier().getDisplayName(), failure.getException())));
            if (summary.getTotalFailureCount() > 5) text.append("… Les cinq premiers échecs sont affichés.\n");
            verdict = text.toString();
        } else {
            verdict = summary.getTestsSucceededCount() > 0 ? "OK" : "EMPTY";
        }
        if (!counts) return verdict;
        // Comme avec Maven, un test désactivé (@Disabled) ne compte pas. Un test interrompu (hypothèse, ou
        // TestAbortedException lancée par le code vérifié) reste compté : il n’a rien prouvé.
        long total = summary.getTestsFoundCount() - summary.getTestsSkippedCount();
        return count(verdict, summary.getTestsSucceededCount(), total);
    }

    /** Bilan chiffré : tous les tests exécutés doivent réussir, et au moins un doit avoir été exécuté. */
    static String count(String verdict, long passed, long total) {
        String message = passed + "/" + total + " tests réussis.\n";
        if ("OK".equals(verdict) && passed == total) return "OK\n" + message;
        if ("EMPTY".equals(verdict) || "OK".equals(verdict)) return message + "Des tests manquent.\n";
        return message + verdict;
    }

    /** Les lignes sous le titre sont celles des ateliers vérifiés par Maven ({@link FailureText}). */
    static String describe(String title, Throwable error) {
        return "✗ " + FailureText.shorten(title) + "\n" + lines(error, MARGIN);
    }

    private static String lines(Throwable error, String margin) {
        StringBuilder text = new StringBuilder();
        String message = error.getMessage() == null ? "" : error.getMessage().strip();
        if (error instanceof MultipleFailuresError group && group.hasFailures()) {
            // assertAll : chaque échec garde ses propres valeurs, sous le titre du groupe.
            FailureText.group(text, margin, FailureText.groupHeading(message),
                group.getFailures().stream().map(failure -> lines(failure, margin + "  ")).toList());
            return text.toString();
        }
        String[] parts = error instanceof AssertionError ? FailureText.split(message) : new String[]{"", message};
        FailureText.testMessage(text, margin, parts[0]);
        if (error instanceof AssertionFailedError failure
                && failure.isExpectedDefined() && failure.isActualDefined()) {
            // Les valeurs comparées sont affichées à part : seul le message du test est repris ci-dessus.
            Object expected = failure.getExpected().getValue();
            Object actual = failure.getActual().getValue();
            // AssertJ 3 transmet sa représentation (guillemets compris) à OpenTest4J.
            // JUnit Jupiter transmet les vraies valeurs, même si le texte contient des guillemets.
            if (message.contains("\n but was:") && expected instanceof String a && actual instanceof String b) {
                if (FailureText.quoted(a) && FailureText.quoted(b)) {
                    expected = a.substring(1, a.length() - 1);
                    actual = b.substring(1, b.length() - 1);
                } else {
                    FailureText.values(text, margin, FailureText.shorten(a), FailureText.shorten(b));
                    return text.toString();
                }
            }
            if (expected instanceof String a && actual instanceof String b) {
                FailureText.texts(text, margin, a, b);
            } else {
                FailureText.values(text, margin, shown(failure.getExpected(), expected), shown(failure.getActual(), actual));
            }
        } else {
            FailureText.failed(text, margin, error.getClass().getSimpleName(), parts[1]);
        }
        return text.toString();
    }

    /**
     * Valeur comparée qui n’est pas un texte. OpenTest4J ne garde que les valeurs sérialisables : un record ou une
     * classe du stagiaire n’en est pas une, et seule sa représentation (toString) reste. Elle s’affiche alors
     * comme les autres valeurs, sans guillemets, au lieu d’un « null » trompeur.
     */
    private static String shown(ValueWrapper wrapper, Object value) {
        if (value == null && wrapper.getType() != null) return FailureText.shorten(wrapper.getStringRepresentation());
        return FailureText.render(value);
    }
}
