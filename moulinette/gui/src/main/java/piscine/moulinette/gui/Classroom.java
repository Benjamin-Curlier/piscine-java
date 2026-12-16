package piscine.moulinette.gui;

import com.google.gson.JsonParser;
import piscine.moulinette.console.ConsoleSession;
import piscine.moulinette.console.ateliers.Assessment;
import piscine.moulinette.console.ateliers.ConsoleProject;
import piscine.moulinette.console.ateliers.Mission;
import piscine.moulinette.console.commands.AtelierCommand;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.console.workspace.ExerciseEntry;
import piscine.moulinette.console.workspace.StudentSources;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** Accès aux documents du catalogue et aux fichiers Java explicitement fournis. */
final class Classroom {
    /** {@code utf8} est faux si le fichier a été lu en Windows-1252 : il sera réécrit en UTF-8. */
    record Source(String path, String content, boolean priority, boolean utf8) {
        Source(String path, String content, boolean priority) { this(path, content, priority, true); }
    }
    record Lesson(String title, String directory, String subject, List<Source> files,
                  List<Source> tests, List<Source> resources, boolean attempted, String correction, List<Source> answers, String lastResult,
                  boolean runnable, boolean keyboard) {}
    record Edit(String id, String path, String initial, String content) {}
    record Trial(String id, String input) {}
    private record Material(String title, Path reference, Path workspace,
                            List<Path> files, Path tests, boolean attempted, String lastResult) {}
    private final ConsoleSession session;

    Classroom(ConsoleSession session) { this.session = session; }

    private static String text(Path path) throws IOException {
        return Files.isRegularFile(path) ? TextFiles.text(path) : "";
    }

    private static List<Path> javaFiles(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) return List.of();
        try (var files = Files.walk(folder)) {
            return files.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                .filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
    }

    private static List<Source> examples(Path folder) throws IOException {
        List<Source> result = new ArrayList<>();
        for (Path file : javaFiles(folder)) {
            result.add(new Source(relative(folder, file), text(file), false));
        }
        return result;
    }

    private static String relative(Path parent, Path file) {
        return parent.relativize(file).toString().replace('\\', '/');
    }

