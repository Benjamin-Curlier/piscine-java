package piscine.moulinette.console.checkers;

import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.opentest4j.AssertionFailedError;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    /** Séparateur de JUnit entre le message du test et sa raison (AssertionFailureBuilder). */
    private static final String ARROW = " ==> ";
    /**
     * Débuts des raisons que JUnit 5 et 6 écrivent après {@link #ARROW} : assertEquals, assertTrue, assertNull,
     * assertArrayEquals, assertIterableEquals, assertLinesMatch, assertInstanceOf, assertThrows,
     * assertDoesNotThrow, assertTimeout et assertTimeoutPreemptively.
     */
    private static final Pattern JUNIT_REASON = Pattern.compile(
        "expected(: | line #| \\d+ lines| (array|iterable) was <null>)|actual (array|iterable) was <null>"
            + "|(array|iterable) (lengths|contents) differ|more actual lines than expected|(terminal )?fast-forward\\("
            + "|Unexpected (type|null value|exception)|Expected \\S+ to be thrown"
            + "|execution (timed out|exceeded timeout)");
    /** Fin de la description d’AssertJ : « [description] » puis un saut de ligne. */
    private static final Pattern ASSERTJ_DESCRIPTION_END = Pattern.compile("] \\R");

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

    static String describe(String title, Throwable error) {
        StringBuilder text = new StringBuilder("✗ ").append(shorten(title)).append('\n');
        String message = error.getMessage() == null ? "" : error.getMessage().strip();
        String[] parts = error instanceof AssertionError ? split(message) : new String[]{"", message};
        if (!parts[0].isBlank()) text.append("   ").append(indent(shorten(parts[0]))).append('\n');
        if (error instanceof AssertionFailedError failure
                && failure.isExpectedDefined() && failure.isActualDefined()) {
            // Les valeurs comparées sont affichées à part : seul le message du test est repris ci-dessus.
            Object expected = failure.getExpected().getValue();
            Object actual = failure.getActual().getValue();
            // AssertJ 3 transmet sa représentation (guillemets compris) à OpenTest4J.
            // JUnit Jupiter transmet les vraies valeurs, même si le texte contient des guillemets.
            if (message.contains("\n but was:") && expected instanceof String a && actual instanceof String b) {
                if (quoted(a) && quoted(b)) {
                    expected = a.substring(1, a.length() - 1);
                    actual = b.substring(1, b.length() - 1);
                } else {
                    return text.append("   attendu : ").append(shorten(a)).append('\n')
                        .append("   obtenu  : ").append(shorten(b)).append('\n').toString();
                }
            }
            text.append("   attendu : ").append(render(expected)).append('\n');
            text.append("   obtenu  : ").append(render(actual)).append('\n');
            if (expected instanceof String a && actual instanceof String b && !a.equals(b)) {
                text.append("   ").append(difference(a, b)).append('\n');
            }
        } else {
            text.append("   a échoué : ").append(error.getClass().getSimpleName());
            if (!parts[1].isBlank()) text.append(" — ").append(indent(shorten(parts[1])));
            text.append('\n');
        }
        return text.toString();
    }

    /**
     * Sépare le message écrit dans le test ({@code [0]}) du texte anglais d’AssertJ ou de JUnit ({@code [1]}).
     * AssertJ place sa description entre crochets, suivie d’un saut de ligne. JUnit écrit le message, « ==> »,
     * sa raison puis les valeurs comparées : le message comme les valeurs peuvent eux-mêmes contenir « ==> ».
     * Seul le dernier « ==> » suivi d’une raison de JUnit sépare donc le message.
     */
    private static String[] split(String message) {
        if (message.startsWith("[")) {
            Matcher end = ASSERTJ_DESCRIPTION_END.matcher(message);
            if (end.find()) {
                return new String[]{message.substring(1, end.start()).strip(), message.substring(end.end())};
            }
        }
        for (int arrow = message.lastIndexOf(ARROW); arrow > 0; arrow = message.lastIndexOf(ARROW, arrow - 1)) {
            int reason = arrow + ARROW.length();
            if (JUNIT_REASON.matcher(message).region(reason, message.length()).lookingAt()) {
                return new String[]{message.substring(0, arrow).strip(), message.substring(reason)};
            }
        }
        return new String[]{"", message};
    }

    /** Les lignes suivantes d’un texte multiligne gardent le retrait de la première. */
    private static String indent(String s) {
        return String.join("\n   ", s.strip().lines().toList());
    }

    private static boolean quoted(String s) {
        return s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"");
    }

    private static String shorten(String s) {
        return s.length() > 1500 ? s.substring(0, 1500) + "…" : s;
    }

    private static String render(Object value) {
        if (value instanceof String s) {
            return "\"" + shorten(s).replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n")
                .replace("\t", "\\t").replace("\"", "\\\"") + "\"";
        }
        String array = Arrays.deepToString(new Object[]{value});
        return shorten(array.substring(1, array.length() - 1));
    }

    static String difference(String a, String b) {
        int i = 0, line = 1, col = 1;
        while (i < a.length() && i < b.length() && a.codePointAt(i) == b.codePointAt(i)) {
            int cp = a.codePointAt(i);
            if (cp == '\n') { line++; col = 1; } else { col++; }
            i += Character.charCount(cp);
        }
        return "Première différence, ligne " + line + ", colonne " + col + ". Attendu "
            + symbol(a, i) + ", obtenu " + symbol(b, i) + ".";
    }

    private static String symbol(String s, int index) {
        if (index >= s.length()) return "la fin du texte";
        int cp = s.codePointAt(index);
        return switch (cp) {
            case ' ' -> "une espace";
            case '\n' -> "un saut de ligne (\\n)";
            case '\r' -> "un retour chariot (\\r)";
            case '\t' -> "une tabulation (\\t)";
            default -> "« " + Character.toString(cp) + " »";
        };
    }
}
