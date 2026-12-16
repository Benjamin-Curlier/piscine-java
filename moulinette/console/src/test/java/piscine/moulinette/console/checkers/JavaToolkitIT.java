package piscine.moulinette.console.checkers;

import piscine.moulinette.runner.ProcessRunner;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Compilation et JVM de test réelles, sur le classpath d'outillage de JavaToolkit. */
@Tag("tools")
class JavaToolkitIT {

    private final JavaToolkit tk = new JavaToolkit(new ProcessRunner(Duration.ofSeconds(15)));

    private static final String TEST = """
        package demo;
        import org.junit.jupiter.api.Test;
        import static org.junit.jupiter.api.Assertions.assertEquals;
        class DemoTest {
          @Test void un() { assertEquals(1, Demo.f()); }
        }
        """;

    @Test
    void unThreadNonDemonDuCodeTesteNeRetardePasLeVerdict(@TempDir Path tmp) throws IOException {
        Path classes = compiler(tmp, """
            package demo;
            public class Demo {
              public static int f() {
                new Thread(() -> {
                  try { Thread.sleep(60_000); } catch (InterruptedException e) { }
                }).start();
                return 1;
              }
            }
            """);
        var run = tk.runJUnit(classes, classpath(classes), List.of("demo.DemoTest"));
        assertThat(run.timedOut()).isFalse();
        assertThat(run.success()).isTrue();
    }

    @Test
    void unSystemExitAvantLeVerdictResteDetecte(@TempDir Path tmp) throws IOException {
        Path classes = compiler(tmp, """
            package demo;
            public class Demo {
              public static int f() { System.exit(0); return 1; }
            }
            """);
        assertThatThrownBy(() -> tk.runJUnit(classes, classpath(classes), List.of("demo.DemoTest")))
            .isInstanceOf(JavaToolkit.StoppedBeforeVerdictException.class)
            .hasMessageContaining("System.exit");
    }

    @Test
    void unTestDesactiveNeManquePasMaisUnTestInterrompuSi(@TempDir Path tmp) throws IOException {
        Path classes = compiler(tmp, "package demo;\npublic class Demo { public static int f() { return 1; } }\n",
            """
            package demo;
            import org.junit.jupiter.api.Disabled;
            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;
            import static org.junit.jupiter.api.Assumptions.assumeTrue;
            class DemoTest {
              @Test void un() { assertEquals(1, Demo.f()); }
              @Test @Disabled("plus tard") void desactive() { assertEquals(2, Demo.f()); }
              @Test void interrompu() { assumeTrue(false, "hors sujet"); }
            }
            """);
        var run = tk.runJUnit(classes, classpath(classes), List.of("demo.DemoTest"), true);
        // Le test désactivé sort du total ; le test interrompu y reste, faute de preuve.
        assertThat(run.success()).as(run.stdout()).isFalse();
        assertThat(run.stdout()).isEqualTo("1/2 tests réussis.\nDes tests manquent.\n");

        Path seul = compiler(tmp.resolve("desactive"), "package demo;\npublic class Demo { public static int f() { return 1; } }\n",
            """
            package demo;
            import org.junit.jupiter.api.Disabled;
            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;
            class DemoTest {
              @Test void un() { assertEquals(1, Demo.f()); }
              @Test @Disabled("plus tard") void desactive() { assertEquals(2, Demo.f()); }
            }
            """);
        var desactive = tk.runJUnit(seul, classpath(seul), List.of("demo.DemoTest"), true);
        assertThat(desactive.success()).as(desactive.stdout()).isTrue();
        assertThat(desactive.stdout()).isEqualTo("1/1 tests réussis.\n");
    }

    @Test
    void desTestsTousDesactivesNeSuffisentPas(@TempDir Path tmp) throws IOException {
        Path classes = compiler(tmp, "package demo;\npublic class Demo { public static int f() { return 1; } }\n",
            """
            package demo;
            import org.junit.jupiter.api.Disabled;
            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;
            @Disabled
            class DemoTest {
              @Test void un() { assertEquals(1, Demo.f()); }
            }
            """);
        var run = tk.runJUnit(classes, classpath(classes), List.of("demo.DemoTest"), true);
        assertThat(run.success()).isFalse();
        assertThat(run.stdout()).isEqualTo("0/0 tests réussis.\nDes tests manquent.\n");
    }

    @Test
    void uneJvmDeTestQuiNeDemarrePasResteUnePanneDeLOutil(@TempDir Path tmp) throws IOException {
        Path classes = compiler(tmp, "package demo;\npublic class Demo { public static int f() { return 1; } }\n");
        // Sans l'outillage au classpath, TestLauncher est introuvable : rien n'a été testé.
        assertThatThrownBy(() -> tk.runJUnit(classes, classes.toString(), List.of("demo.DemoTest")))
            .isInstanceOf(IOException.class)
            .isNotInstanceOf(JavaToolkit.StoppedBeforeVerdictException.class)
            .hasMessageContaining("n’a pas démarré");
    }

    @Test
    void uneErreurDeCompilationNEstPasNoyeeSousLesAvertissements(@TempDir Path tmp) throws IOException {
        Path src = sources(tmp, """
            package demo;
            public class Demo {
              public static int f() { return inconnue(); }
            }
            """);
        var compilation = tk.compile(List.of(src), tmp.resolve("classes"), tk.toolingClasspath());
        assertThat(compilation.success()).isFalse();
        // Sans apiguardian, une centaine d'avertissements précédaient cette erreur.
        List<String> lines = diagnostics(compilation.stderr());
        assertThat(lines.getFirst()).contains("Demo.java:3:");
        assertThat(lines).hasSizeLessThan(10);
    }

    @Test
    void desTestsJupiterCompilentSansAvertissement(@TempDir Path tmp) throws IOException {
        compiler(tmp, "package demo;\npublic class Demo { public static int f() { return 1; } }\n");
    }

    private Path compiler(Path tmp, String demo) throws IOException {
        return compiler(tmp, demo, TEST);
    }

    private Path compiler(Path tmp, String demo, String test) throws IOException {
        Path classes = tmp.resolve("classes");
        var compilation = tk.compile(List.of(sources(tmp, demo, test)), classes, tk.toolingClasspath());
        assertThat(compilation.success()).as(compilation.stderr()).isTrue();
        assertThat(diagnostics(compilation.stderr())).isEmpty();
        return classes;
    }

    /** Messages de javac, sans l'annonce des options de la JVM propre à certains postes. */
    private static List<String> diagnostics(String stderr) {
        return stderr.lines().filter(line -> !line.startsWith("Picked up ")).toList();
    }

    private static Path sources(Path tmp, String demo) throws IOException {
        return sources(tmp, demo, TEST);
    }

    private static Path sources(Path tmp, String demo, String test) throws IOException {
        Path src = Files.createDirectories(tmp.resolve("src/demo"));
        Files.writeString(src.resolve("Demo.java"), demo);
        Files.writeString(src.resolve("DemoTest.java"), test);
        return tmp.resolve("src");
    }

    private String classpath(Path classes) {
        return classes + File.pathSeparator + tk.toolingClasspath();
    }
}