    private Material find(String id) throws IOException {
        if (id == null || session.catalog() == null) throw new NoSuchElementException();
        Path root = session.repoRoot();
        Path content = session.catalog().contentRoot();
        if (Assessment.accepts(id) && !id.equals("projet-2")) {
            var assessment = new Assessment(id);
            Path dir = assessment.folder(content);
            if (!Files.isRegularFile(dir.resolve("sujet.md"))) throw new NoSuchElementException();
            String title = text(dir.resolve("sujet.md")).lines().findFirst().orElse(id).replaceFirst("^# ", "");
            var result = assessment.read(root);
            List<Path> files = javaFiles(dir.resolve("src/main/java")).stream().map(dir::relativize).toList();
            return new Material(title, dir, assessment.folder(root), files, dir.resolve("src/test/java"),
                result.attempts() > 0, result.output());
        }
        if (Mission.accepts(id)) {
            var mission = Mission.of(id);
            Path dir = mission.folder(content);
            Path brief = mission.brief(content).resolve("sujet.md");
            if (!Files.isRegularFile(brief)) throw new NoSuchElementException();
            String title = text(brief).lines().findFirst().orElse(id).replaceFirst("^# ", "");
            List<Path> files = mission.game() ? List.of(mission.gameFile()) :
                javaFiles(dir.resolve("src/main/java")).stream().map(dir::relativize)
                .filter(name -> !name.endsWith("Avis.java") && (!name.endsWith("TableAvis.java") || id.equals("defi-9")))
                .toList();
            var history = mission.read(root);
            Path tests = mission.game() ? dir.resolve(mission.gameTest()) : dir.resolve("src/test/java");
            return new Material(title, dir, mission.folder(root), files, tests, history.attempts() > 0, history.output());
        }
        if (id.matches("atelier-[1-9]")) {
            int number = Character.digit(id.charAt(8), 10);
            Path dir = AtelierCommand.folder(content, number);
            if (dir == null) throw new NoSuchElementException();
            Path dest = root.resolve("ateliers").resolve(dir.getFileName());
            Path history = root.resolve(".piscine/ateliers/" + number + ".txt");
            List<Path> files = number == 1 ? List.of(Path.of("MesTaches.java"))
                : javaFiles(dir.resolve("src")).stream().map(dir::relativize).toList();
            return new Material("Atelier " + number, dir, dest, files, dir.resolve("src/test/java"),
                Files.isRegularFile(history), text(history));
        }
        if (id.equals("projet-2")) {
            Path dir = AtelierCommand.folder(content, 6);
            if (dir != null && Files.isDirectory(dir.resolve("projet"))) {
                Path dest = root.resolve("ateliers").resolve(dir.getFileName());
                List<Path> files = new ArrayList<>();
                files.add(Path.of("projet/scenario.txt"));
                files.add(Path.of("projet/README.md"));
                for (Path file : javaFiles(dir.resolve("projet/src"))) files.add(dir.relativize(file));
                for (Path file : javaFiles(dir.resolve("src/main/java"))) files.add(dir.relativize(file));
                Path history = root.resolve(".piscine/ateliers/projet-2.txt");
                var assessment = new Assessment(id);
                var result = assessment.read(root);
                String output = assessment.moreRecentThan(root, history)
                    ? "Vérification du projet\n" + result.output() : text(history);
                return new Material("Gestionnaire de tâches en console", dir, dest, files, dir.resolve("projet/tests"),
                    result.attempts() > 0, output);
            }
        }
        if (id.matches("projet-[1-3]|jeu-[12]")) {
            Path folder = content.resolve("exercises").resolve(id.startsWith("projet")
                ? "projets-binome" : "projets-jeux");
            if (!Files.isDirectory(folder)) throw new NoSuchElementException();
            try (var dirs = Files.list(folder)) {
                Path dir = dirs.filter(p -> p.getFileName().toString().startsWith(id + "-"))
                    .findFirst().orElseThrow();
                return new Material(id, dir, root, List.of(), dir.resolve("tests"), false, "");
            }
        }
        ExerciseEntry exercise = session.catalog().sousGroupes().stream().flatMap(g -> g.exercices().stream())
            .filter(e -> e.id().equals(id)).findFirst().orElseThrow();
        Path dir = exercise.exerciseDir();
        Path dest = root.resolve("exercises").resolve(dir.getFileName());
        Path report = dest.resolve(".piscine/reports/" + id + ".json");
        boolean attempted = false;
        String lastResult = "";
        if (Files.isRegularFile(report)) {
            try {
                var results = JsonParser.parseString(text(report)).getAsJsonObject().getAsJsonObject("results");
                attempted = results != null && !results.has("preparation");
                if (attempted) {
                    var lines = new ArrayList<String>();
                    for (var entry : results.entrySet()) {
                        var result = entry.getValue().getAsJsonObject();
                        for (var message : result.getAsJsonArray("messages")) lines.add(message.getAsString());
                        for (var message : result.getAsJsonArray("suggestions")) lines.add(message.getAsString());
                    }
                    lastResult = lines.isEmpty() ? "Tests réussis." : String.join("\n", lines);
                }
            } catch (IOException | RuntimeException ignored) {
                lastResult = "Ancien rapport illisible. Vous pouvez relancer la vérification.";
            }
        }
        return new Material(exercise.title(), dir, dest, StudentSources.files(exercise, dir),
            dir.resolve("tests/src/test/java"), attempted, lastResult);
    }

    private Path safeFile(Path file) throws IOException {
        Path root = session.repoRoot().toRealPath();
        if (Files.isSymbolicLink(file) || !Files.isRegularFile(file) || !file.toRealPath().startsWith(root)) {
            throw new NoSuchElementException();
        }
        return file;
    }

