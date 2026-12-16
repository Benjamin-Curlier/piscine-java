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
            try (var existing = Files.list(repoRoot)) {
                if (existing.findAny().isPresent()) {
                    throw new IllegalStateException("Le dossier " + repoRoot
                        + " contient déjà des fichiers. Choisissez un dossier vide pour le nouvel espace.");
                }
            }
            var cat = ExerciseCatalog.scan(req.piscineRepo().resolve("exercises"));
            if (cat.sousGroupes().isEmpty()) throw new IllegalStateException("Catalogue d’exercices vide.");
            Files.createDirectories(bareRoot);

            // remote bare (chemin en slashes pour git, cohérent multi-plateforme)
            String bareUrl = bareRoot.toString().replace('\\', '/');
            check(git.run(repoRoot, List.of("init", "--bare", bareUrl)), "bare init");

            check(git.run(repoRoot, List.of("init")), "repo init");
            check(git.run(repoRoot, List.of("config", "user.email", req.nom() + "@piscine.piscine")), "config email");
            check(git.run(repoRoot, List.of("config", "user.name", req.nom())), "config name");
            check(git.run(repoRoot, List.of("checkout", "-b", "main")), "checkout main");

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
            supplyWorkshops(repoRoot, cat.contentRoot());
            Files.writeString(repoRoot.resolve("README.md"),
                "# Piscine Java — workspace de " + req.nom() + "\n\n"
                + "Ouvrez `ateliers/01-demarrage/MesTaches.java` et lancez `atelier 1` dans Piscine Java.\n\n"
                + "Passez à `exercises/1.1.1-hello-world/sujet.md`. Modifiez le fichier Java du dossier "
                + "`starter` et enregistrez-le. Dans Piscine Java, vérifiez le groupe avec `submit 1.1`.\n\n"
                + "Pour avancer seul, ouvrez Mon guide dans la Piscine. Lumi propose une prochaine action. "
                + "Vous retrouverez vos épreuves dans `ateliers/autonomie`.\n\n"
                + "Les dossiers `tests` contiennent les exemples publics. En 6.1, écrivez vos propres tests "
                + "dans `starter/src/test/java`.\n");

            // .piscine/ contient le remote bare et les rapports : jamais versionné
            Files.writeString(repoRoot.resolve(".gitignore"), ".piscine/\ntarget/\n*.class\n.idea/\n*.iml\n.vscode/\ndonnees/\n*.mv.db\n*.trace.db\n");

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
            ignoreGeneratedFiles(root);
            supplyWorkshops(root, catalog.contentRoot());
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

    /** Les anciens espaces ne doivent pas envoyer les bases H2 et les sorties Maven dans les rendus. */
    private static void ignoreGeneratedFiles(Path root) throws IOException {
        Path info = root.resolve(".git/info");
        if (!Files.isDirectory(root.resolve(".git"))) return;
        var rules = List.of(".piscine/", "target/", "*.class", "donnees/", "*.mv.db", "*.trace.db");
        var already = new java.util.HashSet<String>();
        Path exclude = info.resolve("exclude");
        for (Path file : List.of(root.resolve(".gitignore"), exclude)) {
            if (Files.isRegularFile(file)) already.addAll(Files.readAllLines(file));
        }
        List<String> missing = rules.stream().filter(s -> !already.contains(s)).toList();
        if (missing.isEmpty()) return;
        Files.createDirectories(info);
        Files.writeString(exclude, "\n# Fichiers générés par Piscine Java\n" + String.join("\n", missing) + "\n",
            StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** Seuls les fichiers de départ et les tests publics entrent dans le dépôt de travail. */
    private static void supplyWorkshops(Path root, Path content) throws IOException {
        Path source = content.resolve("ateliers");
        if (!Files.isDirectory(source)) return;
        Path workshops = root.resolve("ateliers");
        Files.createDirectories(workshops);
        copyMissing(source.resolve("pom.xml"), workshops.resolve("pom.xml"));
        copyTree(source.resolve("client"), workshops.resolve("client"));
        try (Stream<Path> dirs = Files.list(source)) {
            for (Path dir : dirs.filter(Files::isDirectory).toList()) {
                if (!dir.getFileName().toString().matches("0[1-9]-[a-z]+")) continue;
                Path dest = workshops.resolve(dir.getFileName());
                Files.createDirectories(dest);
                for (String file : List.of("pom.xml", "sujet.md", "MesTaches.java", "essai.http")) {
                    copyMissing(dir.resolve(file), dest.resolve(file));
                }
                // Une mise à jour ne recrée pas une classe que l'apprenant a renommée.
                if (Files.notExists(dest.resolve("src"))) copyTree(dir.resolve("src"), dest.resolve("src"));
                Path project = dir.resolve("projet");
                if (Files.isDirectory(project)) {
                    Path target = Files.createDirectories(dest.resolve("projet"));
                    for (String file : List.of("sujet.md", "scenario.txt", "README.md")) {
                        copyMissing(project.resolve(file), target.resolve(file));
                    }
                    if (Files.notExists(target.resolve("src"))) copyTree(project.resolve("src"), target.resolve("src"));
                }
            }
        }
        Path game = source.resolve("luciole");
        if (Files.isDirectory(game)) {
            Path dest = workshops.resolve("luciole");
            Files.createDirectories(dest);
            for (String file : List.of("pom.xml", "README.md", "essai.http")) {
                copyMissing(game.resolve(file), dest.resolve(file));
            }
            if (Files.notExists(dest.resolve("src"))) copyTree(game.resolve("src"), dest.resolve("src"));
            for (int step = 1; step <= 9; step++) {
                Path brief = Path.of("missions", String.valueOf(step), "sujet.md");
                Files.createDirectories(dest.resolve(brief).getParent());
                copyMissing(game.resolve(brief), dest.resolve(brief));
            }
        }
        for (var mission : piscine.moulinette.console.ateliers.Mission.all()) {
            if (mission.game()) continue;
            Path dir = mission.folder(content);
            if (!Files.isDirectory(dir)) continue;
            Path dest = mission.folder(root);
            Files.createDirectories(dest);
            for (String file : List.of("pom.xml", "sujet.md")) copyMissing(dir.resolve(file), dest.resolve(file));
            if (Files.notExists(dest.resolve("src"))) copyTree(dir.resolve("src"), dest.resolve("src"));
        }
        for (var assessment : piscine.moulinette.console.ateliers.Assessment.all()) {
            if (assessment.menu()) continue; // Le menu existe déjà dans l’atelier 6.
            Path dir = assessment.folder(content);
            if (!Files.isDirectory(dir)) continue;
            Path dest = assessment.folder(root);
            Files.createDirectories(dest);
            copyMissing(dir.resolve("sujet.md"), dest.resolve("sujet.md"));
            if (Files.notExists(dest.resolve("src"))) copyTree(dir.resolve("src"), dest.resolve("src"));
        }
        Path project = content.resolve("exercises/projets-binome/projet-2-persistance/sujet.md");
        copyMissing(project, workshops.resolve("projet-2.md"));
    }

    private static void copyMissing(Path src, Path target) throws IOException {
        if (Files.isRegularFile(src) && Files.notExists(target)) Files.copy(src, target);
    }

    private static void copyPublicFiles(Path src, Path target) throws IOException {
        Path subject = src.resolve("sujet.md");
        Path dest = target.resolve("sujet.md");
        copyMissing(subject, dest);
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
