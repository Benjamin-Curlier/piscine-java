package piscine.moulinette.gui;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import piscine.moulinette.console.ateliers.Assessment;
import piscine.moulinette.console.ateliers.Mission;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.console.trigger.MoulinetteRunner.ExoOutcome;
import piscine.moulinette.console.trigger.MoulinetteRunner.Outcome;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Entraînement local. Ni la réponse libre, ni le code, ni les sorties de commandes ne quittent la fiche. */
final class OfflineGuide {
    private static final Gson JSON = new Gson();
    private final Path workspace;
    private final Path file;
    private final List<Unit> units;
    private final List<String> titles = new ArrayList<>();
    private final String configurationIssue;

    private record Drill(String prompt, String code, List<String> answers, String why) {}
    private record Unit(String skill, String focus, String tip, String repair, String course, List<Drill> drills) {}
    record Practice(int attempts, int correct, int streak, int best) {
        static Practice empty() { return new Practice(0, 0, 0, 0); }
        Practice next(boolean ok) {
            int run = ok ? streak + 1 : 0;
            return new Practice(attempts + 1, correct + (ok ? 1 : 0), run, Math.max(best, run));
        }
        boolean valid() {
            return attempts >= correct && correct >= best && best >= streak && streak >= 0;
        }
    }

    private record Log(int version, boolean solo, Map<Integer, Practice> practice, Map<String, Integer> blocks) {
        static Log empty() { return new Log(1, true, new LinkedHashMap<>(), new LinkedHashMap<>()); }
    }

    record Stage(String skill, String title, String focus, String tip, String repair, String course,
                 String prompt, String code, Practice practice) {}
    record Snapshot(boolean solo, List<Stage> stages, Map<String, Integer> blocks,
                    Map<String, Assessment.Status> grades, List<String> warnings) {}
    record Action(String type, Integer step, Integer attempt, String value) {}
    record Feedback(boolean ok, String answer, String why, Practice practice) {}

    OfflineGuide(Path content, Path workspace) {
        this.workspace = workspace;
        this.file = workspace.resolve(".piscine/autonomie-v1.json");
        Path config = content == null ? null : content.resolve("ateliers/autonomie/guide.json");
        if (config == null || Files.notExists(config)) {
            units = List.of();
            configurationIssue = "";
            return;
        }
        List<Unit> loaded;
        String issue = "";
        try {
            var entries = JSON.fromJson(Files.readString(config), Unit[].class);
            if (entries == null || entries.length != 9) throw new IOException("Nombre d’étapes incorrect.");
            for (int n = 1; n <= 9; n++) {
                Unit unit = entries[n - 1];
                if (unit == null || unit.drills == null || unit.drills.size() != 3
                    || unit.drills.stream().anyMatch(d -> d == null || d.answers == null || d.answers.isEmpty()
                        || d.answers.stream().anyMatch(s -> s == null || s.isBlank()))) {
                    throw new IOException("Entraînement incomplet.");
                }
                var brief = new Assessment("epreuve-" + n).folder(content).resolve("sujet.md");
                titles.add(Files.readString(brief).lines().findFirst().orElse("").replaceFirst("^# ", ""));
            }
            loaded = List.of(entries);
        } catch (IOException | JsonParseException invalid) {
            // Le catalogue et les travaux existants doivent rester accessibles même avec un ZIP incomplet.
            loaded = List.of();
            issue = "Guide incomplet. Extrayez de nouveau le ZIP complet dans un autre dossier. "
                + "Conservez votre dossier de travail.";
        }
        units = loaded;
        configurationIssue = issue;
    }

    private static boolean known(String id) {
        return id != null && (Assessment.accepts(id) || Mission.accepts(id) || id.matches("atelier-[1-9]|[1-6]\\.\\d\\.\\d"));
    }

    private Log read() throws IOException {
        if (!configurationIssue.isEmpty()) throw new IOException(configurationIssue);
        if (Files.notExists(file)) return Log.empty();
        try {
            var log = JSON.fromJson(Files.readString(file), Log.class);
            if (log != null && log.version == 1 && log.practice != null && log.blocks != null
                && log.practice.entrySet().stream().allMatch(e -> e.getKey() != null && e.getKey() >= 1
                    && e.getKey() <= 9 && e.getValue() != null && e.getValue().valid())
                && log.blocks.entrySet().stream().allMatch(e -> known(e.getKey())
                    && e.getValue() != null && e.getValue() > 0)) return log;
        } catch (JsonParseException ignored) {
            // Le guide ne remplace jamais un carnet illisible.
        }
        throw new IOException("Conservez une copie de .piscine/autonomie-v1.json puis renommez-le pour "
            + "réinitialiser uniquement l’entraînement. Les évaluations et vos programmes sont séparés.");
    }

