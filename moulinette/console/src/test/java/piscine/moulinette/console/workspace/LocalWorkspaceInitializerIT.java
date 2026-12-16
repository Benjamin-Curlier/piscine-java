package piscine.moulinette.console.workspace;

import piscine.moulinette.console.ConsoleException;
import piscine.moulinette.console.git.GitClient;
import piscine.moulinette.console.git.GitResult;
import piscine.moulinette.console.git.ProcessGitClient;
import piscine.moulinette.console.git.RefUpdate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("git")
class LocalWorkspaceInitializerIT {

    @Test
    void cree_repo_stagiaire_avec_bare_remote_et_starters(@TempDir Path tmp) throws IOException {
        Path piscine = tmp.resolve("piscine-java");
        Path exoDir = piscine.resolve("exercises/module-1-fondamentaux/1.1.1-hello-world");
        Files.createDirectories(exoDir.resolve("starter/src/main/java"));
        Files.writeString(exoDir.resolve("metadata.yml"), """
            slug: hello-world
            module: 1
            sous_groupe: "1.1"
            position: 1
            notions: []
            """);
        Files.writeString(exoDir.resolve("starter/src/main/java/Hello.java"), "class Hello{}");

        Files.writeString(exoDir.resolve("sujet.md"), "Sujet");
        for (String folder : java.util.List.of("tests", "tests-prives", "solution")) {
            Files.createDirectories(exoDir.resolve(folder + "/src/test/java"));
            Files.writeString(exoDir.resolve(folder + "/src/test/java/HelloTest.java"), folder);
        }
        Files.createDirectories(exoDir.resolve("starter/target"));
        Files.writeString(exoDir.resolve("starter/target/fichier"), "à exclure");
        Path menu = Files.createDirectories(piscine.resolve("ateliers/06-fichier/projet"));
        Files.writeString(menu.resolve("scenario.txt"), "lister");
        Files.writeString(menu.resolve("correction.md"), "réponse");
        Files.writeString(Files.createDirectories(menu.resolve("src")).resolve("Main.java"), "class Main {}");
        Path exam = Files.createDirectories(piscine.resolve("ateliers/autonomie/epreuve-1"));
        Files.writeString(exam.resolve("sujet.md"), "sujet");
        Files.writeString(exam.resolve("correction.md"), "aide");
        Files.writeString(Files.createDirectories(exam.resolve("solution")).resolve("Depart.java"), "corrigé");
        Files.writeString(Files.createDirectories(exam.resolve("src")).resolve("Depart.java"), "départ");
        Path dest = tmp.resolve("piscine-curlier");
        var init = new LocalWorkspaceInitializer(new ProcessGitClient());

        Workspace ws = init.init(new InitRequest("curlier", dest, piscine, "module-1-fondamentaux"));

        assertThat(ws.repoRoot()).isDirectory();
        assertThat(ws.bareRemote()).isDirectory();
        assertThat(ws.repoRoot().resolve(".git")).exists();
        assertThat(ws.repoRoot().resolve("exercises/1.1.1-hello-world/starter/src/main/java/Hello.java"))
            .exists();
        Path dir = dest.resolve("exercises/1.1.1-hello-world");
        Path test = dir.resolve("tests/src/test/java/HelloTest.java");
        assertThat(test).hasContent("tests");
        assertThat(dir.resolve("sujet.md")).hasContent("Sujet");
        for (String folder : java.util.List.of("tests-prives", "solution", "starter/target")) {
            assertThat(dir.resolve(folder)).doesNotExist();
        }
        Path copiedMenu = dest.resolve("ateliers/06-fichier/projet");
        assertThat(copiedMenu.resolve("scenario.txt")).hasContent("lister");
        assertThat(copiedMenu.resolve("src/Main.java")).isRegularFile();
        assertThat(copiedMenu.resolve("correction.md")).doesNotExist();
        Path copiedExam = dest.resolve("ateliers/autonomie/epreuve-1");
        assertThat(copiedExam.resolve("sujet.md")).hasContent("sujet");
        assertThat(copiedExam.resolve("src/Depart.java")).hasContent("départ");
        assertThat(copiedExam.resolve("correction.md")).doesNotExist();
        assertThat(copiedExam.resolve("solution")).doesNotExist();
        Files.writeString(copiedMenu.resolve("scenario.txt"), "mon scénario");
        Files.writeString(copiedExam.resolve("src/Depart.java"), "mon épreuve");
        var cat = ExerciseCatalog.scan(piscine.resolve("exercises"));
        Files.delete(test);
        Files.writeString(dir.resolve("sujet.md"), "notes");
        Files.writeString(dir.resolve("starter/src/main/java/Hello.java"), "travail");
        Files.writeString(dest.resolve(".gitignore"), ".piscine/\n# notes du stagiaire\n");
        LocalWorkspaceInitializer.supplyPublicFiles(dest, cat);
        Path exclude = dest.resolve(".git/info/exclude");
        String once = Files.readString(exclude);
        assertThat(once).contains("target/", "*.mv.db", "donnees/");
        assertThat(Files.readString(dest.resolve(".gitignore"))).isEqualTo(".piscine/\n# notes du stagiaire\n");
        assertThat(test).hasContent("tests");
        Files.writeString(test, "test annoté");
        LocalWorkspaceInitializer.supplyPublicFiles(dest, cat);
        assertThat(Files.readString(exclude)).isEqualTo(once);
        assertThat(copiedMenu.resolve("scenario.txt")).hasContent("mon scénario");
        assertThat(copiedExam.resolve("src/Depart.java")).hasContent("mon épreuve");
        assertThat(copiedMenu.resolve("correction.md")).doesNotExist();
        assertThat(test).hasContent("test annoté");
        assertThat(dir.resolve("sujet.md")).hasContent("notes");
        assertThat(dir.resolve("starter/src/main/java/Hello.java")).hasContent("travail");
        // remote origin = file:// vers le bare
        String config = Files.readString(ws.repoRoot().resolve(".git/config"));
        assertThat(config).contains(ws.bareRemote().toString().replace('\\', '/'));
    }

