package piscine.moulinette.gui;

import com.google.gson.JsonParser;
import piscine.moulinette.console.ConsoleSession;
import piscine.moulinette.console.ateliers.ConsoleProject;
import piscine.moulinette.console.commands.AtelierCommand;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.console.workspace.ExerciseEntry;
import piscine.moulinette.console.workspace.StudentSources;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** Accès aux documents du catalogue et aux fichiers Java explicitement fournis. */
final class Classroom {
    record Source(String path, String content, boolean priority) {}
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
        return Files.isRegularFile(path) ? Files.readString(path) : "";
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
                return new Material("Gestionnaire de tâches en console", dir, dest, files, dir.resolve("projet/tests"),
                    Files.isRegularFile(history), text(history));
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
            } catch (RuntimeException ignored) {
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
        if (!id.equals("atelier-2") && !id.matches("[12]\\.\\d+\\.\\d+")) return null;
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
            files.add(new Source(relative(item.workspace(), file), text(safeFile(file)),
                text(item.reference().resolve(rel)).contains("TODO")));
        }
        files.sort(Comparator.comparing(Source::priority).reversed());
        var resources = new ArrayList<Source>();
        var paths = id.startsWith("atelier-")
            ? List.of("src/main/resources/schema.sql", "src/main/resources/application.properties", "essai.http", "pom.xml")
            : List.of("starter/pom.xml");
        for (String path : paths) {
            Path file = item.reference().resolve(path);
            if (Files.isRegularFile(file)) resources.add(new Source(path, text(file), false));
        }
        Path main = mainSource(item, id);
        boolean solo = id.equals("projet-2") && !item.files().isEmpty();
        if (solo) {
            Path brief = session.catalog().contentRoot().resolve("exercises/projets-binome/projet-2-persistance/sujet.md");
            resources.add(new Source("Consignes du projet", text(brief), false));
        }
        boolean show = item.attempted() && reveal && !solo;
        String subject = solo ? "projet/sujet.md" : "sujet.md";
        return new Lesson(item.title(), item.workspace().toString(), text(item.reference().resolve(subject)),
            files, examples(item.tests()), resources, item.attempted(),
            show ? text(item.reference().resolve("correction.md")) : "",
            show && id.startsWith("atelier-") ? examples(item.reference().resolve("solution")) : List.of(),
            item.lastResult(), main != null, main != null && text(item.reference().resolve(main)).contains("System.in"));
    }

    private static Path selected(Material item, String path) {
        return item.files().stream().filter(p -> p.toString().replace('\\', '/').equals(path))
            .findFirst().orElseThrow();
    }

    Path folder(String id, String path) throws IOException {
        var item = find(id);
        Path dir = item.workspace();
        if (path != null) dir = dir.resolve(selected(item, path)).getParent();
        else if (!item.files().isEmpty()) dir = dir.resolve(item.files().getFirst()).getParent();
        if (!dir.toRealPath().startsWith(session.repoRoot().toRealPath())) throw new NoSuchElementException();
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
        if (!Files.readString(target).equals(edit.initial())) return false;
        Path tmp = Files.createTempFile(target.getParent(), ".edition-", ".tmp");
        try {
            Files.writeString(tmp, edit.content());
            if (!Files.readString(target).equals(edit.initial())) return false;
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } finally {
            Files.deleteIfExists(tmp);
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
