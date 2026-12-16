package piscine.moulinette.console.ateliers;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import piscine.moulinette.console.commands.CommandResult;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Un seul serveur d’entraînement à la fois. Le processus démarré est noté dans {@code .piscine} : après une
 * fermeture forcée de l’application, il peut encore être arrêté. Un autre programme n’est jamais arrêté.
 */
public final class PracticeServer {
    static final String PREVIOUS = "Le serveur resté ouvert après une fermeture de l’application a été arrêté.\n";
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    private static final Gson JSON = new Gson();
    private final InetSocketAddress address;
    private volatile Process process;
    private volatile String lesson;

    /** Le numéro du processus et sa date de démarrage l’identifient sans ambiguïté. */
    record Trace(long pid, long start, String jar, String lesson) {}

    public PracticeServer() { this(8080); }

    PracticeServer(int port) { address = new InetSocketAddress("127.0.0.1", port); }

    public String lesson() { return running() ? lesson : ""; }

    public boolean running() {
        Process active = process;
        return active != null && active.isAlive();
    }

    public synchronized CommandResult start(Path workspace, Path project, String lessonId)
            throws IOException, InterruptedException {
        if (running()) return CommandResult.error("Un atelier tourne déjà. Tapez atelier arreter.\n");
        return launch(workspace, project, lessonId, applicationJar(project));
    }

    /** Le compilateur travaille dans un dossier temporaire. Seuls le JAR et les données de l’essai restent. */
    synchronized CommandResult startFinal(Path workspace, Path project, Path build) throws IOException, InterruptedException {
        if (running()) return CommandResult.error("Un atelier tourne déjà. Tapez atelier arreter.\n");
        Path target = Files.createDirectories(project.resolve("target"));
        if (!target.toRealPath().startsWith(project.toRealPath())) {
            throw new IOException("Vérifiez le dossier target du projet final.");
        }
        Path jar = target.resolve("piscine-releve.jar");
        Files.copy(applicationJar(build), jar, StandardCopyOption.REPLACE_EXISTING);
        return launch(workspace, project, "projet-final", jar);
    }

    private static Path applicationJar(Path project) throws IOException {
        try (var files = Files.list(project.resolve("target"))) {
            return files.filter(path -> path.toString().endsWith(".jar")).findFirst()
                .orElseThrow(() -> new IOException("Application introuvable dans target/"));
        }
    }

