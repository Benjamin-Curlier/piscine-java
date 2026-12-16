package piscine.moulinette.gui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import piscine.moulinette.console.git.GitClient;
import piscine.moulinette.console.git.GitResult;
import piscine.moulinette.console.git.ProcessGitClient;
import piscine.moulinette.console.git.RefUpdate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class FirstLaunchTest {
    @TempDir Path temp;

    /**
     * Git factice : rend le code de sortie choisi pour {@code rev-parse}, la liste d’objets choisie
     * pour {@code cat-file}, et note les commandes demandées.
     */
    private static final class FakeGit implements GitClient {
        final int exitCode;
        final GitResult objects;
        final List<List<String>> calls = new ArrayList<>();
        FakeGit(int exitCode) { this(exitCode, new GitResult(0, "", "")); }
        FakeGit(int exitCode, GitResult objects) { this.exitCode = exitCode; this.objects = objects; }
        @Override public GitResult run(Path repo, List<String> args) {
            calls.add(args);
            return args.getFirst().equals("cat-file") ? objects : new GitResult(exitCode, "", "");
        }
        @Override public String currentBranch(Path repo) { return "main"; }
        @Override public List<RefUpdate> lastPushRefs(Path repo) { return List.of(); }
    }

    @Test void unDossierAbsentOuVideEstInitialiseSansRienDeplacer() throws IOException {
        Path repo = temp.resolve("workspace");
        var git = new FakeGit(0);
        assertThat(FirstLaunch.empty(repo)).isTrue();
        assertThat(FirstLaunch.interrupted(repo, git)).isFalse();
        Files.createDirectories(repo);
        assertThat(FirstLaunch.empty(repo)).isTrue();
        assertThat(FirstLaunch.interrupted(repo, git)).isFalse();
        assertThat(git.calls).isEmpty();
    }

    @Test void uneInitialisationCoupeeEstMiseDeCoteSansRienSupprimer() throws IOException {
        Path repo = temp.resolve("workspace");
        Files.createDirectories(repo.resolve(".piscine/remote.git"));
        Files.writeString(repo.resolve("notes.txt"), "à garder");
        assertThat(FirstLaunch.interrupted(repo, new FakeGit(0))).isTrue();

        var clock = Clock.fixed(LocalDateTime.of(2027, 1, 4, 9, 30).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        Path aside = FirstLaunch.moveAside(repo, clock);
        assertThat(aside).isEqualTo(temp.resolve("workspace-incomplet-20270104-093000"));
        assertThat(aside.resolve("notes.txt")).hasContent("à garder");
        assertThat(aside.resolve(".piscine/remote.git")).isDirectory();
        assertThat(FirstLaunch.empty(repo)).isTrue();

        Files.createDirectories(repo.resolve(".piscine"));
        assertThat(FirstLaunch.moveAside(repo, clock)).isEqualTo(temp.resolve("workspace-incomplet-20270104-093000-2"));
        assertThat(aside.resolve("notes.txt")).hasContent("à garder");
    }

    @Test void seulUnDepotSansCommitEstConsidereCommeIncomplet() throws IOException {
        Path repo = Files.createDirectories(temp.resolve("workspace/.git"));
        var noCommit = new FakeGit(1, new GitResult(0, "blob\ntree\n", ""));
        assertThat(FirstLaunch.interrupted(repo.getParent(), noCommit)).isTrue();
        assertThat(noCommit.calls).containsExactly(List.of("rev-parse", "--verify", "--quiet", "HEAD"),
            List.of("cat-file", "--batch-all-objects", "--batch-check=%(objecttype)"));
        assertThat(FirstLaunch.interrupted(repo.getParent(), new FakeGit(1))).isTrue();
        var complete = new FakeGit(0);
        assertThat(FirstLaunch.interrupted(repo.getParent(), complete)).isFalse();
        assertThat(complete.calls).containsExactly(List.of("rev-parse", "--verify", "--quiet", "HEAD"));
        // git absent (-1) ou dépôt illisible (128) : dans le doute, l’espace du stagiaire reste en place.
        assertThat(FirstLaunch.interrupted(repo.getParent(), new FakeGit(-1))).isFalse();
        assertThat(FirstLaunch.interrupted(repo.getParent(), new FakeGit(128))).isFalse();
        // Branche illisible mais commit présent (arrêt brutal), ou objets illisibles : l’espace reste en place.
        assertThat(FirstLaunch.interrupted(repo.getParent(), new FakeGit(1, new GitResult(0, "blob\ncommit\n", ""))))
            .isFalse();
        assertThat(FirstLaunch.interrupted(repo.getParent(), new FakeGit(1, new GitResult(128, "", "fatal")))).isFalse();
    }

    /** Une progression ou des rapports prouvent que l’espace a servi : il n’est jamais déplacé. */
    @Test void unEspaceDejaUtiliseResteEnPlace() throws IOException {
        Path repo = temp.resolve("workspace");
        Files.createDirectories(repo.resolve(".piscine/reports"));
        var git = new FakeGit(1);
        assertThat(FirstLaunch.interrupted(repo, git)).isFalse();
        Files.delete(repo.resolve(".piscine/reports"));
        Files.writeString(repo.resolve(".piscine/progress.json"), "{\"1.1.1\": true}");
        assertThat(FirstLaunch.interrupted(repo, git)).isFalse();
        assertThat(git.calls).isEmpty();
    }

    /** Un lien vers l’espace (ln -s, mklink /D) est suivi comme en 1.0.0, jamais mis de côté. */
    @Test void unLienVersLEspaceEstSuiviSansRienDeplacer() throws IOException {
        Path real = Files.createDirectories(temp.resolve("ailleurs/workspace"));
        Files.writeString(real.resolve("notes.txt"), "à garder");
        Path repo = temp.resolve("workspace");
        try {
            Files.createSymbolicLink(repo, real);
        } catch (IOException | UnsupportedOperationException e) {
            assumeTrue(false, "liens symboliques indisponibles : " + e.getMessage());
        }
        var git = new FakeGit(1);
        assertThat(FirstLaunch.empty(repo)).isFalse();
        assertThat(FirstLaunch.interrupted(repo, git)).isFalse();
        assertThat(git.calls).isEmpty();
        assertThatThrownBy(() -> FirstLaunch.moveAside(repo, Clock.systemUTC()))
            .isInstanceOf(IOException.class).hasMessageContaining("jamais mis de côté");
        assertThat(repo).isSymbolicLink();
        assertThat(real.resolve("notes.txt")).hasContent("à garder");

        // Un lien vers un dossier vide reçoit l’initialisation, comme le dossier lui-même.
        Path vide = Files.createDirectories(temp.resolve("ailleurs/vide"));
        Path link = Files.createSymbolicLink(temp.resolve("lien-vide"), vide);
        assertThat(FirstLaunch.empty(link)).isTrue();
        assertThat(FirstLaunch.interrupted(link, git)).isFalse();
    }

    @Test void codesDeSortieDuVraiGit() throws IOException {
        var git = new ProcessGitClient();
        Path repo = Files.createDirectories(temp.resolve("workspace"));
        assumeTrue(git.run(repo, List.of("init", "--quiet")).ok(), "git indisponible");
        Files.writeString(repo.resolve("README.md"), "Piscine");
        assertThat(FirstLaunch.interrupted(repo, git)).isTrue();
        assertThat(git.run(repo, List.of("add", ".")).ok()).isTrue();
        assertThat(git.run(repo, List.of("-c", "user.name=Stagiaire", "-c", "user.email=stagiaire@piscine.piscine",
            "commit", "--quiet", "-m", "piscine: setup")).ok()).isTrue();
        assertThat(FirstLaunch.interrupted(repo, git)).isFalse();
    }

    /** Après un arrêt brutal, le fichier de la branche peut être vide : git rend 1 comme sans commit. */
    @Test void uneBrancheVideeParUnArretBrutalNEstPasUneInitialisationCoupee() throws IOException {
        var git = new ProcessGitClient();
        Path repo = Files.createDirectories(temp.resolve("workspace"));
        assumeTrue(git.run(repo, List.of("init", "--quiet")).ok(), "git indisponible");
        Files.writeString(repo.resolve("README.md"), "Piscine");
        assertThat(git.run(repo, List.of("add", ".")).ok()).isTrue();
        assertThat(git.run(repo, List.of("-c", "user.name=Stagiaire", "-c", "user.email=stagiaire@piscine.piscine",
            "commit", "--quiet", "-m", "piscine: setup")).ok()).isTrue();
        String branch = git.run(repo, List.of("symbolic-ref", "--short", "HEAD")).stdout().strip();
        Path ref = repo.resolve(".git/refs/heads").resolve(branch);
        assumeTrue(Files.isRegularFile(ref), "référence de branche hors fichier");
        Files.write(ref, new byte[0]);
        assertThat(git.run(repo, List.of("rev-parse", "--verify", "--quiet", "HEAD")).exitCode()).isEqualTo(1);
        assertThat(FirstLaunch.interrupted(repo, git)).isFalse();
        Files.write(ref, new byte[] {0, 0, 0, 0});
        assertThat(FirstLaunch.interrupted(repo, git)).isFalse();
    }
}
