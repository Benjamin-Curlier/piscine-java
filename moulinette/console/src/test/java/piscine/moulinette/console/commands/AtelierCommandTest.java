package piscine.moulinette.console.commands;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("atelier — commandes du fil rouge")
class AtelierCommandTest {

    @Test
    @DisplayName("les arguments invalides affichent l’aide sans rien lancer")
    void argumentsInvalides(@TempDir Path tmp) {
        var command = new AtelierCommand(tmp.resolve("contenu"));
        var ctx = LucioleCommandTest.context(tmp.resolve("espace"));
        for (List<String> args : List.of(List.<String>of(), List.of("0"), List.of("10"), List.of("3", "demarrer"),
                List.of("9", "lancer"), List.of("epreuve", "0"))) {
            var result = command.execute(ctx, args);
            assertThat(result.exitCode()).as(args.toString()).isOne();
            assertThat(result.output()).as(args.toString()).startsWith("atelier <1 à 9>");
        }
        assertThat(command.execute(ctx, List.of("4")).output()).isEqualTo("Atelier introuvable. Vérifiez le dossier ateliers.\n");
        assertThat(command.execute(ctx, List.of("arreter")).output()).isEqualTo("Serveur d’exercice arrêté.\n");
        assertThat(command.serverRunning()).isFalse();
    }

    @Test
    @DisplayName("un atelier absent de la distribution n’est pas vérifié avec les fichiers du stagiaire seuls")
    void atelierSansReference(@TempDir Path tmp) throws IOException {
        Path workspace = tmp.resolve("espace");
        Files.createDirectories(workspace.resolve("ateliers/04-tache/src/test/java"));
        Files.writeString(workspace.resolve("ateliers/04-tache/pom.xml"), "<project/>");
        Files.createDirectories(tmp.resolve("contenu/ateliers"));

        var result = new AtelierCommand(tmp.resolve("contenu")).execute(LucioleCommandTest.context(workspace), List.of("4"));

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith("Impossible de lancer l’atelier. Projet de référence introuvable");
        assertThat(workspace.resolve(".piscine/ateliers/4.ok")).doesNotExist();
    }
}
