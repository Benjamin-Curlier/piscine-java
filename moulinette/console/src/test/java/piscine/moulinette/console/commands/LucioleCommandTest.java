package piscine.moulinette.console.commands;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import piscine.moulinette.console.Mode;
import piscine.moulinette.console.git.FakeGitClient;
import piscine.moulinette.console.repl.ReplContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@DisplayName("luciole — commandes du jeu et des escales")
class LucioleCommandTest {

    @Test
    @DisplayName("les arguments invalides affichent l’aide sans rien lancer")
    void argumentsInvalides(@TempDir Path tmp) {
        var command = new AtelierCommand(tmp.resolve("contenu")).gameCommand(tmp.resolve("contenu"));
        var ctx = context(tmp.resolve("espace"));
        for (List<String> args : List.of(List.<String>of(), List.of("0"), List.of("10"), List.of("7", "demarrer"),
                List.of("defi", "demarrer"), List.of("enquete", "10"), List.of("1", "2", "3"))) {
            var result = command.execute(ctx, args);
            assertThat(result.exitCode()).as(args.toString()).isOne();
            assertThat(result.output()).as(args.toString()).startsWith("luciole 1 à 9");
        }
        assertThat(command.execute(ctx, List.of("3")).output()).isEqualTo("Mission introuvable. Vérifiez le dossier ateliers.\n");
        assertThat(command.execute(ctx, List.of("arreter")).output()).isEqualTo("Serveur d’exercice arrêté.\n");
    }

    @Test
    @Tag("tools")
    @DisplayName("les messages ne renvoient pas vers un formateur absent")
    void messagesSansFormateur(@TempDir Path tmp) throws IOException {
        Path content = repository();
        Path escale = Path.of("ateliers/escales/defi-1");
        assumeTrue(Files.isRegularFile(content.resolve(escale).resolve("pom.xml")), "contenu des escales absent");
        Path workspace = tmp.resolve("espace");
        copy(content.resolve(escale), workspace.resolve(escale));
        copy(content.resolve(escale).resolve("solution"), workspace.resolve(escale).resolve("src/main/java"));
        var command = new AtelierCommand(content).gameCommand(content);

        var success = command.execute(context(workspace), List.of("defi", "1"));
        assertThat(success.exitCode()).isZero();
        assertThat(success.output()).contains("tests réussis.\nDéfi réussi.").doesNotContain("formateur");
        assertThat(workspace.resolve(".piscine/luciole/defi-1.json")).content().contains("\"achieved\":true");

        // Historique impossible à écrire : l’erreur reste exploitable sans aide extérieure.
        Files.delete(workspace.resolve(".piscine/luciole/defi-1.json"));
        Files.delete(workspace.resolve(".piscine/luciole"));
        Files.writeString(workspace.resolve(".piscine/luciole"), "");
        var failure = command.execute(context(workspace), List.of("defi", "1"));
        assertThat(failure.exitCode()).isOne();
        assertThat(failure.output()).startsWith("Vérification impossible.")
            .contains("Vérifiez les fichiers de la mission avec Mes fichiers").doesNotContain("formateur");
    }

    static ReplContext context(Path workspace) {
        return new ReplContext(workspace, new FakeGitClient(), null, Mode.LOCAL);
    }

    static Path repository() {
        for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve("ateliers/luciole/pom.xml"))) return dir;
        }
        return Path.of("").toAbsolutePath();
    }

    static void copy(Path source, Path target) throws IOException {
        try (Stream<Path> walk = Files.walk(source)) {
            for (Path file : walk.toList()) {
                Path relative = source.relativize(file);
                if (relative.startsWith("solution") && !source.endsWith("solution")) continue;
                Path destination = target.resolve(relative.toString());
                if (Files.isDirectory(file)) Files.createDirectories(destination);
                else Files.copy(file, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
}
