package piscine.moulinette.gui;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import piscine.moulinette.console.ateliers.Mission;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/** Les rappels et indices suivent l’espace du stagiaire, indépendamment du port attribué au navigateur. */
final class Notebook {
    private static final Gson JSON = new Gson();
    private static final List<Integer> DAYS = List.of(1, 3, 7, 14, 30);
    private static final Set<String> GAMES = Set.of("signaux", "route", "cale", "radio");
    private final Path workspace;
    private final Path file;
    private final Clock clock;
    private final Map<String, List<String>> hints;
    private final List<String> warnings;
    private final Map<String, Card> cards = new LinkedHashMap<>();
    private final Map<String, String> missions = new LinkedHashMap<>();

    private record Card(String id, int step, String title, String prompt, String code,
                        List<String> choices, int answer, String why, String lesson) {}
    record Question(String id, int step, String title, String prompt, String code, List<String> choices, String lesson) {}
    record Challenge(String id, String title, int attempts, boolean passed, boolean achieved, String date) {}
    record Round(int attempts, int best, int last, String date) {}
    record Review(int attempts, int correct, int level, boolean lastOk, String date, String due) {
        Review next(boolean ok, LocalDate today) {
            int newLevel = 0;
            LocalDate next = today;
            if (ok) {
                if (level > 0 && today.isBefore(LocalDate.parse(due))) {
                    // Rejouer avant l’échéance n’allonge pas artificiellement l’intervalle.
                    newLevel = level;
                    next = LocalDate.parse(due);
                } else {
                    newLevel = Math.min(level + 1, DAYS.size());
                    next = today.plusDays(DAYS.get(newLevel - 1));
                }
            }
            return new Review(attempts + 1, correct + (ok ? 1 : 0), newLevel, ok, today.toString(), next.toString());
        }
    }

    private record Log(int version, Map<String, Integer> hints,
                       Map<String, Review> reviews, Map<String, Round> games) {
        static Log empty() { return new Log(1, new LinkedHashMap<>(), new LinkedHashMap<>(), new LinkedHashMap<>()); }
    }

    record Snapshot(String today, List<Challenge> missions, List<Question> cards, Map<String, List<String>> hints,
                    Map<String, Review> reviews, Map<String, Round> games, List<String> warnings) {}
    record Action(String type, String id, Integer value, Integer attempt) {}
    record Feedback(boolean ok, int answer, String why, Review review) {}

    /**
     * Le catalogue et les travaux existants doivent rester accessibles même avec un ZIP incomplet :
     * un fichier de contenu illisible est ignoré et signalé dans {@link Snapshot#warnings()}.
     */
    Notebook(Path content, Path workspace, Clock clock) {
        this.workspace = workspace;
        this.file = workspace.resolve(".piscine/carnet-v1.json");
        this.clock = clock;
        if (content == null) {
            hints = Map.of();
            warnings = List.of();
            return;
        }
        List<String> issues = new ArrayList<>();
        Path base = content.resolve("ateliers");
        Map<String, List<String>> clues = Map.of();
        try {
            clues = hints(base.resolve("indices.json"));
        } catch (IOException | JsonParseException invalid) {
            issues.add("Indices indisponibles : le fichier ateliers/indices.json est illisible.");
        }
        hints = clues;
        try {
            for (Card card : cards(base.resolve("revisions.json"))) cards.put(card.id(), card);
        } catch (IOException | JsonParseException invalid) {
            issues.add("Cartes de révision indisponibles : le fichier ateliers/revisions.json est illisible.");
        }
        for (Mission mission : Mission.all()) {
            Path brief = mission.brief(content).resolve("sujet.md");
            if (!Files.isRegularFile(brief)) continue;
            try {
                String title = Files.readString(brief).lines().findFirst().orElse(mission.id());
                missions.put(mission.id(), title.replaceFirst("^# ", ""));
            } catch (IOException unreadable) {
                issues.add("Activité " + mission.id() + " indisponible : son sujet est illisible.");
            }
        }
        if (!issues.isEmpty()) {
            issues.add("Extrayez de nouveau le ZIP complet dans un autre dossier. Conservez votre dossier de travail.");
        }
        warnings = List.copyOf(issues);
    }

    /** Problèmes de contenu détectés au démarrage. Vide si la distribution est complète. */
    List<String> warnings() {
        return warnings;
    }

    private static Map<String, List<String>> hints(Path path) throws IOException {
        if (!Files.isRegularFile(path)) return Map.of();
        Map<String, List<String>> loaded = JSON.fromJson(Files.readString(path),
            new TypeToken<Map<String, List<String>>>() {}.getType());
        if (loaded == null || loaded.entrySet().stream().anyMatch(e -> e.getKey() == null || e.getValue() == null
                || e.getValue().isEmpty() || e.getValue().stream().anyMatch(s -> s == null))) {
            throw new JsonParseException("Indices incomplets.");
        }
        return loaded;
    }

