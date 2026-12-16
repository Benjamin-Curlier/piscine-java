package piscine.moulinette.console.checkers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Textes communs aux échecs de tests, pour que les deux chemins de vérification affichent les mêmes lignes.
 * La vérification sans Maven (exercices, escales et missions 1 à 6) lit les exceptions de JUnit dans la JVM de
 * test ({@link TestLauncher}). Celle des ateliers lit les rapports de Surefire, où ne restent que le texte du
 * message et le type de l’exception : les valeurs comparées y sont relues dans le texte de JUnit ou d’AssertJ.
 */
public final class FailureText {
    /** Conseil donné après un arrêt de Java avant le verdict, quel que soit le chemin de vérification. */
    public static final String STOPPED_ADVICE =
        "Retirez les appels à System.exit et vérifiez qu’aucune boucle ne remplit la mémoire, puis relancez.";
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
    /**
     * Valeurs comparées par JUnit : « expected: &lt;a&gt; but was: &lt;b&gt; », parfois précédé d’une raison
     * (« array contents differ at index [1], »). Deux valeurs de même texte sont précédées de leur type et de
     * leur empreinte : « java.lang.Integer@1b&lt;1&gt; ».
     */
    private static final Pattern JUNIT_VALUES = Pattern.compile("(?s)(?:(?<reason>[^\\n]+?), )?expected: "
        + "(?<expected>(?:[\\w.$]+@\\p{XDigit}+)?<.*?>) but was: (?<actual>(?:[\\w.$]+@\\p{XDigit}+)?<.*>)");
    private static final Pattern TYPED = Pattern.compile("(?s)(?<type>[\\w.$]+)@\\p{XDigit}+<(?<value>.*)>");
    /** Valeurs comparées par AssertJ. Une valeur sur plusieurs lignes commence à la ligne suivante, en retrait. */
    private static final Pattern ASSERTJ_VALUES = Pattern.compile("(?s)expected: (?<expected>.*?)\\R but was: (?<actual>.*)");
    private static final Pattern ASSERTJ_BOOLEAN =
        Pattern.compile("Expecting value to be (?<expected>true|false) but was (?<actual>true|false)");
    /** Valeurs lues dans un texte qui ne peuvent pas venir d’une chaîne de caractères. */
    private static final Pattern NOT_TEXT = Pattern.compile("-?\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?|true|false|null");
    /**
     * Valeurs JUnit sans texte à comparer caractère par caractère : une collection (« [Corail, Brise] »), un
     * dictionnaire (« {Lire=2} ») ou un record (« Tache[id=1, titre=Lire] »). La vérification sans Maven les
     * reconnaît à leur type et n’y cherche pas de première différence : leur colonne n’apprendrait rien.
     */
    private static final Pattern STRUCTURE = Pattern.compile("(?s)\\[.*]|\\{.*}|[\\p{L}_$][\\w$]*\\[.*]");
    /**
     * Deux constantes d’énumération (« FAITE » et « A_FAIRE ») n’ont pas non plus de première différence utile.
     * Un texte court en capitales reste un texte : les phares de Cap Luciole (« CB » et « C ») et les caps
     * (« N », « S ») se comparent caractère par caractère, comme sans Maven. Deux valeurs en capitales se lisent
     * donc comme des constantes seulement si l’une contient un tiret bas (« A_FAIRE ») ou si chacune a au moins
     * quatre lettres (« FAITE », « PRETE », « SENIOR »).
     */
    private static final Pattern CONSTANT = Pattern.compile("[A-Z][A-Z0-9_]*");
    private static final int CONSTANT_LENGTH = 4;
    /** Raison de JUnit pour deux tableaux ou deux collections : longueurs, ou indice du premier élément différent. */
    private static final Pattern SEQUENCE = Pattern.compile(
        "(?<kind>array|iterable) (?:lengths differ|contents differ at index (?<index>(?:\\[\\d+])+))");
    /** Titre d’assertAll suivi du nombre d’échecs : « Bilan du port (2 failures) », puis un échec par ligne. */
    private static final Pattern GROUP_HEADING = Pattern.compile("(?s)(?<heading>.*?) \\(\\d+ failures?\\)\\R");
    /**
     * Début d’un échec d’assertAll : une tabulation, puis le type de l’exception et son message. Le rapport XML de
     * Surefire ne protège pas la tabulation, relue comme une espace. Sans message, OpenTest4J écrit
     * « type: &lt;no message&gt; » ou « &lt;no message&gt; in type » selon sa version.
     */
    private static final Pattern GROUP_ITEM = Pattern.compile("(?m)^[\\t ](?:<no message> in (?<silent>[\\w$.]+)$"
        + "|(?<type>[\\p{L}_$][\\w$]*(?:\\.[\\p{L}_$][\\w$]*)+)(?:: |:?$))");
    /** Titre donné par JUnit à un assertAll sans titre. */
    private static final String UNTITLED_GROUP = "Multiple Failures";
    /** Début d’une ligne de pile d’appels qui donne la cause de l’exception précédente. */
    private static final String CAUSED_BY = "Caused by: ";
    /** Ligne qui suit le message d’une exception dans une pile d’appels : « at … », « ... 12 more », etc. */
    private static final Pattern FRAME = Pattern.compile("\\s+(?:at |\\.\\.\\. \\d+ |Suppressed: )|Caused by: ");
    /** Exception écrite par Java : sa classe complète, puis son message éventuel. */
    private static final Pattern THROWN =
        Pattern.compile("(?s)(?<type>[\\p{L}_$][\\w$]*(?:\\.[\\p{L}_$][\\w$]*)+)(?:: (?<message>.*))?");
    /** Longueur gardée d’un échec sans valeurs comparées ou d’une cause de Spring, lus dans un rapport de Surefire. */
    private static final int REPORT_DETAIL = 500;
    /** Longueur gardée d’un texte affiché. */
    private static final int TEXT_LIMIT = 1500;

