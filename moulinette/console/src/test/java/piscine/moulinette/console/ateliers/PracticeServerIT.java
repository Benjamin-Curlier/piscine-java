package piscine.moulinette.console.ateliers;

import com.google.gson.Gson;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Un faux serveur remplace Spring. Le port est libre et choisi par le test, jamais 8080. */
@Tag("tools")
@DisplayName("PracticeServer — serveur resté ouvert après une fermeture forcée")
class PracticeServerIT {
    private static final Gson JSON = new Gson();
    @TempDir Path workspace;
    private Path project;
    private Path jar;
    private int port;
    private final List<Process> others = new ArrayList<>();
    private final List<PracticeServer> sessions = new ArrayList<>();

    @BeforeEach
    void serveur() throws IOException {
        project = Files.createDirectories(workspace.resolve("ateliers/08-api/target")).getParent();
        jar = project.resolve("target/api.jar");
        var manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, FakeServer.class.getName());
        try (var out = new JarOutputStream(Files.newOutputStream(jar), manifest);
             var classe = FakeServer.class.getResourceAsStream("FakeServer.class")) {
            out.putNextEntry(new JarEntry(FakeServer.class.getName().replace('.', '/') + ".class"));
            classe.transferTo(out);
            out.closeEntry();
        }
        try (var socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
    }

    @AfterEach
    void arret() throws Exception {
        for (PracticeServer session : sessions) session.stop(workspace);
        for (Process other : others) other.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
    }

    @Test
    @DisplayName("une nouvelle session arrête le serveur noté par la précédente, puis démarre le sien")
    void demarrageApresFermetureForcee() throws Exception {
        var previous = session();
        assertThat(previous.start(workspace, project, "atelier-8").output()).startsWith("Serveur prêt sur http://127.0.0.1:" + port);
        ProcessHandle left = ProcessHandle.of(trace().pid()).orElseThrow();

        // L’application a été fermée de force : la nouvelle session ne connaît pas ce processus.
        var current = session();
        assertThat(current.running()).isFalse();
        var result = current.start(workspace, project, "atelier-9");

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).isEqualTo(PracticeServer.PREVIOUS
            + "Serveur prêt sur http://127.0.0.1:" + port + "/ — arrêt avec atelier arreter.\n");
        assertThat(left.onExit().get(10, TimeUnit.SECONDS).isAlive()).isFalse();
        assertThat(current.lesson()).isEqualTo("atelier-9");
        assertThat(trace().pid()).isNotEqualTo(left.pid());

        assertThat(current.stop(workspace).output()).isEqualTo("Serveur d’exercice arrêté.\n");
        assertThat(PracticeServer.traceFile(workspace)).doesNotExist();
        assertThat(free()).isTrue();
    }

    @Test
    @DisplayName("arreter suffit à fermer le serveur d’une session précédente")
    void arretApresFermetureForcee() throws Exception {
        assertThat(session().start(workspace, project, "luciole-8").exitCode()).isZero();
        ProcessHandle left = ProcessHandle.of(trace().pid()).orElseThrow();

        var result = new PracticeServer(port).stop(workspace);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).isEqualTo(PracticeServer.PREVIOUS);
        assertThat(left.onExit().get(10, TimeUnit.SECONDS).isAlive()).isFalse();
        assertThat(PracticeServer.traceFile(workspace)).doesNotExist();
    }

    @Test
    @DisplayName("un autre programme sur le port n’est jamais arrêté, même si son numéro est noté")
    void autreProgramme() throws Exception {
        Process other = other(true);
        long start = other.info().startInstant().orElseThrow().toEpochMilli();
        // Numéro réattribué : même processus vivant, autre date de démarrage.
        writeTrace(new PracticeServer.Trace(other.pid(), start - 60_000, jar.toString(), "atelier-8"));

        var result = new PracticeServer(port).start(workspace, project, "atelier-8");

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("Le port " + port + " est occupé par un autre programme. Fermez-le puis réessayez.\n");
        assertThat(other.isAlive()).isTrue();
        assertThat(PracticeServer.traceFile(workspace)).doesNotExist();
    }

    @Test
    @DisplayName("la ligne de commande doit aussi correspondre quand le système la fournit")
    void autreCommande() throws Exception {
        Process other = other(false);
        assumeTrue(other.info().commandLine().isPresent(), "ligne de commande indisponible sur ce système");
        long start = other.info().startInstant().orElseThrow().toEpochMilli();
        writeTrace(new PracticeServer.Trace(other.pid(), start, workspace.resolve("autre.jar").toString(), "atelier-8"));

        assertThat(new PracticeServer(port).stop(workspace).output()).isEqualTo("Serveur d’exercice arrêté.\n");
        assertThat(other.isAlive()).isTrue();

        writeTrace(new PracticeServer.Trace(other.pid(), start, jar.toString(), "atelier-8"));
        assertThat(PracticeServer.same(ProcessHandle.of(other.pid()).orElseThrow(), trace())).isTrue();
    }

    @Test
    @DisplayName("une note laissée par un processus terminé est simplement effacée")
    void processusTermine() throws Exception {
        Process ended = new ProcessBuilder(MavenTool.java(), "-version").start();
        ended.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
        ended.waitFor(10, TimeUnit.SECONDS);
        writeTrace(new PracticeServer.Trace(ended.pid(), 1, jar.toString(), "atelier-8"));

        var result = new PracticeServer(port).stop(workspace);

        assertThat(result.output()).isEqualTo("Serveur d’exercice arrêté.\n");
        assertThat(PracticeServer.traceFile(workspace)).doesNotExist();
    }

    private PracticeServer session() {
        var server = new PracticeServer(port);
        sessions.add(server);
        return server;
    }

    /** Programme étranger à la session, lancé depuis le même JAR, sur le port ou sans port. */
    private Process other(boolean listen) throws Exception {
        var command = new ArrayList<>(List.of(MavenTool.java(), "-cp", jar.toString(), FakeServer.class.getName()));
        if (listen) command.add("--server.port=" + port);
        Process process = new ProcessBuilder(command).redirectErrorStream(true)
            .redirectOutput(workspace.resolve("autre.log").toFile()).start();
        others.add(process);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (listen && free() && System.nanoTime() < deadline) Thread.sleep(100);
        assertThat(process.isAlive()).isTrue();
        return process;
    }

    private boolean free() {
        try (var probe = new Socket()) {
            probe.connect(new InetSocketAddress("127.0.0.1", port), 300);
            return false;
        } catch (IOException e) {
            return true;
        }
    }

    private PracticeServer.Trace trace() throws IOException {
        return JSON.fromJson(Files.readString(PracticeServer.traceFile(workspace)), PracticeServer.Trace.class);
    }

    private void writeTrace(PracticeServer.Trace trace) throws IOException {
        Files.createDirectories(PracticeServer.traceFile(workspace).getParent());
        Files.writeString(PracticeServer.traceFile(workspace), JSON.toJson(trace));
    }
}
