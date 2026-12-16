package piscine.moulinette.console.workspace;

import piscine.moulinette.console.ConsoleException;
import piscine.moulinette.console.git.GitClient;
import piscine.moulinette.console.git.GitResult;
import piscine.moulinette.console.git.ProcessGitClient;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

public final class LocalWorkspaceInitializer implements WorkspaceInitializer {

    /** Seul fichier copié dans {@code ateliers} depuis un autre dossier du contenu. */
    private static final String PROJECT_2 = "ateliers/projet-2.md";
    private static final String PROJECT_2_BRIEF = "exercises/projets-binome/projet-2-persistance/sujet.md";

    private final GitClient git;

    public LocalWorkspaceInitializer(GitClient git) { this.git = git; }

    /**
     * Construit l'espace dans un dossier temporaire voisin, puis le met en place. Après un échec,
     * la destination est telle qu'avant : une nouvelle tentative repart de zéro.
     */
    @Override
    public Workspace init(InitRequest req) {
        Path root = req.dest().toAbsolutePath().normalize();
        refuseExistingContent(root);
        Path exercises = req.piscineRepo().resolve("exercises");
        if (!Files.isDirectory(exercises)) {
            throw new ConsoleException("Catalogue d’exercices introuvable : " + exercises.toAbsolutePath().normalize()
                + ". Vérifiez --piscine-repo.");
        }
        var cat = ExerciseCatalog.scan(exercises);
        if (cat.sousGroupes().isEmpty()) throw new ConsoleException("Catalogue d’exercices vide : " + exercises);
        Path staging = null;
        try {
            staging = createStaging(root);
            build(staging, root, req, cat);
            install(staging, root);
            return new Workspace(root, root.resolve(".piscine/remote.git"), root);
        } catch (IOException | RuntimeException e) {
            if (staging != null) deleteQuietly(staging);
            String cause = e instanceof ConsoleException ? e.getMessage() : e.toString();
            throw new ConsoleException("Initialisation de " + root + " impossible : " + cause
                + "\nLe dossier est resté tel quel. Corrigez la cause, puis relancez l’initialisation.", e);
        }
    }

    private static void refuseExistingContent(Path root) {
        if (Files.notExists(root, LinkOption.NOFOLLOW_LINKS)) return;
        if (!Files.isDirectory(root)) {
            throw new ConsoleException(root + " existe déjà et n’est pas un dossier. "
                + "Choisissez un dossier vide pour le nouvel espace.");
        }
        try (var existing = Files.list(root)) {
            if (existing.findAny().isPresent()) {
                throw new ConsoleException("Le dossier " + root
                    + " contient déjà des fichiers. Choisissez un dossier vide pour le nouvel espace.");
            }
        } catch (IOException e) {
            throw new ConsoleException("Lecture impossible de " + root + " : " + e.getMessage(), e);
        }
    }

    /** Dossier caché voisin, sur le même disque, avec les permissions habituelles d'un dossier. */
    private static Path createStaging(Path root) throws IOException {
        // Préparé à côté de la vraie destination : si root est un lien vers un autre disque, les déplacements
        // de install() restent sur le même volume. Un lien vers la racine d’un disque garde le parent du lien.
        Path anchor = Files.isDirectory(root) ? root.toRealPath() : root;
        Path parent = Files.createDirectories(anchor.getParent() != null ? anchor.getParent() : root.getParent());
        for (int attempt = 1; ; attempt++) {
            String name = "." + root.getFileName() + ".init-" + ThreadLocalRandom.current().nextInt(1_000_000);
            try {
                return Files.createDirectory(parent.resolve(name));
            } catch (FileAlreadyExistsException e) {
                if (attempt == 10) throw e;
            }
        }
    }

    /** Remplit {@code repoRoot} ; l'origine pointe déjà vers l'emplacement final {@code root}. */
    private void build(Path repoRoot, Path root, InitRequest req, ExerciseCatalog cat) throws IOException {
        Path bareRoot = Files.createDirectories(repoRoot.resolve(".piscine/remote.git"));
        // remote bare (chemin en slashes pour git, cohérent multi-plateforme)
        check(git.run(repoRoot, List.of("init", "--bare", bareRoot.toString().replace('\\', '/'))), "bare init");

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
        String bareUrl = root.resolve(".piscine/remote.git").toString().replace('\\', '/');
        check(git.run(repoRoot, List.of("remote", "add", "origin", bareUrl)), "remote add");
    }

    /**
     * Une destination absente apparaît d'un seul renommage, complète. Un dossier vide existant
     * (parfois le dossier courant de l'utilisateur) est conservé : le contenu y est déplacé,
     * {@code .piscine} en dernier, et retiré si un déplacement échoue.
     */
    private static void install(Path staging, Path root) throws IOException {
        if (Files.notExists(root, LinkOption.NOFOLLOW_LINKS)) {
            move(staging, root);
            return;
        }
        refuseExistingContent(root);
        List<Path> entries;
        try (Stream<Path> list = Files.list(staging)) {
            entries = list.sorted(Comparator.comparing((Path p) -> p.getFileName().toString().equals(".piscine")))
                .toList();
        }
        List<Path> moved = new ArrayList<>();
        try {
            for (Path entry : entries) {
                Path target = root.resolve(entry.getFileName().toString());
                move(entry, target);
                moved.add(target);
            }
        } catch (IOException e) {
            moved.reversed().forEach(LocalWorkspaceInitializer::deleteQuietly);
            throw e;
        }
        deleteQuietly(staging);
    }

