package piscine.moulinette.console.ateliers;

import piscine.moulinette.runner.ProcessResult;
import piscine.moulinette.runner.ProcessRunner;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.zip.ZipInputStream;

/** Le ZIP préparé est autonome. En développement, on utilise le Maven Wrapper du dépôt. */
public final class MavenTool {
    private final Path content;
    private Path tools;

    public MavenTool(Path content) { this.content = content; }

    public static String java() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    public ProcessResult run(Path workspace, Path project, boolean packageJar) throws IOException {
        return run(workspace, project, packageJar, null);
    }

    /** Le jeu est un seul projet Maven, vérifié jusqu’à la mission demandée. */
    public ProcessResult run(Path workspace, Path project, boolean packageJar, String tests) throws IOException {
        var cmd = new ArrayList<>(List.of(java(), "--enable-native-access=ALL-UNNAMED", "-Dfile.encoding=UTF-8",
            "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"));
        Path archive = content.resolve("outils.zip");
        boolean offline = Files.isRegularFile(archive);
        if (offline) {
            if (tools == null) tools = extract(archive, workspace.resolve(".piscine"));
            Path maven = tools.resolve("maven");
            cmd.addAll(List.of("-Dmaven.multiModuleProjectDirectory=" + project, "-Dmaven.home=" + maven,
                "-Dclassworlds.conf=" + maven.resolve("bin/m2.conf"), "-cp", maven.resolve("boot") + java.io.File.separator + "*",
                "org.codehaus.plexus.classworlds.launcher.Launcher", "-o",
                "-s", maven.resolve("conf/settings.xml").toString(),
                "-Dmaven.repo.local=" + tools.resolve("repository")));
        } else {
            Path wrapper = content.resolve(".mvn/wrapper/maven-wrapper.jar");
            if (!Files.isRegularFile(wrapper)) {
                throw new IOException("Outils Maven absents. Utilisez la version complète de Piscine Java "
                    + "ou exécutez mvn test dans " + project + ".");
            }
            cmd.addAll(List.of("-Dmaven.multiModuleProjectDirectory=" + content, "-cp", wrapper.toString(),
                "org.apache.maven.wrapper.MavenWrapperMain"));
        }
        cmd.addAll(List.of("-B", "-ntp", "-DfailIfNoTests=true", "-f", project.resolve("pom.xml").toString(),
            "clean"));
        if (tests != null) cmd.add("-Dtest=" + tests);
        if (packageJar) cmd.addAll(List.of("-DskipTests", "package"));
        else cmd.add("test");
        return new ProcessRunner(Duration.ofSeconds(offline ? 90 : 300)).run(project, cmd);
    }

    /** Base éphémère pour explorer la requête SQL de l’étape 7 sans démarrer Spring. */
    Path h2Driver(Path workspace) throws IOException {
        Path archive = content.resolve("outils.zip");
        Path repository;
        if (Files.isRegularFile(archive)) {
            if (tools == null) tools = extract(archive, workspace.resolve(".piscine"));
            repository = tools.resolve("repository");
        } else {
            repository = Path.of(System.getProperty("maven.repo.local",
                Path.of(System.getProperty("user.home"), ".m2", "repository").toString()));
        }
        Path drivers = repository.resolve("com/h2database/h2");
        if (Files.isDirectory(drivers)) {
            try (var jars = Files.walk(drivers, 2)) {
                var match = jars.filter(f -> f.getFileName().toString().matches("h2-\\d+\\.\\d+\\.\\d+\\.jar"))
                    .filter(Files::isRegularFile).max(Path::compareTo);
                if (match.isPresent()) return match.get();
            }
        }
        throw new IOException("Pilote H2 absent. Reprenez les tests SQL avec la version complète de la Piscine.");
    }

    // Un cache par version de l'archive, sans toucher à ~/.m2 ni aux anciens espaces de travail.
    private static Path extract(Path archive, Path local) throws IOException {
        MessageDigest sha;
        try {
            sha = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
        try (var input = new DigestInputStream(Files.newInputStream(archive), sha)) {
            input.transferTo(OutputStream.nullOutputStream());
        }
        Path dest = local.resolve("mvn-" + HexFormat.of().formatHex(sha.digest(), 0, 6));
        Path ready = dest.resolve(".pret");
        if (Files.isRegularFile(ready)) return dest;
        Files.createDirectories(dest);
        try (var zip = new ZipInputStream(Files.newInputStream(archive))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                Path target = dest.resolve(entry.getName()).normalize();
                if (!target.startsWith(dest)) throw new IOException("Archive d’outils invalide.");
                if (entry.isDirectory()) continue;
                Files.createDirectories(target.getParent());
                Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.writeString(ready, "ok");
        return dest;
    }
}