    private static List<Card> cards(Path path) throws IOException {
        if (!Files.isRegularFile(path)) return List.of();
        Card[] loaded = JSON.fromJson(Files.readString(path), Card[].class);
        if (loaded == null || Arrays.stream(loaded).anyMatch(c -> c == null || c.id == null || c.prompt == null
                || c.why == null || c.choices == null || c.choices.isEmpty() || c.choices.contains(null)
                || c.answer < 0 || c.answer >= c.choices.size())) {
            throw new JsonParseException("Cartes incomplètes.");
        }
        return List.of(loaded);
    }

    private Log read() throws IOException {
        if (Files.notExists(file)) return Log.empty();
        try {
            Log log = JSON.fromJson(Files.readString(file), Log.class);
            if (log != null && log.version == 1 && log.hints != null && log.reviews != null && log.games != null
                    && log.hints.values().stream().allMatch(n -> n != null && n >= 0 && n <= 3)
                    && log.reviews.values().stream().allMatch(Notebook::validReview)
                    && log.games.values().stream().allMatch(Notebook::validGame)) return log;
        } catch (JsonParseException ignored) {
            // Le fichier existant est conservé. L’utilisateur peut récupérer sa copie.
        }
        throw new IOException("Carnet illisible. Gardez une copie de .piscine/carnet-v1.json et prévenez le formateur.");
    }

    private static boolean validDate(String date) {
        if (date == null) return false;
        try {
            LocalDate.parse(date);
            return true;
        } catch (java.time.format.DateTimeParseException invalid) {
            return false;
        }
    }

    private static boolean validReview(Review r) {
        return r != null && r.attempts > 0 && r.correct >= 0 && r.correct <= r.attempts && r.level >= 0
            && r.level <= DAYS.size() && validDate(r.date) && validDate(r.due);
    }

    private static boolean validGame(Round r) {
        return r != null && r.attempts > 0 && r.best <= 4 && r.last >= 0 && r.last <= r.best && validDate(r.date);
    }

    private void save(Log log) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), ".carnet-", ".tmp");
        try {
            Files.writeString(tmp, JSON.toJson(log));
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    synchronized Snapshot snapshot() throws IOException {
        Log log = read();
        List<Challenge> list = new ArrayList<>();
        for (var item : missions.entrySet()) {
            var h = Mission.of(item.getKey()).read(workspace);
            list.add(new Challenge(item.getKey(), item.getValue(), h.attempts(), h.passed(), h.achieved(), h.date()));
        }
        Map<String, List<String>> visible = new LinkedHashMap<>();
        hints.forEach((id, series) -> visible.put(id, series.subList(0, Math.min(series.size(), log.hints.getOrDefault(id, 0)))));
        var questions = cards.values().stream().map(c -> new Question(c.id, c.step, c.title, c.prompt,
            c.code, c.choices, c.lesson)).toList();
        return new Snapshot(LocalDate.now(clock).toString(), list, questions, visible, log.reviews, log.games, warnings);
    }

    /** Seuls un identifiant connu, un compteur et un choix borné sont enregistrés. */
    synchronized Object apply(Action action) throws IOException {
        if (action == null || action.id == null || action.type == null || action.value == null) throw new IllegalArgumentException();
        Log log = read();
        LocalDate today = LocalDate.now(clock);
        Object result;
        String id = action.id;
        switch (action.type) {
            case "hint" -> {
                List<String> series = hints.get(id);
                if (series == null) throw new NoSuchElementException();
                int seen = log.hints.getOrDefault(id, 0);
                if (action.value < 1 || action.value > series.size() || action.value > seen + 1) {
                    throw new IllegalArgumentException();
                }
                int count = Math.max(action.value, seen);
                log.hints.put(id, count);
                result = series.subList(0, count);
            }
            case "review" -> {
                Card card = cards.get(id);
                if (card == null) throw new NoSuchElementException();
                if (action.value < 0 || action.value >= card.choices.size()) throw new IllegalArgumentException();
                Review before = log.reviews.getOrDefault(id, new Review(0, 0, 0, false, "", ""));
                if (action.attempt == null || action.attempt != before.attempts) throw new StaleAttempt();
                Review after = before.next(action.value == card.answer, today);
                log.reviews.put(id, after);
                result = new Feedback(after.lastOk, card.answer, card.why, after);
            }
            case "game" -> {
                if (!GAMES.contains(id)) throw new NoSuchElementException();
                if (action.value < 0 || action.value > 4) throw new IllegalArgumentException();
                Round previous = log.games.getOrDefault(id, new Round(0, 0, 0, ""));
                if (action.attempt == null || action.attempt != previous.attempts) throw new StaleAttempt();
                Round updated = new Round(previous.attempts + 1, Math.max(previous.best, action.value),
                    action.value, today.toString());
                log.games.put(id, updated);
                result = updated;
            }
            default -> throw new IllegalArgumentException();
        }
        save(log);
        return result;
    }

    static final class StaleAttempt extends RuntimeException {}
}
