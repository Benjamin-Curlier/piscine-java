package piscine.moulinette.console.workspace;

import piscine.moulinette.console.git.GitClient;
import piscine.moulinette.console.git.GitResult;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Stream;

public final class LocalWorkspaceInitializer implements WorkspaceInitializer {

    private final GitClient git;

    public LocalWorkspaceInitializer(GitClient git) { this.git = git; }

    @Override
    public Workspace init(InitRequest req) {
        try {
            Path root = req.dest().toAbsolutePath().normalize();
            Path repoRoot = root;
            Path bareRoot = root.resolve(".piscine/remote.git");
            Files.createDirectories(repoRoot);
            Files.createDirectories(bareRoot);

            // remote bare (chemin en slashes pour git, cohérent multi-plateforme)
            String bareUrl = bareRoot.toString().replace('\\', '/');
            check(git.run(repoRoot, List.of("init", "--bare", bareUrl)), "bare init");

            check(git.run(repoRoot, List.of("init")), "repo init");
            check(git.run(repoRoot, List.of("config", "user.email", req.nom() + "@piscine.piscine")), "config email");
            check(git.run(repoRoot, List.of("config", "user.name", req.nom())), "config name");
            check(git.run(repoRoot, List.of("checkout", "-b", "main")), "checkout main");

            ExerciseCatalog cat = ExerciseCatalog.scan(req.piscineRepo().resolve("exercises"));
            Path exosDest = repoRoot.resolve("exercises");
            Files.createDirectories(exosDest);
            for (SousGroupe sg : cat.sousGroupes()) {
                for (ExerciseEntry e : sg.exercices()) {
                    Path target = exosDest.resolve(e.exerciseDir().getFileName());
                    copyTree(e.exerciseDir().resolve("starter"), target.resolve("starter"));
                    Files.copy(e.exerciseDir().resolve("metadata.yml"), target.resolve("metadata.yml"));
                    copyPublicFiles(e.exerciseDir(), target);
                }
            }
            Files.writeString(repoRoot.resolve("README.md"),
                "# Piscine Java — workspace de " + req.nom() + "\n\n"
                + "Commencez par `exercises/1.1.1-hello-world/sujet.md`. Modifiez le fichier Java du dossier "
                + "`starter` et enregistrez-le. Dans Piscine Java, vérifiez le groupe avec `submit 1.1`.\n\n"
                + "Les dossiers `tests` contiennent les exemples publics. En 6.1, écrivez vos propres tests "
                + "dans `starter/src/test/java`.\n");

            // .piscine/ contient le remote bare et les rapports : jamais versionné
            Files.writeString(repoRoot.resolve(".gitignore"), ".piscine/\ntarget/\n*.class\n.idea/\n*.iml\n.vscode/\n");

            check(git.run(repoRoot, List.of("add", ".")), "add");
            check(git.run(repoRoot, List.of("commit", "-m", "piscine: setup")), "commit initial");
            check(git.run(repoRoot, List.of("remote", "add", "origin", bareUrl)), "remote add");

            return new Workspace(root, bareRoot, repoRoot);
        } catch (IOException ioe) {
            throw new IllegalStateException("init workspace échoué", ioe);
        }
    }

    /** Complète les espaces RC1, y compris si un sujet a déjà été annoté par le stagiaire. */
    public static void supplyPublicFiles(Path root, ExerciseCatalog catalog) {
        if (!Files.isDirectory(root.resolve(".piscine/remote.git"))) return;
        try {
            for (SousGroupe group : catalog.sousGroupes()) {
                for (ExerciseEntry entry : group.exercices()) {
                    Path dest = root.resolve("exercises").resolve(entry.exerciseDir().getFileName());
                    if (Files.isDirectory(dest.resolve("starter"))) copyPublicFiles(entry.exerciseDir(), dest);
                }
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException("Impossible de compléter les sujets et les tests publics", e);
        }
    }

    private static void copyPublicFiles(Path src, Path target) throws IOException {
        Path subject = src.resolve("sujet.md");
        Path dest = target.resolve("sujet.md");
        if (Files.isRegularFile(subject) && Files.notExists(dest)) Files.copy(subject, dest);
        copyTree(src.resolve("tests/src/test"), target.resolve("tests/src/test"));
    }

    private static void check(GitResult r, String label) {
        if (!r.ok()) {
            throw new IllegalStateException("git " + label + " : exit=" + r.exitCode() + "\n" + r.stderr());
        }
    }

    private static void copyTree(Path src, Path dst) throws IOException {
        if (!Files.exists(src)) return;
        try (Stream<Path> walk = Files.walk(src)) {
            for (Path p : walk.toList()) {
                Path rel = src.relativize(p);
                Path target = dst.resolve(rel);
                if (rel.startsWith("target") || rel.startsWith(".piscine")) continue;
                if (Files.isDirectory(p)) Files.createDirectories(target);
                else {
                    Files.createDirectories(target.getParent());
                    if (Files.notExists(target)) Files.copy(p, target);
                }
            }
        }
    }
}