    @Test
    void conserve_les_fichiers_si_destination_non_vide(@TempDir Path existing) throws IOException {
        Path notes = Files.writeString(existing.resolve("README.md"), "travail personnel");
        var req = new InitRequest("dev", existing, existing.resolve("piscine-java"), "module-1-fondamentaux");
        // Erreur de l'utilisateur : Main l'affiche sans pile d'appels.
        assertThatThrownBy(() -> new LocalWorkspaceInitializer(new ProcessGitClient()).init(req))
            .isInstanceOf(ConsoleException.class).hasMessageContaining("dossier vide");
        assertThat(notes).hasContent("travail personnel");
        assertThat(existing.resolve(".git")).doesNotExist();
        assertThat(existing.resolve(".piscine")).doesNotExist();
    }

    @Test
    void un_git_introuvable_ne_laisse_rien_et_la_relance_reussit(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path dest = tmp.resolve("espaces/piscine-curlier");
        var req = new InitRequest("curlier", dest, piscine, "module-1-fondamentaux");
        System.setProperty("piscine.git", tmp.resolve("absent/git").toString());
        try {
            assertThatThrownBy(() -> new LocalWorkspaceInitializer(new ProcessGitClient()).init(req))
                .isInstanceOf(ConsoleException.class)
                .hasMessageContaining("git bare init")
                .hasMessageContaining("relancez l’initialisation");
        } finally {
            System.clearProperty("piscine.git");
        }
        assertThat(dest).doesNotExist();
        assertThat(tmp.resolve("espaces")).isEmptyDirectory();

        assertInitialise(new LocalWorkspaceInitializer(new ProcessGitClient()).init(req), dest);
    }

