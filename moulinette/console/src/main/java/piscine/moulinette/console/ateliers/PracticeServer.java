package piscine.moulinette.console.ateliers;

import piscine.moulinette.console.commands.CommandResult;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.TimeUnit;

/** Un seul serveur d’entraînement à la fois. Seul le processus démarré ici peut être arrêté. */
public final class PracticeServer {
    private static final InetSocketAddress ADDRESS = new InetSocketAddress("127.0.0.1", 8080);
    private volatile Process process;
    private volatile String lesson;

    public String lesson() { return running() ? lesson : ""; }

    public boolean running() {
        Process active = process;
        return active != null && active.isAlive();
    }

    public synchronized CommandResult start(Path project, String lessonId) throws IOException, InterruptedException {
        if (running()) return CommandResult.error("Un atelier tourne déjà. Tapez atelier arreter.\n");
        return launch(project, lessonId, applicationJar(project));
    }

    /** Le compilateur travaille dans un dossier temporaire. Seuls le JAR et les données de l’essai restent. */
    synchronized CommandResult startFinal(Path project, Path build) throws IOException, InterruptedException {
        if (running()) return CommandResult.error("Un atelier tourne déjà. Tapez atelier arreter.\n");
        Path target = Files.createDirectories(project.resolve("target"));
        if (!target.toRealPath().startsWith(project.toRealPath())) {
            throw new IOException("Vérifiez le dossier target du projet final.");
        }
        Path jar = target.resolve("piscine-releve.jar");
        Files.copy(applicationJar(build), jar, StandardCopyOption.REPLACE_EXISTING);
        return launch(project, "projet-final", jar);
    }

    private static Path applicationJar(Path project) throws IOException {
        try (var files = Files.list(project.resolve("target"))) {
            return files.filter(path -> path.toString().endsWith(".jar")).findFirst()
                .orElseThrow(() -> new IOException("Application introuvable dans target/"));
        }
    }

    private CommandResult launch(Path project, String lessonId, Path jar) throws IOException, InterruptedException {
        try (ServerSocket socket = new ServerSocket()) {
            socket.bind(ADDRESS);
        } catch (IOException e) {
            return CommandResult.error("Le port 8080 est occupé. Fermez le serveur précédent et réessayez.\n");
        }
        Path log = project.resolve("target/serveur.log");
        var command = new java.util.ArrayList<>(java.util.List.of(MavenTool.java(), "-jar", jar.toString(),
            "--server.address=127.0.0.1", "--server.port=8080"));
        if ("luciole-8".equals(lessonId)) command.add("--spring.datasource.url=jdbc:h2:mem:escale8");
        lesson = lessonId;
        process = new ProcessBuilder(command)
            .directory(project.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        Process started = process;
        Thread shutdown = new Thread(() -> {
            if (started.isAlive()) started.destroy();
        }, "arret-atelier");
        Runtime.getRuntime().addShutdownHook(shutdown);
        process.onExit().thenRun(() -> {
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
                    probe.connect(ADDRESS, 300);
                    String query = switch (lessonId) {
                        case "luciole-8" -> "?mode=memoire";
                        case "projet-final" -> "?projet=final";
                        default -> "";
                    };
                    return CommandResult.ok("Serveur prêt sur http://127.0.0.1:8080/" + query
                        + " — arrêt avec atelier arreter.\n");
                } catch (IOException notReady) {
                    Thread.sleep(250);
                }
            }
        } catch (InterruptedException interrupted) {
            process.destroyForcibly();
            throw interrupted;
        }
        stop();
        return CommandResult.error("Le serveur n’a pas démarré. Consultez " + log + ".\n");
    }

    public synchronized CommandResult stop() throws InterruptedException {
        if (running()) {
            process.destroy();
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
            }
        }
        return CommandResult.ok("Serveur d’exercice arrêté.\n");
    }
}
