package piscine.moulinette.console.ateliers;

import piscine.moulinette.console.commands.CommandResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;

/**
 * Copie temporaire d’un projet Maven à vérifier : sources et tests du stagiaire, POM et tests d’origine de la
 * distribution. Les rapports et les classes produits par Maven restent hors de l’espace de travail.
 */
public final class ProjectCopy implements AutoCloseable {
    private static final Path TESTS = Path.of("src/test/java");
    private final Path temporary;
    private final Path workspace;
    private final Path project;
    private final ReferenceTests.Plan plan;

    private ProjectCopy(Path temporary, Path workspace, Path project, ReferenceTests.Plan plan) {
        this.temporary = temporary;
        this.workspace = workspace;
        this.project = project;
        this.plan = plan;
    }

    /** {@code learnerProject} se trouve dans {@code workspace}, au même chemin relatif que dans {@code content}. */
    public static ProjectCopy create(Path content, Path workspace, Path learnerProject) throws IOException {
        Path relative = workspace.relativize(learnerProject).normalize();
        Path reference = content.resolve(relative);
        if (relative.startsWith("..") || !Files.isRegularFile(reference.resolve("pom.xml"))) {
            throw new IOException("Projet de référence introuvable pour " + relative + ".");
        }
        Path temporary = Files.createTempDirectory("pj-verification-");
        try {
            Path copy = temporary.resolve(relative);
            // Les POM parents et le client HTTP voisin sont lus par Maven à partir du dossier ateliers.
            Path labs = content.resolve("ateliers");
            copyIfPresent(labs.resolve("pom.xml"), temporary.resolve("ateliers/pom.xml"));
            copyTree(labs.resolve("client"), temporary.resolve("ateliers/client"));
            Files.createDirectories(copy);
            Files.copy(reference.resolve("pom.xml"), copy.resolve("pom.xml"));
            copyTree(learnerProject.resolve("src"), copy.resolve("src"));
            restoreMissing(reference.resolve("src/test"), copy.resolve("src/test"));
            var plan = ReferenceTests.assemble(reference.resolve(TESTS), copy.resolve(TESTS), copy.resolve(TESTS),
                name -> true);
            return new ProjectCopy(temporary, workspace, copy, plan);
        } catch (IOException | RuntimeException e) {
            delete(temporary);
            throw e;
        }
    }

    public Path project() { return project; }
    public ReferenceTests.Plan plan() { return plan; }

    /** Les messages de Maven désignent les fichiers du stagiaire, pas la copie temporaire. */
    public CommandResult clean(CommandResult result) {
        String output = result.output();
        var paths = new java.util.LinkedHashSet<String>();
        try {
            paths.add(temporary.toRealPath().toString()); // macOS : /var est un lien vers /private/var.
        } catch (IOException ignored) {
            // Le dossier existe tant que la copie est ouverte.
        }
        paths.add(temporary.toString());
        for (String path : paths) {
            output = output.replace(path, workspace.toString())
                .replace(path.replace('\\', '/'), workspace.toString().replace('\\', '/'));
        }
        return new CommandResult(result.exitCode(), output, result.shouldExit());
    }

    @Override public void close() throws IOException {
        delete(temporary);
    }

    // Une ressource de test supprimée par erreur est reprise de la distribution, comme un test absent.
    private static void restoreMissing(Path reference, Path copy) throws IOException {
        if (!Files.isDirectory(reference)) return;
        try (var walk = Files.walk(reference)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                Path target = copy.resolve(reference.relativize(file).toString());
                if (Files.exists(target) || file.toString().endsWith(".java")) continue;
                Files.createDirectories(target.getParent());
                Files.copy(file, target);
            }
        }
    }

    private static void copyIfPresent(Path source, Path target) throws IOException {
        if (!Files.isRegularFile(source)) return;
        Files.createDirectories(target.getParent());
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
    }

    // Seuls les fichiers ordinaires sont copiés. Un lien symbolique n’entre pas dans la vérification.
    private static void copyTree(Path source, Path target) throws IOException {
        if (!Files.isDirectory(source)) return;
        try (var walk = Files.walk(source)) {
            for (Path file : walk.toList()) {
                Path relative = source.relativize(file);
                if (relative.startsWith("target")) continue;
                Path destination = target.resolve(relative.toString());
                if (Files.isDirectory(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                    Files.createDirectories(destination);
                } else if (Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                    Files.createDirectories(destination.getParent());
                    Files.copy(file, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static void delete(Path root) throws IOException {
        if (!Files.exists(root)) return;
        try (var walk = Files.walk(root)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }
}
