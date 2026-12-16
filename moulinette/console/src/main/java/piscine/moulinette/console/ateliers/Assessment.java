package piscine.moulinette.console.ateliers;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import piscine.moulinette.console.checkers.JavaToolkit;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.runner.ProcessResult;
import piscine.moulinette.runner.ProcessRunner;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Une épreuve travaille sur une copie des sources, avec les tests et le POM de la distribution. */
public record Assessment(String id) {
    private static final Gson JSON = new Gson();
    private static final Path JAVA = Path.of("src/main/java");

    public Assessment {
        if (!accepts(id)) throw new IllegalArgumentException("Évaluation inconnue.");
    }

    public static boolean accepts(String id) {
        return id != null && id.matches("epreuve-[1-9]|projet-2|projet-final");
    }

    public static List<Assessment> all() {
        var list = new ArrayList<Assessment>();
        for (int n = 1; n <= 9; n++) list.add(new Assessment("epreuve-" + n));
        list.add(new Assessment("projet-2"));
        list.add(new Assessment("projet-final"));
        return List.copyOf(list);
    }

    public boolean menu() { return id.equals("projet-2"); }
    public boolean api() { return id.equals("projet-final"); }

    public Path folder(Path root) {
        if (menu()) return root.resolve("ateliers/06-fichier/projet");
        return root.resolve("ateliers/autonomie").resolve(api() ? "final" : id);
    }

    public record Result(int attempts, int failures, boolean passed, boolean achieved, String date,
                         String fingerprint, String output) {}
    public record Status(int attempts, int failures, boolean passed, boolean achieved, String date, boolean changed) {}

    private Path file(Path root) {
        return root.resolve(".piscine/autonomie/" + id + ".json");
    }

    /** Le menu garde deux historiques distincts, le scénario libre et le contrôle du projet. */
    public boolean moreRecentThan(Path root, Path other) throws IOException {
        Path path = file(root);
        return Files.isRegularFile(path) && (!Files.isRegularFile(other)
            || Files.getLastModifiedTime(path).compareTo(Files.getLastModifiedTime(other)) >= 0);
    }

    public Result read(Path root) throws IOException {
        Path path = file(root);
        if (Files.notExists(path)) return new Result(0, 0, false, false, "", "", "");
        try {
            Result r = JSON.fromJson(Files.readString(path), Result.class);
            if (r != null && r.attempts > 0 && r.failures >= 0 && r.failures <= r.attempts
                    && r.date != null && r.output != null
                    && r.fingerprint != null && r.fingerprint.matches("[a-f0-9]{64}")) return r;
        } catch (JsonParseException ignored) {
            // Le fichier reste intact. Le reste du parcours fonctionne indépendamment.
        }
        throw new IOException("Résultat illisible. Conservez une copie puis renommez " + path.getFileName()
            + " dans .piscine/autonomie avant de réessayer.");
    }

    public Status status(Path root) throws IOException {
        Result r = read(root);
        boolean changed = false;
        if (r.attempts > 0) {
            try {
                changed = !r.fingerprint.equals(fingerprint(sources(root)));
            } catch (IOException missing) {
                changed = true;
            }
        }
        return new Status(r.attempts, r.failures, r.passed, r.achieved, r.date, changed);
    }

    private void save(Path root, Result result) throws IOException {
        Path path = file(root);
        Files.createDirectories(path.getParent());
        Path tmp = Files.createTempFile(path.getParent(), ".evaluation-", ".tmp");
        try {
            Files.writeString(tmp, JSON.toJson(result));
            Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private Map<String, byte[]> sources(Path root) throws IOException {
        var files = new TreeMap<String, byte[]>();
        if (api()) collect(root, root.resolve("ateliers/09-jpa").resolve(JAVA), files);
        if (menu()) collect(root, root.resolve("ateliers/06-fichier").resolve(JAVA), files);
        collect(root, folder(root).resolve(menu() ? Path.of("src") : JAVA), files);
        return files;
    }

    private static void collect(Path root, Path base, Map<String, byte[]> files) throws IOException {
        Path realRoot = root.toRealPath();
        if (!Files.isDirectory(base) || !base.toRealPath().startsWith(realRoot)) {
            throw new IOException("Dossier de sources introuvable. Vérifiez le dossier avec Mes fichiers.");
        }
        int before = files.size();
        try (var walk = Files.walk(base)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || !file.toRealPath().startsWith(realRoot)) {
                    throw new IOException("Utilisez des fichiers Java ordinaires dans le dossier de travail.");
                }
                String name = base.relativize(file).toString().replace('\\', '/');
                if (files.putIfAbsent(name, Files.readAllBytes(file)) != null) {
                    throw new IOException("Deux fichiers portent le même nom dans le projet assemblé. " + name);
                }
            }
        }
        if (before == files.size()) throw new IOException("Aucun fichier Java dans " + root.relativize(base));
    }

