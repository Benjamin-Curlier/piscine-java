package piscine.moulinette.console;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** {@code main} affiche une ConsoleException en « Erreur : … », sans « Bug interne » ni pile d'appels. */
class MainTest {

    @Test
    void initDansUnDossierNonVideEstUneErreurDeLUtilisateur(@TempDir Path tmp) throws IOException {
        Path notes = Files.writeString(tmp.resolve("notes.txt"), "à garder");
        assertThatThrownBy(() -> new Main().dispatch(List.of("init", "--nom", "dev",
                "--dest", tmp.toString(), "--piscine-repo", tmp.resolve("piscine").toString())))
            .isInstanceOf(ConsoleException.class)
            .hasMessageContaining("Choisissez un dossier vide");
        assertThat(notes).hasContent("à garder");
    }

    @Test
    void initSansCatalogueEstUneErreurDeLUtilisateur(@TempDir Path tmp) {
        Path dest = tmp.resolve("espace");
        assertThatThrownBy(() -> new Main().dispatch(List.of("init", "--nom", "dev",
                "--dest", dest.toString(), "--piscine-repo", tmp.resolve("introuvable").toString())))
            .isInstanceOf(ConsoleException.class)
            .hasMessageContaining("--piscine-repo");
        assertThat(dest).doesNotExist();
    }
}