    private FailureText() {}

    /** Cause d’un arrêt de Java avant le verdict ; {@code tests} désigne les tests concernés, par exemple « Les tests ». */
    public static String stoppedCause(String tests) {
        return tests + " se sont arrêtés avant leur verdict : votre code a arrêté Java "
            + "(appel à System.exit, mémoire épuisée ou plantage).";
    }

    /** Retour complet d’un arrêt de Java : la cause, un détail éventuel, puis le conseil. */
    public static String stopped(String details) {
        String detail = details == null || details.isBlank() ? "" : details.strip() + "\n";
        return stoppedCause("Les tests") + "\n" + detail + STOPPED_ADVICE + "\n";
    }

    /**
     * Démarrage de Spring impossible, lu dans un rapport de Surefire.
     *
     * @param cause cause lue par {@link #rootCause}, ou {@code null} pour un test dont la cause est déjà affichée
     */
    public static String springFailed(String cause, String margin) {
        return margin + "Spring n’a pas pu démarrer : "
            + (cause == null ? "même cause que ci-dessus." : indent(shorten(cause, REPORT_DETAIL), margin)) + "\n";
    }

    /**
     * Cause première d’une exception, lue dans sa pile d’appels : la dernière ligne « Caused by: » et la suite de
     * son message. Une exception de Spring s’explique par son seul message ; une autre (H2, code du stagiaire)
     * garde son nom, comme dans « a échoué : … ». Vide si la pile ne donne aucune cause.
     */
    public static String rootCause(String trace) {
        List<String> lines = trace == null ? List.of() : trace.lines().toList();
        int start = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith(CAUSED_BY)) start = i;
        }
        if (start < 0) return "";
        var cause = new StringBuilder(lines.get(start).substring(CAUSED_BY.length()));
        for (int i = start + 1; i < lines.size() && !FRAME.matcher(lines.get(i)).lookingAt(); i++) {
            cause.append('\n').append(lines.get(i));
        }
        Matcher thrown = THROWN.matcher(cause.toString().strip());
        if (!thrown.matches()) return cause.toString().strip();
        String type = thrown.group("type");
        String message = thrown.group("message") == null ? "" : thrown.group("message").strip();
        String simple = type.substring(type.lastIndexOf('.') + 1);
        simple = simple.substring(simple.lastIndexOf('$') + 1);
        if (message.isEmpty()) return simple;
        return type.startsWith("org.springframework.") ? message : simple + " — " + message;
    }

    /**
     * Échec lu dans un rapport de Surefire, sans le nom du test.
     *
     * @param message   attribut {@code message} du rapport, éventuellement vide
     * @param type      classe de l’exception, par exemple {@code org.opentest4j.AssertionFailedError}
     * @param assertion vrai pour une assertion qui échoue (élément {@code failure}), faux pour une exception
     * @param margin    retrait de chaque ligne
     */
    public static String describe(String message, String type, boolean assertion, String margin) {
        String text = message == null ? "" : message.strip();
        String simple = type == null ? "" : type.substring(type.lastIndexOf('.') + 1);
        simple = simple.substring(simple.lastIndexOf('$') + 1);
        StringBuilder lines = new StringBuilder();
        if (simple.equals("MultipleFailuresError") && grouped(lines, margin, text)) return lines.toString();
        String[] parts = assertion ? split(text) : new String[]{"", text};
        testMessage(lines, margin, parts[0]);
        if (assertion && compared(lines, margin, parts[1].strip())) return lines.toString();
        failed(lines, margin, simple.isEmpty() ? (assertion ? "AssertionError" : "Exception") : simple, parts[1],
            REPORT_DETAIL);
        return lines.toString();
    }

    /**
     * Échecs d’un assertAll relus dans le texte de JUnit : chacun est décrit à part, avec ses propres valeurs.
     * Faux si le texte n’a pas la forme attendue.
     */
    private static boolean grouped(StringBuilder lines, String margin, String text) {
        Matcher heading = GROUP_HEADING.matcher(text);
        if (!heading.lookingAt()) return false;
        String body = text.substring(heading.end());
        Matcher item = GROUP_ITEM.matcher(body);
        var starts = new ArrayList<int[]>();
        var types = new ArrayList<String>();
        while (item.find()) {
            starts.add(new int[]{item.start(), item.end()});
            types.add(item.group("silent") != null ? item.group("silent") : item.group("type"));
        }
        if (starts.isEmpty() || starts.getFirst()[0] != 0) return false;
        var described = new ArrayList<String>();
        for (int i = 0; i < starts.size(); i++) {
            int end = i + 1 < starts.size() ? starts.get(i + 1)[0] : body.length();
            String message = body.substring(starts.get(i)[1], end).strip();
            if (message.equals("<no message>")) message = "";
            String type = types.get(i);
            String simple = type.substring(type.lastIndexOf('.') + 1);
            boolean assertion = simple.contains("Assertion") || simple.contains("Failure");
            described.add(describe(message, type, assertion, margin + "  "));
        }
        group(lines, margin, title(heading.group("heading")), described);
        return true;
    }

    /** Titre écrit dans un assertAll, lu au début de son message ; vide si le test n’en donne pas. */
    public static String groupHeading(String message) {
        Matcher heading = GROUP_HEADING.matcher(message == null ? "" : message.strip());
        return heading.lookingAt() ? title(heading.group("heading")) : "";
    }

    /** JUnit nomme « Multiple Failures » un assertAll sans titre : ce titre anglais n’apprend rien. */
    private static String title(String heading) {
        String title = heading.strip();
        return title.equals(UNTITLED_GROUP) ? "" : title;
    }

    /**
     * Échecs regroupés par assertAll : le titre du test, le nombre d’échecs, puis chacun marqué d’un tiret.
     *
     * @param described chaque échec déjà décrit, avec un retrait de deux espaces de plus que {@code margin}
     */
    public static void group(StringBuilder lines, String margin, String heading, List<String> described) {
        testMessage(lines, margin, heading);
        lines.append(margin).append(described.size() == 1 ? "1 vérification échoue :"
            : described.size() + " vérifications échouent :").append('\n');
        String inner = margin + "  ";
        for (String item : described) {
            lines.append(item.startsWith(inner) ? margin + "– " + item.substring(inner.length()) : item);
        }
    }

    /** Message écrit dans le test, sur une ou plusieurs lignes. */
    static void testMessage(StringBuilder lines, String margin, String message) {
        if (!message.isBlank()) lines.append(margin).append(indent(shorten(message), margin)).append('\n');
    }

    /** Valeurs déjà mises en forme. */
    static void values(StringBuilder lines, String margin, String expected, String actual) {
        lines.append(margin).append("attendu : ").append(expected).append('\n');
        lines.append(margin).append("obtenu  : ").append(actual).append('\n');
    }

    /** Valeurs comparées et, pour deux textes différents, la position du premier écart. */
    static void texts(StringBuilder lines, String margin, String expected, String actual) {
        values(lines, margin, render(expected), render(actual));
        if (!expected.equals(actual)) lines.append(margin).append(difference(expected, actual)).append('\n');
    }

    /** Échec sans valeurs comparées : le type de l’exception, puis son texte. */
    static void failed(StringBuilder lines, String margin, String type, String detail) {
        failed(lines, margin, type, detail, TEXT_LIMIT);
    }

    private static void failed(StringBuilder lines, String margin, String type, String detail, int limit) {
        lines.append(margin).append("a échoué : ").append(type);
        if (!detail.isBlank()) lines.append(" — ").append(indent(shorten(detail, limit), margin));
        lines.append('\n');
    }

    /** Relit les valeurs comparées dans le texte de JUnit ou d’AssertJ. Faux si le texte n’en contient pas. */
    private static boolean compared(StringBuilder lines, String margin, String reason) {
        Matcher junit = JUNIT_VALUES.matcher(reason);
        if (junit.matches()) {
            String expected = junit.group("expected");
            String actual = junit.group("actual");
            if (TYPED.matcher(expected).matches() || TYPED.matcher(actual).matches()) {
                values(lines, margin, typed(expected), typed(actual));
                return true;
            }
            expected = expected.substring(1, expected.length() - 1);
            actual = actual.substring(1, actual.length() - 1);
            // JUnit écrit les valeurs sans guillemets : un texte se reconnaît à son contenu. Une raison autre
            // qu’un écart d’éléments (type d’exception attendu, longueurs) ne compare jamais deux textes.
            String why = junit.group("reason");
            sequence(lines, margin, why);
            boolean texts = (why == null || why.contains("contents differ"))
                && !NOT_TEXT.matcher(expected).matches() && !NOT_TEXT.matcher(actual).matches();
            if (texts && (needsQuotes(expected) || needsQuotes(actual))) {
                texts(lines, margin, expected, actual);
                return true;
            }
            values(lines, margin, plain(expected), plain(actual));
            boolean readable = !STRUCTURE.matcher(expected).matches() && !STRUCTURE.matcher(actual).matches()
                && !constants(expected, actual);
            if (texts && readable && !expected.equals(actual)) {
                lines.append(margin).append(difference(expected, actual)).append('\n');
            }
            return true;
        }
        Matcher assertj = ASSERTJ_VALUES.matcher(reason);
        if (assertj.matches()) {
            // AssertJ écrit sa représentation des valeurs : un texte garde ses guillemets.
            String expected = unblock(assertj.group("expected"));
            String actual = unblock(assertj.group("actual"));
            if (quoted(expected) && quoted(actual)) {
                texts(lines, margin, expected.substring(1, expected.length() - 1), actual.substring(1, actual.length() - 1));
            } else {
                values(lines, margin, shorten(expected), shorten(actual));
            }
            return true;
        }
        Matcher condition = ASSERTJ_BOOLEAN.matcher(reason);
        if (condition.matches()) {
            values(lines, margin, condition.group("expected"), condition.group("actual"));
            return true;
        }
        return false;
    }

    /**
     * Raison de assertArrayEquals ou assertIterableEquals, traduite avant les valeurs : sans elle, deux longueurs
     * se liraient comme deux éléments.
     */
    private static void sequence(StringBuilder lines, String margin, String reason) {
        Matcher sequence = SEQUENCE.matcher(reason == null ? "" : reason);
        if (!sequence.matches()) return;
        boolean array = sequence.group("kind").equals("array");
        String index = sequence.group("index");
        lines.append(margin);
        if (index == null) {
            lines.append(array ? "Les tableaux n’ont pas la même longueur." : "Les collections n’ont pas la même taille.");
        } else {
            // « [1] » devient « 1 » ; un tableau de tableaux garde « [1][0] ».
            String position = index.indexOf('[', 1) < 0 ? index.substring(1, index.length() - 1) : index;
            lines.append("Premier élément différent à l’indice ").append(position).append('.');
        }
        lines.append('\n');
    }

    /** Deux constantes d’énumération, selon la règle de {@link #CONSTANT}. */
    private static boolean constants(String expected, String actual) {
        if (!CONSTANT.matcher(expected).matches() || !CONSTANT.matcher(actual).matches()) return false;
        return expected.contains("_") || actual.contains("_")
            || (expected.length() >= CONSTANT_LENGTH && actual.length() >= CONSTANT_LENGTH);
    }

    /** « java.lang.Integer@1b&lt;1&gt; » devient « 1 (java.lang.Integer) » : seul le type distingue les valeurs. */
    private static String typed(String value) {
        Matcher typed = TYPED.matcher(value);
        if (typed.matches()) return shorten(typed.group("value")) + " (" + typed.group("type") + ")";
        return shorten(value.substring(1, value.length() - 1));
    }

    /**
     * AssertJ écrit une valeur sur plusieurs lignes à partir de la ligne suivante et ajoute deux espaces après
     * chaque fin de ligne (ShouldBeEqual.indent). Le retrait retiré, la valeur retrouve son texte exact.
     */
    private static String unblock(String value) {
        String separator = value.startsWith("\r\n") ? "\r\n" : "\n";
        if (!value.startsWith(separator + "  ")) return value;
        return value.substring(separator.length() + 2).replace(separator + "  ", separator);
    }

    /** Valeur lue sans son type : seul un texte vide, sur plusieurs lignes ou entouré d’espaces est mis entre guillemets. */
    private static String plain(String value) {
        return needsQuotes(value) ? render(value) : shorten(value);
    }

    /** Un texte vide, sur plusieurs lignes ou entouré d’espaces se lit mieux entre guillemets. */
    private static boolean needsQuotes(String value) {
        return value.isEmpty() || value.contains("\n") || value.contains("\r") || value.contains("\t")
            || Character.isWhitespace(value.charAt(0)) || Character.isWhitespace(value.charAt(value.length() - 1));
    }

    /**
     * Sépare le message écrit dans le test ({@code [0]}) du texte anglais d’AssertJ ou de JUnit ({@code [1]}).
     * AssertJ place sa description entre crochets, suivie d’un saut de ligne. JUnit écrit le message, « ==> »,
     * sa raison puis les valeurs comparées : le message comme les valeurs peuvent eux-mêmes contenir « ==> ».
     * Seul le dernier « ==> » suivi d’une raison de JUnit sépare donc le message.
     */
    static String[] split(String message) {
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
    static String indent(String s, String margin) {
        return String.join("\n" + margin, s.strip().lines().toList());
    }

    static boolean quoted(String s) {
        return s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"");
    }

    static String shorten(String s) {
        return shorten(s, TEXT_LIMIT);
    }

    private static String shorten(String s, int limit) {
        return s.length() > limit ? s.substring(0, limit) + "…" : s;
    }

    /** Un texte est affiché entre guillemets, ses caractères invisibles échappés. */
    static String render(Object value) {
        if (value instanceof String s) {
            return "\"" + shorten(s).replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n")
                .replace("\t", "\\t").replace("\"", "\\\"") + "\"";
        }
        String array = Arrays.deepToString(new Object[]{value});
        return shorten(array.substring(1, array.length() - 1));
    }

    /** Position du premier caractère différent, comptée en lignes et colonnes à partir de 1. */
    public static String difference(String a, String b) {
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