    private static String fingerprint(Map<String, byte[]> files) {
        try {
            var hash = MessageDigest.getInstance("SHA-256");
            files.forEach((name, source) -> {
                hash.update(name.getBytes(StandardCharsets.UTF_8));
                hash.update((byte) 0);
                hash.update(source);
                hash.update((byte) 0);
            });
            return HexFormat.of().formatHex(hash.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static void writeFiles(Path destination, Map<String, byte[]> files) throws IOException {
        for (var entry : files.entrySet()) {
            Path target = destination.resolve(entry.getKey());
            Files.createDirectories(target.getParent());
            Files.write(target, entry.getValue());
        }
    }

    private static void removeTemporaryProject(Path project) throws IOException {
        try (var walk = Files.walk(project)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }

    /** Essai manuel indépendant de la notation et du serveur de l’atelier 9. */
    public CommandResult startApi(Path content, Path workspace, MavenTool maven, PracticeServer server)
            throws IOException, InterruptedException {
        if (!api()) throw new IllegalStateException("Seul le projet final fournit cette API.");
        if (server.running()) return CommandResult.error("Arrêtez d’abord l’application avec atelier arreter.\n");
        Map<String, byte[]> files = sources(workspace);
        // Sous Windows, un serveur resté ouvert verrouille encore le JAR du dossier target.
        String previous = server.stopPrevious(workspace);
        Path temporary = Files.createTempDirectory("pj-api-");
        try {
            // Le POM de l’atelier 9 embarque aussi le client HTTP situé dans le dossier voisin.
            Path labs = content.resolve("ateliers");
            Path project = Files.createDirectory(temporary.resolve("09-jpa"));
            Path settings = Path.of("src/main/resources/application.properties");
            Files.copy(labs.resolve("09-jpa/pom.xml"), project.resolve("pom.xml"));
            Files.createDirectories(project.resolve(settings).getParent());
            Files.copy(labs.resolve("09-jpa").resolve(settings), project.resolve(settings));
            Path client = Files.createDirectory(temporary.resolve("client"));
            Files.copy(labs.resolve("client/index.html"), client.resolve("index.html"));
            writeFiles(project.resolve(JAVA), files);
            var build = maven.run(workspace, project, true);
            CommandResult result = build.success() ? server.startFinal(workspace, folder(workspace), project)
                : cleanOutput(WorkshopReport.diagnostic(build), project);
            return new CommandResult(result.exitCode(), previous + result.output(), false);
        } finally {
            removeTemporaryProject(temporary);
        }
    }

    private static CommandResult cleanOutput(CommandResult result, Path project) {
        String output = result.output().replace(project.toString() + File.separator, "")
            .replace(project.toString().replace('\\', '/') + "/", "");
        return new CommandResult(result.exitCode(), output, false);
    }

    public CommandResult check(Path content, Path workspace, MavenTool maven) throws IOException {
        Result last = read(workspace);
        Map<String, byte[]> files = sources(workspace);
        Path project = Files.createTempDirectory("pj-examen-");
        CommandResult result;
        try {
            writeFiles(project.resolve(JAVA), files);
            if (menu()) {
                result = MenuCheck.check(project);
            } else {
                Path tests = Path.of("src/test/java");
                var reference = new TreeMap<String, byte[]>();
                collect(content, folder(content).resolve(tests), reference);
                writeFiles(project.resolve(tests), reference);
                if (id.matches("epreuve-[1-6]")) {
                    result = checkJava(project);
                } else {
                    Files.copy(content.resolve("ateliers/autonomie/pom.xml"), project.resolve("pom.xml"));
                    result = WorkshopReport.summarize(project, maven.run(workspace, project, false));
                }
            }
        } finally {
            removeTemporaryProject(project);
        }
        result = cleanOutput(result, project);
        boolean ok = result.exitCode() == 0;
        save(workspace, new Result(last.attempts + 1, ok ? 0 : last.failures + 1, ok, ok || last.achieved,
            LocalDate.now().toString(), fingerprint(files), result.output()));
        return result;
    }

    private CommandResult checkJava(Path project) throws IOException {
        var tools = new JavaToolkit(new ProcessRunner(Duration.ofSeconds(18)));
        Path classes = project.resolve("classes");
        var compilation = tools.compile(List.of(project.resolve("src")), classes, tools.toolingClasspath());
        if (!compilation.success()) {
            String note = "";
            // Le code du stagiaire compile seul : seul le test d’origine, qui lit les variables partagées, échoue.
            if (ReferenceTests.updated(id, compilation.stderr()) && tools.compile(List.of(project.resolve(JAVA)),
                    project.resolve("stagiaire"), tools.toolingClasspath()).success()) {
                note = ReferenceTests.updateNote(id);
            }
            return CommandResult.error(ReferenceTests.interrupted(note, compilation.stderr()));
        }
        ProcessResult run;
        try {
            run = tools.runJUnit(project, classes + File.pathSeparator + tools.toolingClasspath(),
                List.of("fr.piscine.releve.EpreuveTest"), true);
        } catch (JavaToolkit.StoppedBeforeVerdictException e) {
            return EarlyCheck.stopped(e);
        }
        if (run.timedOut()) return CommandResult.error("Le délai est dépassé. Revoyez la condition d’arrêt de la boucle.");
        return run.success() ? CommandResult.ok(run.stdout())
            : CommandResult.error(run.stdout() + "Comparez le premier cas en échec au sujet.\n");
    }
}
