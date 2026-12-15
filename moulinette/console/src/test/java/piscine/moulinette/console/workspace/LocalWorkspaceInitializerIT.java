package piscine.moulinette.console.workspace;

import piscine.moulinette.console.git.ProcessGitClient;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.*;

import static org.assertj.core.api.Assertions.assertThat;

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
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
            new LocalWorkspaceInitializer(new ProcessGitClient()).init(req))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("dossier vide");
        assertThat(notes).hasContent("travail personnel");
        assertThat(existing.resolve(".git")).doesNotExist();
        assertThat(existing.resolve(".piscine")).doesNotExist();
    }
}