    @Test
    void un_echec_apres_la_copie_des_exercices_est_annule(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path dest = tmp.resolve("espaces/piscine-curlier");
        var req = new InitRequest("curlier", dest, piscine, "module-1-fondamentaux");

        assertThatThrownBy(() -> new LocalWorkspaceInitializer(gitEnPanneSur("commit")).init(req))
            .isInstanceOf(ConsoleException.class).hasMessageContaining("commit initial");
        assertThat(dest).doesNotExist();
        assertThat(tmp.resolve("espaces")).isEmptyDirectory();

        assertInitialise(new LocalWorkspaceInitializer(new ProcessGitClient()).init(req), dest);
    }

    @Test
    void un_dossier_vide_existant_est_conserve_meme_apres_un_echec(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path dest = Files.createDirectories(tmp.resolve("espaces/vide"));
        Object avant = Files.readAttributes(dest, BasicFileAttributes.class).fileKey();
        var req = new InitRequest("curlier", dest, piscine, "module-1-fondamentaux");

        assertThatThrownBy(() -> new LocalWorkspaceInitializer(gitEnPanneSur("remote")).init(req))
            .isInstanceOf(ConsoleException.class);
        assertThat(dest).isEmptyDirectory();
        assertThat(noms(tmp.resolve("espaces"))).containsExactly("vide");

        assertInitialise(new LocalWorkspaceInitializer(new ProcessGitClient()).init(req), dest);
        // Le dossier est rempli, pas remplacé : un terminal ouvert dedans voit l'espace.
        assertThat(Files.readAttributes(dest, BasicFileAttributes.class).fileKey()).isEqualTo(avant);
    }

    private static void assertInitialise(Workspace ws, Path dest) throws IOException {
        assertThat(ws.repoRoot()).isEqualTo(dest.toAbsolutePath().normalize());
        assertThat(dest.resolve(".piscine/remote.git/HEAD")).isRegularFile();
        assertThat(dest.resolve("exercises/1.1.1-hello-world/starter/src/main/java/Hello.java")).exists();
        var git = new ProcessGitClient();
        assertThat(git.run(dest, List.of("log", "--format=%s")).stdout()).contains("piscine: setup");
        assertThat(git.run(dest, List.of("status", "--porcelain")).stdout()).isBlank();
        assertThat(git.run(dest, List.of("remote", "get-url", "origin")).stdout().strip())
            .isEqualTo(ws.bareRemote().toString().replace('\\', '/'));
        assertThat(noms(dest.getParent())).containsExactly(dest.getFileName().toString());
    }

    private static List<String> noms(Path dir) throws IOException {
        try (var list = Files.list(dir)) {
            return list.map(p -> p.getFileName().toString()).toList();
        }
    }

    /** Un vrai git, sauf pour la commande donnée qui échoue. */
    private static GitClient gitEnPanneSur(String commande) {
        var real = new ProcessGitClient();
        return new GitClient() {
            @Override public GitResult run(Path repo, List<String> args) {
                return args.getFirst().equals(commande) ? new GitResult(128, "", "fatal: panne simulée")
                    : real.run(repo, args);
            }
            @Override public String currentBranch(Path repo) { return real.currentBranch(repo); }
            @Override public List<RefUpdate> lastPushRefs(Path repo) { return real.lastPushRefs(repo); }
        };
    }

    private static Path miniPiscine(Path tmp) throws IOException {
        Path piscine = tmp.resolve("piscine-java");
        Path exoDir = piscine.resolve("exercises/module-1-fondamentaux/1.1.1-hello-world");
        Files.createDirectories(exoDir.resolve("starter/src/main/java"));
        Files.writeString(exoDir.resolve("metadata.yml"), """
            slug: hello-world
            module: 1
            sous_groupe: "1.1"
            position: 1
            notions: []
            """);
        Files.writeString(exoDir.resolve("starter/src/main/java/Hello.java"), "class Hello{}");
        return piscine;
    }
}
