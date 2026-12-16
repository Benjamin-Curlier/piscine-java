package piscine.moulinette.console.ateliers;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Les tests livrés avec le contenu décident du verdict. Ceux du stagiaire restent exécutés et affichés.
 * Un fichier identique à l’original sert tel quel. Un fichier supprimé est remplacé par l’original.
 * Un fichier modifié est complété par une copie renommée de l’original, dans le même paquetage.
 * Rien n’est écrit dans l’espace de travail : les fichiers ajoutés vont dans un dossier temporaire.
 */
public final class ReferenceTests {
    public static final String PREFIX = "Reference";
    // Le contenu déclare ses types de premier niveau en début de ligne, les types imbriqués sont indentés.
    private static final Pattern TOP_LEVEL = Pattern.compile("(?m)^(?:(?:public|abstract|final|sealed|non-sealed"
        + "|strictfp)\\s+)*(?:class|interface|enum|record|@interface)\\s+([A-Za-z_$][\\w$]*)");
    // Une base H2 nommée et gardée en mémoire serait partagée avec la version du stagiaire dans la même JVM.
    private static final Pattern H2_MEMORY = Pattern.compile("jdbc:h2:mem:(?=\\w)");
    // Après la 1.0.0, le test d’origine de ces activités lit des variables partagées en haut de la classe.
    // Un départ 1.0.0 resté intact est remplacé au démarrage, un départ déjà modifié ne l’est jamais.
    private static final Map<String, Shared> SHARED_VARIABLES = Map.of(
        "enquete-1", new Shared("Etiquette.java", List.of("bateau"), List.of("static String bateau = \"Lune\";")),
        "defi-1", new Shared("Billet.java", List.of("destination", "places", "visiteurs"),
            List.of("static String destination = \"Brume\";", "static int places = 12;", "static int visiteurs = 5;")),
        "epreuve-1", new Shared("Affiche.java", List.of("phare", "reserve"),
            List.of("static String phare = \"Aube\";", "static int reserve = 20;")));

    /**
     * Variables que le test d’origine d’une activité lit et modifie lui-même.
     *
     * @param file         fichier du stagiaire qui doit les déclarer
     * @param names        noms cherchés dans les erreurs de javac
     * @param declarations lignes à écrire en haut de la classe, avec les valeurs du sujet, dans l’ordre de names
     */
    record Shared(String file, List<String> names, List<String> declarations) {
        Shared {
            names = List.copyOf(names);
            declarations = List.copyOf(declarations);
        }
    }

    private ReferenceTests() {}

    /**
     * Assemblage prêt à compiler.
     *
     * @param sources  fichiers de test à compiler : ceux du stagiaire, les originaux restaurés et les copies
     * @param tests    classes de test du stagiaire, originaux restaurés compris, dans l’ordre des fichiers
     * @param copies   classe de la copie d’origine vers la classe du stagiaire qu’elle double
     * @param restored noms des fichiers absents chez le stagiaire et remplacés par l’original
     * @param learner  fichiers du stagiaire ajoutés ou différents de l’original, compris dans {@code sources}
     */
    public record Plan(List<Path> sources, List<String> tests, Map<String, String> copies, List<String> restored,
                       List<Path> learner) {
        public static final Plan NONE = new Plan(List.of(), List.of(), Map.of(), List.of());

        public Plan {
            sources = List.copyOf(sources);
            tests = List.copyOf(tests);
            copies = Map.copyOf(copies);
            restored = List.copyOf(restored);
            learner = List.copyOf(learner);
        }

        public Plan(List<Path> sources, List<String> tests, Map<String, String> copies, List<String> restored) {
            this(sources, tests, copies, restored, List.of());
        }

        /** Ajoute au filtre Surefire la copie d’origine de chaque classe citée. */
        public String filter(String names) {
            var selected = new LinkedHashSet<String>(Arrays.asList(names.split(",")));
            for (String name : List.copyOf(selected)) {
                copies.entrySet().stream().filter(e -> simpleName(e.getValue()).equals(name)).map(Map.Entry::getKey)
                    .sorted().forEach(copy -> selected.add(simpleName(copy)));
            }
            return String.join(",", selected);
        }

        /** Rappel affiché quand une copie d’origine ne compile pas, introuvable dans l’espace du stagiaire. */
        public String compilationNote(String output) {
            var notes = new StringBuilder();
            for (var entry : new TreeMap<>(copies).entrySet()) {
                String copy = simpleName(entry.getKey());
                if (output.contains(copy + ".java")) {
                    notes.append(copy).append(".java est la version d’origine de votre fichier ")
                        .append(simpleName(entry.getValue())).append(".java, ajoutée pour la vérification. ")
                        .append("Gardez les noms de classes et de méthodes demandés par le sujet.\n");
                }
            }
            return notes.toString();
        }

        /** Signale les fichiers de test remplacés par l’original, sans changer le verdict. */
        public String restoredNote() {
            if (restored.isEmpty()) return "";
            List<String> files = restored.stream().map(name -> name + ".java").toList();
            return files.size() == 1
                ? "Le fichier " + files.getFirst() + " manquait. Sa version d’origine a été utilisée.\n"
                : "Les fichiers " + enumerate(files) + " manquaient. Leur version d’origine a été utilisée.\n";
        }
    }