    /** Seuls les programmes avec une méthode main fournie dans le départ sont proposés. */
    private static Path mainSource(Material item, String id) throws IOException {
        if (Mission.accepts(id) && Mission.of(id).step() != 1) return null;
        if (!Mission.accepts(id) && !id.equals("atelier-2") && !id.matches("[12]\\.\\d+\\.\\d+")) return null;
        for (Path path : item.files()) {
            if (text(item.reference().resolve(path)).contains("public static void main(")) return path;
        }
        return null;
    }

    CommandResult runTrial(Trial trial) throws IOException {
        if (trial == null || trial.input() == null || trial.input().length() > 16000) {
            throw new IllegalArgumentException("Saisie absente ou trop longue.");
        }
        var item = find(trial.id());
        Path file = mainSource(item, trial.id());
        if (file == null) throw new NoSuchElementException();
        return ConsoleProject.trySource(safeFile(item.workspace().resolve(file)), trial.input());
    }

    Lesson lesson(String id, boolean reveal) throws IOException {
        var item = find(id);
        var files = new ArrayList<Source>();
        for (Path rel : item.files()) {
            Path file = item.workspace().resolve(rel);
            if (!Files.isRegularFile(file)) continue; // Le stagiaire peut avoir renommé une classe.
            var source = TextFiles.read(safeFile(file));
            files.add(new Source(relative(item.workspace(), file), source.content(),
                text(item.reference().resolve(rel)).contains("TODO"), source.utf8()));
        }
        files.sort(Comparator.comparing(Source::priority).reversed());
        var resources = new ArrayList<Source>();
        var mission = Mission.accepts(id) ? Mission.of(id) : null;
        var paths = id.startsWith("atelier-") || (mission != null && mission.step() >= 7)
            ? List.of("src/main/resources/schema.sql", "src/main/resources/application.properties", "essai.http", "pom.xml")
            : List.of("starter/pom.xml");
        for (String path : paths) {
            Path file = item.reference().resolve(path);
            if (Files.isRegularFile(file)) resources.add(new Source(path, text(file), false));
        }
        if (mission != null) {
            for (String name : supportingClasses(mission)) {
                Path rel = Path.of("src/main/java/fr/piscine", mission.game() ? "luciole" : "escale", name + ".java");
                Path file = item.workspace().resolve(rel);
                if (Files.isRegularFile(file) && !item.files().contains(rel)) {
                    resources.add(new Source(name + ".java", text(safeFile(file)), false));
                }
            }
        }
        Path main = mainSource(item, id);
        boolean solo = id.equals("projet-2") && !item.files().isEmpty();
        if (solo) {
            Path brief = session.catalog().contentRoot().resolve("exercises/projets-binome/projet-2-persistance/sujet.md");
            resources.add(new Source("Consignes du projet", text(brief), false));
        }
        if (id.equals("projet-final")) {
            Path api = session.repoRoot().resolve("ateliers/09-jpa/src/main/java/fr/piscine/taches");
            for (String name : List.of("ServiceTaches.java", "Tache.java", "Statut.java")) {
                Path file = api.resolve(name);
                if (Files.isRegularFile(file)) resources.add(new Source(name, text(safeFile(file)), false));
            }
        }
        boolean show = item.attempted() && reveal;
        String subject = solo ? "projet/sujet.md" : "sujet.md";
        Path brief = mission == null ? item.reference() : mission.brief(session.catalog().contentRoot());
        List<Source> tests = mission != null && mission.game() ? List.of(single(item.tests())) : examples(item.tests());
        List<Source> answers = List.of();
        if (show && (id.startsWith("atelier-") || mission != null || (Assessment.accepts(id) && !solo))) {
            Path solution = item.reference().resolve("solution");
            answers = mission != null && mission.game()
                ? List.of(single(solution.resolve(Mission.PACKAGE).resolve(mission.gameFile().getFileName())))
                : examples(solution);
        }
        return new Lesson(item.title(), item.workspace().toString(), text(brief.resolve(subject)),
            files, tests, resources, item.attempted(),
            show ? text(brief.resolve(solo ? "projet/correction.md" : "correction.md")) : "", answers,
            item.lastResult(), main != null, main != null && text(item.reference().resolve(main)).contains("System.in"));
    }