    private void save(Log log) throws IOException {
        TextFiles.replace(file, JSON.toJson(log), ".guide-");
    }

    private Drill current(int step, Practice practice) {
        List<Drill> drills = units.get(step - 1).drills;
        return drills.get(practice.attempts % drills.size());
    }

    synchronized Snapshot snapshot() throws IOException {
        Log log = read();
        List<Stage> stages = new ArrayList<>();
        for (int i = 0; i < units.size(); i++) {
            Unit unit = units.get(i);
            Practice p = log.practice.getOrDefault(i + 1, Practice.empty());
            Drill drill = current(i + 1, p);
            stages.add(new Stage(unit.skill, titles.get(i), unit.focus, unit.tip, unit.repair, unit.course,
                drill.prompt, drill.code, p));
        }
        Map<String, Assessment.Status> results = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        for (Assessment assessment : Assessment.all()) {
            try {
                results.put(assessment.id(), assessment.status(workspace));
            } catch (IOException error) {
                warnings.add(error.getMessage());
            }
        }
        return new Snapshot(log.solo, stages, log.blocks, results, warnings);
    }

    synchronized Object apply(Action action) throws IOException {
        if (action == null || action.value == null || action.value.isBlank() || action.value.length() > 80) {
            throw new IllegalArgumentException();
        }
        Log log = read();
        if ("mode".equals(action.type) && List.of("solo", "accompagne").contains(action.value)) {
            boolean solo = action.value.equals("solo");
            save(new Log(1, solo, log.practice, log.blocks));
            return Map.of("solo", solo);
        }
        if (!"drill".equals(action.type) || action.step == null || action.step < 1 || action.step > units.size()) {
            throw new IllegalArgumentException();
        }
        Practice before = log.practice.getOrDefault(action.step, Practice.empty());
        if (action.attempt == null || action.attempt != before.attempts) throw new Notebook.StaleAttempt();
        Drill drill = current(action.step, before);
        boolean ok = drill.answers.stream().anyMatch(a -> a.equalsIgnoreCase(action.value.strip()));
        Practice after = before.next(ok);
        log.practice.put(action.step, after);
        save(log);
        return new Feedback(ok, drill.answers.getFirst(), drill.why, after);
    }

    /**
     * Retrouve le résultat de l’exercice dans la sortie de {@code submit} à partir des libellés de la
     * moulinette ({@link Outcome}), sans dépendre de leur texte. Vide si le libellé est inconnu.
     */
    static Optional<ExoOutcome> outcome(String id, String output) {
        String marker = "Exo " + id + "  ";
        String line = output.lines().filter(s -> s.contains(marker)).findFirst().orElse(null);
        if (line == null) return Optional.empty();
        String label = line.substring(line.indexOf(marker) + marker.length()).strip();
        return Arrays.stream(Outcome.values()).map(status -> new ExoOutcome(id, status, ""))
            .filter(candidate -> candidate.label().equals(label)).findFirst();
    }

    /** Les erreurs de saisie libre et les commandes de démarrage d’un serveur ne sont pas des rendus. */
    synchronized void observe(String id, String command, CommandResult result) throws IOException {
        if (units.isEmpty() || !known(id)) return;
        boolean passed = result.exitCode() == 0;
        if (id.startsWith("atelier-")) {
            if (!command.equals("atelier " + id.substring(8))) return;
        } else if (id.matches("[1-6]\\.\\d\\.\\d")) {
            if (!command.equals("submit " + id.substring(0, 3))) return;
            var outcome = outcome(id, result.output());
            // Un exercice intact ou une panne technique ne disent rien du code du stagiaire.
            if (outcome.isEmpty() || outcome.get().status() == Outcome.TODO
                || outcome.get().status() == Outcome.ERROR) return;
            // « Tests réussis — terminez d’abord les exercices précédents » : le code de la fiche est juste.
            passed = outcome.get().ok();
        } else {
            // Les missions et les évaluations ont leurs propres compteurs, même dans le terminal.
            return;
        }
        Log log = read();
        int previous = log.blocks.getOrDefault(id, 0);
        if (passed && previous == 0) return;
        log.blocks.remove(id);
        if (!passed) log.blocks.put(id, previous + 1);
        save(log);
    }
}