    /**
     * Vrai si le test d’origine de l’activité a changé d’une façon qu’un ancien départ modifié ne suit pas, et si
     * javac signale justement l’une des variables partagées : introuvable, non static, privée ou finale. Une autre
     * erreur (signature de main, paquetage, nom de classe) garde son seul message du compilateur.
     */
    public static boolean updated(String activity, String errors) {
        Shared shared = SHARED_VARIABLES.get(activity);
        if (shared == null || errors == null) return false;
        String any = String.join("|", shared.names());
        // Messages de javac en anglais et en français : « symbol: variable x », « symbole : variable x »,
        // « non-static variable x », « variable non static x », « final variable x », « variable finale x »,
        // « x has private access », « x a un accès private ».
        return Pattern.compile("(?i)variable\\s+(?:non[- ]static\\s+|finale?\\s+)?(?:" + any + ")\\b"
                + "|\\b(?:" + any + ")\\s+(?:has private access|a un accès private)")
            .matcher(errors).find();
    }

    /**
     * Explication placée avant les erreurs de javac quand le code du stagiaire compile seul, mais pas avec le test
     * d’origine. Elle reste vraie pour un départ 1.0.0 comme pour une variable déplacée dans main, finale ou privée.
     */
    public static String updateNote(String activity) {
        Shared shared = SHARED_VARIABLES.get(activity);
        if (shared == null) throw new IllegalArgumentException("Activité sans variables partagées : " + activity);
        boolean one = shared.names().size() == 1;
        // « static String bateau = "Lune"; » devient « String bateau », la ligne écrite dans main en 1.0.0.
        List<String> locals = shared.declarations().stream()
            .map(line -> line.replaceFirst("^static\\s+", "").replaceFirst("\\s*=.*$", "")).toList();
        var note = new StringBuilder("Le test de cette activité lit et modifie lui-même ")
            .append(one ? "la variable " : "les variables ").append(enumerate(shared.names())).append(". Dans ")
            .append(shared.file()).append(one ? ", déclarez-la" : ", déclarez-les")
            .append(" en haut de la classe, juste au-dessus de main, avec static, sans final ni private :\n");
        shared.declarations().forEach(line -> note.append("    ").append(line).append('\n'));
        return note.append("Si main déclare encore ").append(enumerate(locals, "ou"))
            .append(one ? ", supprimez cette ligne." : ", supprimez ces lignes.")
            .append(" Les fichiers commencés avec une version précédente de Piscine Java déclaraient ")
            .append(one ? "cette variable" : "ces variables").append(" dans main.\n").toString();
    }

    /** Dernière ligne d’un retour expliqué : dans le terminal, les erreurs de javac repoussent l’explication. */
    static final String REMINDER =
        "Remontez au début de ce message : la correction à faire est expliquée avant le détail du compilateur.\n";

    /**
     * Retour d’une compilation interrompue. Une explication passe avant les erreurs de javac, qui suivent sous leur
     * propre titre, puis {@link #REMINDER} y renvoie. Sans explication, le retour reste celui du compilateur.
     */
    public static String interrupted(String note, String errors) {
        if (note.isEmpty()) return "Compilation interrompue.\n" + errors;
        String detail = errors.isEmpty() || errors.endsWith("\n") ? errors : errors + "\n";
        return "Compilation interrompue.\n" + note + "Détail du compilateur :\n" + detail + REMINDER;
    }

