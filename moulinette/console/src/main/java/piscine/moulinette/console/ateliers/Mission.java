package piscine.moulinette.console.ateliers;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Adresses communes au terminal, aux tests et à l’éditeur. Aucun chemin saisi par le navigateur. */
public record Mission(String type, int step) {
    private static final Gson JSON = new Gson();
    private static final List<String> TYPES = List.of("luciole", "enquete", "defi");
    private static final List<String> CLASSES = List.of("Depart", "Navigation", "Eclairage", "Traversee",
        "Palmares", "Carnet", "Journal", "Capitainerie", "Archives");
    public static final String PACKAGE = "fr/piscine/luciole/";

    public Mission {
        if (!TYPES.contains(type) || step < 1 || step > 9) throw new IllegalArgumentException();
    }

    public static boolean accepts(String id) {
        return id != null && id.matches("(luciole|enquete|defi)-[1-9]");
    }

    public static Mission of(String id) {
        if (!accepts(id)) throw new NoSuchElementException();
        return new Mission(id.substring(0, id.length() - 2), Character.digit(id.charAt(id.length() - 1), 10));
    }

    public static List<Mission> all() {
        var list = new ArrayList<Mission>();
        for (int step = 1; step <= 9; step++) {
            for (String type : TYPES) list.add(new Mission(type, step));
        }
        return List.copyOf(list);
    }

    public boolean game() { return type.equals("luciole"); }
    public String id() { return type + "-" + step; }
    public Path folder(Path root) {
        return root.resolve("ateliers").resolve(game() ? "luciole" : "escales/" + id());
    }
    public Path brief(Path content) {
        return game() ? folder(content).resolve("missions/" + step) : folder(content);
    }

    public Path gameFile() {
        return Path.of("src/main/java/" + PACKAGE + CLASSES.get(step - 1) + ".java");
    }

    public Path gameTest() {
        return Path.of("src/test/java/" + PACKAGE + "Etape" + step + "Test.java");
    }

    public String testFilter() {
        return IntStream.rangeClosed(1, step).mapToObj(i -> "Etape" + i + "Test").collect(Collectors.joining(","));
    }

    /** Le compteur est séparé des XP et des notes. Aucune saisie du clavier dans le bilan exporté. */
    public record History(int attempts, boolean passed, boolean achieved, String date, String output) {
        public static History empty() { return new History(0, false, false, "", ""); }
    }

    private Path historyFile(Path workspace) {
        return workspace.resolve(".piscine/luciole/" + id() + ".json");
    }

    public History read(Path workspace) throws IOException {
        Path file = historyFile(workspace);
        if (!Files.isRegularFile(file)) return History.empty();
        try {
            History history = JSON.fromJson(Files.readString(file), History.class);
            if (history != null && history.attempts() > 0 && history.output() != null && history.date() != null) {
                return history;
            }
        } catch (JsonParseException ignored) {
            // Le dernier compte rendu reste sur disque jusqu’au prochain essai.
        }
        return History.empty();
    }

    public void recordResult(Path workspace, boolean passed, String output) throws IOException {
        History last = read(workspace);
        History updated = new History(last.attempts() + 1, passed, passed || last.achieved(),
            LocalDate.now().toString(), output);
        Path file = historyFile(workspace);
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), ".essai-", ".tmp");
        try {
            Files.writeString(tmp, JSON.toJson(updated));
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
