package piscine.moulinette.console.ateliers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import piscine.moulinette.console.commands.CommandResult;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ProjectCopy — projet Maven vérifié hors de l’espace de travail")
class ProjectCopyTest {
    private static final String TESTS = "ateliers/03-titres/src/test/";

    @Test
    @DisplayName("sources du stagiaire, POM et tests d’origine de la distribution")
    void assemblage(@TempDir Path tmp) throws IOException {
        Path content = tmp.resolve("contenu");
        write(content, "ateliers/pom.xml", "<parent/>");
        write(content, "ateliers/client/index.html", "<html/>");
        write(content, "ateliers/03-titres/pom.xml", "<reference/>");
        write(content, TESTS + "java/fr/piscine/taches/TitresTest.java", "class TitresTest { void a() {} }\n");
        write(content, TESTS + "java/fr/piscine/taches/AutreTest.java", "class AutreTest {}\n");
        write(content, TESTS + "resources/application.properties", "a=1\n");
        Path workspace = tmp.resolve("espace");
        // Un POM modifié pourrait ignorer les tests : seul celui de la distribution est utilisé.
        write(workspace, "ateliers/03-titres/pom.xml", "<skipTests>true</skipTests>");
        write(workspace, "ateliers/03-titres/src/main/java/fr/piscine/taches/Titres.java", "class Titres {}\n");
        write(workspace, TESTS + "java/fr/piscine/taches/TitresTest.java", "class TitresTest { void a() {} void b() {} }\n");
        write(workspace, TESTS + "java/fr/piscine/taches/MonTest.java", "class MonTest {}\n");
        write(workspace, "ateliers/03-titres/target/classes/Ancien.class", "");
        List<Path> before = files(workspace);

        Path temporary;
        try (var copy = ProjectCopy.create(content, workspace, workspace.resolve("ateliers/03-titres"))) {
            Path project = copy.project();
            temporary = project.getParent().getParent();
            assertThat(project).isNotEqualTo(workspace.resolve("ateliers/03-titres")).endsWith(Path.of("ateliers/03-titres"));
            assertThat(temporary.resolve("ateliers/pom.xml")).hasContent("<parent/>");
            assertThat(temporary.resolve("ateliers/client/index.html")).exists();
            assertThat(project.resolve("pom.xml")).hasContent("<reference/>");
            assertThat(project.resolve("src/main/java/fr/piscine/taches/Titres.java")).exists();
            Path tests = project.resolve("src/test/java/fr/piscine/taches");
            assertThat(tests.resolve("TitresTest.java")).content().contains("void b()");
            assertThat(tests.resolve("MonTest.java")).exists();
            assertThat(tests.resolve("ReferenceTitresTest.java")).hasContent("class ReferenceTitresTest { void a() {} }");
            assertThat(tests.resolve("AutreTest.java")).hasContent("class AutreTest {}");
            assertThat(project.resolve("src/test/resources/application.properties")).exists();
            assertThat(project.resolve("target")).doesNotExist();
            assertThat(copy.plan().copies()).containsEntry("fr.piscine.taches.ReferenceTitresTest", "fr.piscine.taches.TitresTest");
            assertThat(copy.plan().restored()).containsExactly("AutreTest");

            var cleaned = copy.clean(CommandResult.error("[ERROR] " + project.resolve("src/main/java/Titres.java") + ":[3,1]\n"));
            assertThat(cleaned.output())
                .isEqualTo("[ERROR] " + workspace.resolve("ateliers/03-titres/src/main/java/Titres.java") + ":[3,1]\n");
            assertThat(cleaned.exitCode()).isOne();
        }
        assertThat(temporary).doesNotExist();
        assertThat(files(workspace)).isEqualTo(before);
    }

    @Test
    @DisplayName("un projet sans équivalent dans la distribution est refusé")
    void projetInconnu(@TempDir Path tmp) throws IOException {
        Path content = Files.createDirectories(tmp.resolve("contenu/ateliers"));
        Path workspace = tmp.resolve("espace");
        write(workspace, "ateliers/10-inconnu/pom.xml", "<projet/>");

        assertThatThrownBy(() -> ProjectCopy.create(content.getParent(), workspace, workspace.resolve("ateliers/10-inconnu")))
            .isInstanceOf(IOException.class).hasMessageContaining("Projet de référence introuvable");
        assertThatThrownBy(() -> ProjectCopy.create(content.getParent(), workspace, tmp.resolve("ailleurs")))
            .isInstanceOf(IOException.class);
    }

    @Test
    @DisplayName("la copie est supprimée même avec un fichier en lecture seule")
    void lectureSeule(@TempDir Path tmp) throws IOException {
        Path content = tmp.resolve("contenu");
        write(content, "ateliers/03-titres/pom.xml", "<reference/>");
        Path workspace = tmp.resolve("espace");
        write(workspace, "ateliers/03-titres/src/main/java/Titres.java", "class Titres {}\n");

        Path temporary;
        try (var copy = ProjectCopy.create(content, workspace, workspace.resolve("ateliers/03-titres"))) {
            temporary = copy.project().getParent().getParent();
            Path booter = copy.project().resolve("target/surefire/surefirebooter-1.jar");
            write(copy.project(), "target/surefire/surefirebooter-1.jar", "");
            // Sous Windows, l’attribut lecture seule empêche la suppression : il est retiré.
            assertThat(booter.toFile().setWritable(false)).isTrue();
        }
        assertThat(temporary).doesNotExist();
    }

    @Test
    @DisplayName("un fichier encore verrouillé est retenté jusqu’à sa libération")
    void suppressionRetentee(@TempDir Path tmp) throws IOException {
        Path root = tmp.resolve("copie");
        write(root, "target/surefire/surefirebooter-1.jar", "");
        write(root, "src/main/java/Titres.java", "class Titres {}\n");
        Path locked = root.resolve("target/surefire/surefirebooter-1.jar");
        var attempts = new AtomicInteger();

        ProjectCopy.deleteQuietly(root, Duration.ofSeconds(10), path -> {
            if (path.equals(locked) && attempts.incrementAndGet() < 3) {
                throw new FileSystemException(path.toString(), null, "fichier utilisé par un autre processus");
            }
            Files.deleteIfExists(path);
        });

        assertThat(attempts).hasValue(3);
        assertThat(root).doesNotExist();
    }

    @Test
    @DisplayName("un fichier resté verrouillé n’empêche ni la fin de la vérification ni le reste du nettoyage")
    void suppressionAuMieux(@TempDir Path tmp) throws IOException {
        Path root = tmp.resolve("copie");
        write(root, "target/surefire/surefirebooter-1.jar", "");
        write(root, "src/main/java/Titres.java", "class Titres {}\n");
        Path locked = root.resolve("target/surefire/surefirebooter-1.jar");
        var attempts = new AtomicInteger();
        long start = System.nanoTime();

        assertThatCode(() -> ProjectCopy.deleteQuietly(root, Duration.ofMillis(300), path -> {
            if (path.equals(locked)) {
                attempts.incrementAndGet();
                throw new AccessDeniedException(path.toString());
            }
            Files.deleteIfExists(path);
        })).doesNotThrowAnyException();

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(5));
        assertThat(attempts.get()).isGreaterThan(2);
        assertThat(locked).exists();
        assertThat(root.resolve("src")).doesNotExist();
    }

    private static List<Path> files(Path root) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.sorted().toList();
        }
    }

    private static void write(Path base, String name, String content) throws IOException {
        Path file = base.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