    /** Sous Windows, un antivirus peut garder quelques instants un fichier neuf ouvert. */
    private static void move(Path source, Path target) throws IOException {
        for (int attempt = 1; ; attempt++) {
            try {
                Files.move(source, target);
                return;
            } catch (AccessDeniedException e) {
                if (attempt == 10) throw e;
                try {
                    Thread.sleep(200);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    private static void deleteQuietly(Path path) {
        if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) return;
        try (Stream<Path> walk = Files.walk(path)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                // Git crée ses objets en lecture seule ; Windows refuse alors de les supprimer.
                p.toFile().setWritable(true);
                Files.deleteIfExists(p);
            }
        } catch (IOException | UncheckedIOException ignored) {
            // Suppression au mieux : l'erreur rapportée reste celle qui a interrompu l'initialisation.
        }
    }

    /** Comme {@link #supplyPublicFiles(Path, ExerciseCatalog, GitClient)} avec le Git du poste. */
    public static List<String> supplyPublicFiles(Path root, ExerciseCatalog catalog) {
        return supplyPublicFiles(root, catalog, new ProcessGitClient());
    }

    /**
     * Complète les espaces RC1, y compris si un sujet a déjà été annoté par le stagiaire, puis remplace les
     * fichiers d’origine des ateliers restés intacts par leur version corrigée ({@link PreviousVersions}).
     * Les fichiers remplacés sont enregistrés à part ({@link PreviousVersions#record}) : ils n’entrent pas
     * dans le rendu suivant du stagiaire. Si Git ne peut pas créer ce commit, il est retenté au démarrage
     * suivant avec ceux de ces fichiers qui n’ont pas changé entre-temps. Un dossier sans dépôt Git
     * (initialisation interrompue par une ancienne version) reste intact.
     *
     * @return fichiers d’origine remplacés, relatifs à l’espace de travail
     */
    public static List<String> supplyPublicFiles(Path root, ExerciseCatalog catalog, GitClient git) {
        if (!Files.isDirectory(root.resolve(".piscine/remote.git")) || !Files.isDirectory(root.resolve(".git"))) {
            return List.of();
        }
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
            throw new UncheckedIOException("Impossible de compléter les sujets et les tests publics", e);
        }
        List<String> refreshed = PreviousVersions.refresh(root, catalog.contentRoot());
        // Un commit empêché au démarrage précédent (Git occupé, tête détachée) est retenté avec ces fichiers.
        var commit = new TreeSet<String>(PreviousVersions.pending(root, catalog.contentRoot()));
        commit.addAll(refreshed);
        List<String> paths = List.copyOf(commit);
        PreviousVersions.remember(root, paths.isEmpty() || PreviousVersions.record(root, paths, git) ? List.of() : paths);
        return refreshed;
    }

    /** Chemin dans le contenu du fichier copié à {@code workspacePath} dans l’espace de travail. */
    static String contentPath(String workspacePath) {
        return workspacePath.equals(PROJECT_2) ? PROJECT_2_BRIEF : workspacePath;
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

    /**
     * Seuls les fichiers de départ et les tests publics entrent dans le dépôt de travail.
     * {@code scripts/anciennes-versions.py} reprend ces règles : modifiez les deux ensemble.
     */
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
                supplySources(dir.resolve("src"), dest.resolve("src"));
                Path project = dir.resolve("projet");
                if (Files.isDirectory(project)) {
                    Path target = Files.createDirectories(dest.resolve("projet"));
                    for (String file : List.of("sujet.md", "scenario.txt", "README.md")) {
                        copyMissing(project.resolve(file), target.resolve(file));
                    }
                    supplySources(project.resolve("src"), target.resolve("src"));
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
            supplySources(game.resolve("src"), dest.resolve("src"));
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
            supplySources(dir.resolve("src"), dest.resolve("src"));
        }
        for (var assessment : piscine.moulinette.console.ateliers.Assessment.all()) {
            if (assessment.menu()) continue; // Le menu existe déjà dans l’atelier 6.
            Path dir = assessment.folder(content);
            if (!Files.isDirectory(dir)) continue;
            Path dest = assessment.folder(root);
            Files.createDirectories(dest);
            copyMissing(dir.resolve("sujet.md"), dest.resolve("sujet.md"));
            supplySources(dir.resolve("src"), dest.resolve("src"));
        }
        copyMissing(content.resolve(PROJECT_2_BRIEF), root.resolve(PROJECT_2));
    }

    /**
     * Copie les sources de départ dans un dossier {@code src} qui ne contient encore aucun fichier
     * {@code .java} : absent, ou recréé vide quand l’interface ouvre un dossier manquant. Dès que
     * l’apprenant a un fichier Java, rien n’est ajouté. Les fichiers présents ne sont jamais remplacés.
     */
    private static void supplySources(Path src, Path dest) throws IOException {
        if (Files.isDirectory(dest)) {
            // Un dossier src lié ailleurs est parcouru à sa vraie place : Files.walk ne suit pas le lien de départ.
            try (Stream<Path> files = Files.walk(dest.toRealPath())) {
                if (files.anyMatch(f -> f.getFileName().toString().endsWith(".java") && Files.isRegularFile(f))) return;
            }
        } else if (Files.exists(dest)) {
            return;
        }
        copyTree(src, dest);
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
            throw new ConsoleException("git " + label + " : exit=" + r.exitCode() + "\n" + r.stderr().strip());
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
