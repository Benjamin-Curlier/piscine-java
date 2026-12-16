package piscine.moulinette.console.ateliers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Messages du serveur d’entraînement. Aucun serveur n’est lancé : le port est tenu par le test. */
@DisplayName("PracticeServer — messages quand le port ou le serveur précédent bloque")
class PracticeServerTest {

    @Test
    @DisplayName("le port est tenu par un autre programme : le fermer ou redémarrer, sans parler du serveur de la Piscine")
    void portDejaUtilise() {
        assertThat(PracticeServer.busy(8080)).isEqualTo("Le port 8080 est déjà utilisé par un autre programme, "
            + "par exemple une application lancée depuis un autre éditeur ou une deuxième Piscine Java. "
            + "Fermez ce programme, ou redémarrez l’ordinateur si vous ne le trouvez pas, puis réessayez.\n");
    }

    @Test
    @DisplayName("un programme inconnu sur le port : message du port, rien n’est lancé ni arrêté")
    void demarrageSurPortOccupe(@TempDir Path workspace) throws Exception {
        Path project = Files.createDirectories(workspace.resolve("ateliers/08-api/target")).getParent();
        Files.writeString(project.resolve("target/api.jar"), "");
        try (var other = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            var server = new PracticeServer(other.getLocalPort());

            var result = server.start(workspace, project, "atelier-8");

            assertThat(result.exitCode()).isOne();
            assertThat(result.output()).isEqualTo(PracticeServer.busy(other.getLocalPort()));
            assertThat(server.running()).isFalse();
            assertThat(other.isClosed()).isFalse();
        }
        assertThat(PracticeServer.traceFile(workspace)).doesNotExist();
    }

    @Test
    @DisplayName("sous Windows, le PID se lit dans la vue Détails du Gestionnaire des tâches")
    void processusBloqueSousWindows() {
        assertThat(PracticeServer.stuck(4242, true)).isEqualTo("Le serveur précédent ne s’arrête pas. "
            + "Ouvrez le Gestionnaire des tâches (Ctrl+Maj+Échap), cliquez sur Plus de détails s’il apparaît, "
            + "ouvrez Détails, sélectionnez le processus java.exe dont le PID est 4242, puis cliquez sur Fin de "
            + "tâche. Sinon, redémarrez l’ordinateur.");
    }

    @Test
    @DisplayName("ailleurs, la commande kill termine le processus noté")
    void processusBloqueAilleurs() {
        assertThat(PracticeServer.stuck(4242, false)).isEqualTo("Le serveur précédent ne s’arrête pas. "
            + "Terminez le processus java dont le PID est 4242, par exemple avec la commande kill -9 4242. "
            + "Sinon, redémarrez l’ordinateur.");
    }
}