    private boolean portFree() {
        try (ServerSocket socket = new ServerSocket()) {
            socket.bind(address);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private CommandResult launch(Path workspace, Path project, String lessonId, Path jar)
            throws IOException, InterruptedException {
        String note = "";
        if (!portFree()) {
            note = stopPrevious(workspace);
            if (note.isEmpty() || !portFree()) return CommandResult.error(busy(address.getPort()));
        }
        Path log = project.resolve("target/serveur.log");
        var command = new java.util.ArrayList<>(java.util.List.of(MavenTool.java(), "-jar", jar.toString(),
            "--server.address=127.0.0.1", "--server.port=" + address.getPort()));
        if ("luciole-8".equals(lessonId)) command.add("--spring.datasource.url=jdbc:h2:mem:escale8");
        lesson = lessonId;
        process = new ProcessBuilder(command)
            .directory(project.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        Process started = process;
        record(workspace, started, jar);
        Thread shutdown = new Thread(() -> {
            if (started.isAlive()) started.destroy();
        }, "arret-atelier");
        Runtime.getRuntime().addShutdownHook(shutdown);
        started.onExit().thenRun(() -> {
            forget(workspace, started.pid());
            try {
                Runtime.getRuntime().removeShutdownHook(shutdown);
            } catch (IllegalStateException ignored) {
                // La fermeture de l'application a déjà commencé.
            }
        });
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(45);
        try {
            while (running() && System.nanoTime() < deadline) {
                try (var probe = new Socket()) {
                    probe.connect(address, 300);
                    String query = switch (lessonId) {
                        case "luciole-8" -> "?mode=memoire";
                        case "projet-final" -> "?projet=final";
                        default -> "";
                    };
                    return CommandResult.ok(note + "Serveur prêt sur http://127.0.0.1:" + address.getPort() + "/"
                        + query + " — arrêt avec atelier arreter.\n");
                } catch (IOException notReady) {
                    Thread.sleep(250);
                }
            }
        } catch (InterruptedException interrupted) {
            process.destroyForcibly();
            throw interrupted;
        }
        stopActive();
        return CommandResult.error("Le serveur n’a pas démarré. Consultez " + log + ".\n");
    }

    public synchronized CommandResult stop(Path workspace) throws InterruptedException, IOException {
        if (running()) {
            stopActive();
            forget(workspace, process.pid());
            return CommandResult.ok("Serveur d’exercice arrêté.\n");
        }
        String note = stopPrevious(workspace);
        return CommandResult.ok(note.isEmpty() ? "Serveur d’exercice arrêté.\n" : note);
    }

    private void stopActive() throws InterruptedException {
        if (running()) {
            process.destroy();
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
            }
        }
    }

    /**
     * Arrête le serveur noté par une session précédente si c’est bien le même processus : même numéro, même date
     * de démarrage et, si le système la fournit, même ligne de commande. À appeler avant une construction : sous
     * Windows, ce processus verrouille encore son JAR.
     *
     * @return un message pour le stagiaire, vide si aucun serveur n’a été arrêté
     * @throws IOException si le serveur précédent refuse de s’arrêter
     */
    public synchronized String stopPrevious(Path workspace) throws IOException, InterruptedException {
        Path file = traceFile(workspace);
        if (!Files.isRegularFile(file)) return "";
        Trace trace;
        try {
            trace = JSON.fromJson(Files.readString(file), Trace.class);
        } catch (JsonParseException | IOException unreadable) {
            trace = null;
        }
        Process active = process;
        if (trace != null && active != null && active.isAlive() && active.pid() == trace.pid()) return "";
        var previous = trace == null ? Optional.<ProcessHandle>empty() : ProcessHandle.of(trace.pid());
        if (previous.isPresent() && same(previous.get(), trace)) {
            ProcessHandle handle = previous.get();
            handle.descendants().forEach(ProcessHandle::destroy);
            handle.destroy();
            if (!ended(handle)) {
                handle.destroyForcibly();
                if (!ended(handle)) throw new IOException(stuck(handle.pid(), WINDOWS));
            }
            Files.deleteIfExists(file);
            return PREVIOUS;
        }
        // Processus terminé ou numéro réattribué à un autre programme : la note ne sert plus.
        Files.deleteIfExists(file);
        return "";
    }

    /**
     * Le serveur noté par la Piscine a déjà été arrêté : le port est tenu par un programme qu’elle ne connaît pas.
     * Il n’est jamais arrêté à la place du stagiaire.
     */
    static String busy(int port) {
        return "Le port " + port + " est déjà utilisé par un autre programme, par exemple une application lancée depuis "
            + "un autre éditeur ou une deuxième Piscine Java. Fermez ce programme, ou redémarrez l’ordinateur si vous "
            + "ne le trouvez pas, puis réessayez.\n";
    }

    /**
     * La vue Processus du Gestionnaire des tâches n’affiche pas les PID : la vue Détails les montre. Windows 10
     * ouvre parfois une vue réduite (« Plus de détails »), Windows 11 range Détails dans le menu de gauche.
     * La fin de tâche comme kill -9 répètent l’arrêt forcé déjà tenté (TerminateProcess, SIGKILL) : ils ne
     * réussissent que si le processus s’est débloqué entre-temps. Le redémarrage reste donc le recours sûr.
     */
    static String stuck(long pid, boolean windows) {
        return windows
            ? "Le serveur précédent ne s’arrête pas. Ouvrez le Gestionnaire des tâches (Ctrl+Maj+Échap), cliquez "
                + "sur Plus de détails s’il apparaît, ouvrez Détails, sélectionnez le processus java.exe dont le PID "
                + "est " + pid + ", puis cliquez sur Fin de tâche. Sinon, redémarrez l’ordinateur."
            : "Le serveur précédent ne s’arrête pas. Terminez le processus java dont le PID est " + pid
                + ", par exemple avec la commande kill -9 " + pid + ". Sinon, redémarrez l’ordinateur.";
    }

    static boolean same(ProcessHandle handle, Trace trace) {
        if (!handle.isAlive() || trace.start() <= 0 || trace.jar() == null) return false;
        var info = handle.info();
        Optional<Instant> start = info.startInstant();
        if (start.isEmpty() || start.get().toEpochMilli() != trace.start()) return false;
        // Windows ne fournit pas la ligne de commande : le numéro et la date suffisent alors.
        return info.commandLine().map(line -> line.contains(trace.jar())).orElse(true);
    }

    private static boolean ended(ProcessHandle handle) throws InterruptedException {
        try {
            handle.onExit().get(5, TimeUnit.SECONDS);
            return true;
        } catch (ExecutionException | TimeoutException e) {
            return !handle.isAlive();
        }
    }

    static Path traceFile(Path workspace) {
        return workspace.resolve(".piscine/serveur-exercice.json");
    }

    private void record(Path workspace, Process started, Path jar) throws IOException {
        long start = started.info().startInstant().map(Instant::toEpochMilli).orElse(0L);
        Path file = traceFile(workspace);
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), ".serveur-", ".tmp");
        try {
            Files.writeString(tmp, JSON.toJson(new Trace(started.pid(), start, jar.toString(), lesson)));
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static void forget(Path workspace, long pid) {
        Path file = traceFile(workspace);
        try {
            if (Files.isRegularFile(file) && JSON.fromJson(Files.readString(file), Trace.class).pid() == pid) {
                Files.deleteIfExists(file);
            }
        } catch (IOException | RuntimeException ignored) {
            // La note restera vérifiée au prochain démarrage.
        }
    }
}