    private static Source single(Path file) throws IOException {
        return new Source(file.getFileName().toString(), text(file), false);
    }

    private static List<String> supportingClasses(Mission mission) {
        if (!mission.game()) return mission.step() == 9 ? List.of("Avis", "TableAvis") : List.of();
        return switch (mission.step()) {
            case 4 -> List.of("Depart", "Navigation", "Eclairage", "ConsoleLuciole");
            case 5, 6, 7 -> List.of("Resultat");
            case 8 -> List.of("ServiceJeu", "Partie", "Registre");
            case 9 -> List.of("TableParties", "Partie", "Registre", "ServiceJeu");
            default -> List.of();
        };
    }

    private static Path selected(Material item, String path) {
        return item.files().stream().filter(p -> p.toString().replace('\\', '/').equals(path))
            .findFirst().orElseThrow();
    }

    /** Un dossier prévu par le catalogue mais absent (supprimé, pas encore copié) est recréé, vide. */
    Path folder(String id, String path) throws IOException {
        var item = find(id);
        Path dir = item.workspace();
        if (path != null) dir = dir.resolve(selected(item, path)).getParent();
        else if (!item.files().isEmpty()) dir = dir.resolve(item.files().getFirst()).getParent();
        Path root = session.repoRoot().toRealPath();
        if (Files.notExists(dir, LinkOption.NOFOLLOW_LINKS)) {
            Path existing = dir.toAbsolutePath().normalize();
            while (existing != null && Files.notExists(existing, LinkOption.NOFOLLOW_LINKS)) existing = existing.getParent();
            if (existing == null || !existing.toRealPath().startsWith(root)) throw new NoSuchElementException();
            Files.createDirectories(dir);
        }
        if (!dir.toRealPath().startsWith(root)) throw new NoSuchElementException();
        return dir;
    }

    /** Le chemin envoyé sélectionne un nom connu du catalogue. Il n’est jamais résolu directement. */
    synchronized boolean save(Edit edit) throws IOException {
        if (edit.content() == null || edit.initial() == null || edit.content().length() > 200_000) {
            throw new IllegalArgumentException("Document manquant ou trop long.");
        }
        var item = find(edit.id());
        Path rel = selected(item, edit.path());
        Path target = safeFile(item.workspace().resolve(rel));
        // Comparaison avec le texte tel qu’il a été envoyé à l’éditeur, même s’il n’était pas en UTF-8.
        if (!TextFiles.text(target).equals(edit.initial())) return false;
        return TextFiles.replace(target, edit.content(), ".edition-",
            () -> TextFiles.text(target).equals(edit.initial()));
    }

    /** Un rendu de groupe peut générer un rapport sans tentative individuelle. */
    boolean attempted(ExerciseEntry exercise) {
        Path report = session.repoRoot().resolve("exercises").resolve(exercise.exerciseDir().getFileName())
            .resolve(".piscine/reports/" + exercise.id() + ".json");
        if (!Files.isRegularFile(report, LinkOption.NOFOLLOW_LINKS)) return false;
        try {
            var results = JsonParser.parseString(text(report)).getAsJsonObject().getAsJsonObject("results");
            return results != null && !results.has("preparation");
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    List<Map<String, Object>> progress() {
        var labs = new ArrayList<Map<String, Object>>();
        for (int n = 1; n <= 9; n++) {
            var lab = new LinkedHashMap<String, Object>();
            Path dir = session.repoRoot().resolve(".piscine/ateliers");
            lab.put("numero", n);
            lab.put("done", Files.isRegularFile(dir.resolve(n + ".ok")));
            lab.put("attempted", Files.isRegularFile(dir.resolve(n + ".txt")));
            labs.add(lab);
        }
        return labs;
    }
}