    /**
     * @param reference dossier des tests livrés, par exemple {@code src/test/java} du contenu
     * @param learner   dossier des tests du stagiaire, éventuellement absent
     * @param extra     dossier où écrire les originaux restaurés et les copies renommées
     * @param selected  chemins relatifs concernés, avec {@code /} pour séparateur
     */
    public static Plan assemble(Path reference, Path learner, Path extra, Predicate<String> selected) throws IOException {
        Map<String, Path> originals = javaFiles(reference, selected);
        Map<String, Path> own = javaFiles(learner, selected);
        var sources = new ArrayList<Path>(own.values());
        var tests = new ArrayList<String>();
        own.keySet().stream().filter(ReferenceTests::isTest).map(ReferenceTests::className).forEach(tests::add);
        var restored = new ArrayList<String>();
        var modified = new ArrayList<String>();
        var changed = new ArrayList<Path>();
        own.forEach((name, file) -> {
            if (!originals.containsKey(name)) changed.add(file);
        });
        for (var entry : originals.entrySet()) {
            Path mine = own.get(entry.getKey());
            if (mine == null) {
                Path target = extra.resolve(entry.getKey());
                Files.createDirectories(target.getParent());
                Files.copy(entry.getValue(), target, StandardCopyOption.REPLACE_EXISTING);
                sources.add(target);
                if (isTest(entry.getKey())) {
                    tests.add(className(entry.getKey()));
                    restored.add(simpleName(className(entry.getKey())));
                }
            } else if (!normalized(Files.readString(entry.getValue(), StandardCharsets.UTF_8))
                    .equals(normalized(read(mine)))) {
                modified.add(entry.getKey());
                changed.add(mine);
            }
        }
        var copies = new LinkedHashMap<String, String>();
        for (String name : modified) {
            String folder = parent(name);
            // Une copie qui cite un autre original modifié du même paquetage utilise aussi sa copie.
            Set<String> renamed = new LinkedHashSet<>();
            for (String other : modified) {
                if (!parent(other).equals(folder)) continue;
                renamed.add(simpleName(className(other)));
                renamed.addAll(declaredTypes(Files.readString(originals.get(other), StandardCharsets.UTF_8)));
            }
            String source = rename(Files.readString(originals.get(name), StandardCharsets.UTF_8), renamed);
            String copy = (folder.isEmpty() ? "" : folder + "/") + PREFIX + fileName(name);
            Path target = extra.resolve(copy);
            Files.createDirectories(target.getParent());
            Files.writeString(target, source, StandardCharsets.UTF_8);
            sources.add(target);
            if (isTest(name)) copies.put(className(copy), className(name));
        }
        return new Plan(sources, tests, copies, restored, changed);
    }

    /** Copie d’origine renommée : types déclarés et bases H2 en mémoire. */
    static String rename(String source, Set<String> types) {
        String result = source;
        for (String type : types) {
            result = result.replaceAll("(?<![\\w$])" + Pattern.quote(type) + "(?![\\w$])",
                Matcher.quoteReplacement(PREFIX + type));
        }
        return H2_MEMORY.matcher(result).replaceAll("jdbc:h2:mem:reference_");
    }

    static Set<String> declaredTypes(String source) {
        var types = new LinkedHashSet<String>();
        Matcher matcher = TOP_LEVEL.matcher(source);
        while (matcher.find()) types.add(matcher.group(1));
        return types;
    }

    static String simpleName(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }

    static String enumerate(List<String> items) {
        return enumerate(items, "et");
    }

    static String enumerate(List<String> items, String conjunction) {
        if (items.size() < 2) return String.join("", items);
        return String.join(", ", items.subList(0, items.size() - 1)) + " " + conjunction + " " + items.getLast();
    }

    private static Map<String, Path> javaFiles(Path base, Predicate<String> selected) throws IOException {
        var files = new TreeMap<String, Path>();
        if (!Files.isDirectory(base)) return files;
        try (var walk = Files.walk(base)) {
            for (Path file : walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".java")).toList()) {
                String name = base.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
                if (selected.test(name)) files.put(name, file);
            }
        }
        return files;
    }

    // Un éditeur qui change seulement les fins de ligne ne transforme pas le fichier en version modifiée.
    private static String normalized(String source) {
        return source.replace("\uFEFF", "").replace("\r\n", "\n").strip();
    }

    private static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static boolean isTest(String name) {
        return fileName(name).endsWith("Test.java");
    }

    private static String className(String name) {
        return name.substring(0, name.length() - ".java".length()).replace('/', '.');
    }

    private static String parent(String name) {
        int slash = name.lastIndexOf('/');
        return slash < 0 ? "" : name.substring(0, slash);
    }

    private static String fileName(String name) {
        return name.substring(name.lastIndexOf('/') + 1);
    }
}
