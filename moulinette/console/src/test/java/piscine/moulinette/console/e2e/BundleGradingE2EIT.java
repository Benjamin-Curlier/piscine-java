package piscine.moulinette.console.e2e;

import piscine.moulinette.console.checkers.JavaToolkit;
import piscine.moulinette.console.checkers.MutationChecker;
import piscine.moulinette.console.checkers.PrivateTestChecker;
import piscine.moulinette.console.checkers.PublicTestChecker;
import piscine.moulinette.framework.CheckResult;
import piscine.moulinette.framework.CheckerContext;
import piscine.moulinette.runner.ProcessRunner;
import piscine.moulinette.console.workspace.ExerciseCatalog;
import piscine.moulinette.console.workspace.StudentSources;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Validation RC du chemin de notation « console » — celui du <strong>bundle standalone</strong>
 * (javac + JUnit Platform, <em>sans Maven</em>) — sur de VRAIS exercices des modules 4 à 6,
 * jamais exercés en standalone avant cette RC. On simule un rendu parfait (la solution de
 * référence injectée dans le starter) et on vérifie que la moulinette le note OK.
 *
 * <p>Couvre en particulier les deux chemins de notation nouveaux du module 6 :
 * <ul>
 *   <li><b>6.1</b> : le {@link MutationChecker} (le livrable est le test du stagiaire) ;</li>
 *   <li><b>6.2</b> : des tests d'exercice qui <b>forkent {@code git}</b> depuis le JVM forké par
 *       la moulinette (double fork java → git) — git doit être résoluble (MinGit dans le bundle).</li>
 * </ul>
 */
@Tag("e2e")
class BundleGradingE2EIT {

    private static final Path REPO = repoRoot();
    private final JavaToolkit tk = new JavaToolkit(new ProcessRunner());

    @Test
    void lesQuatreDepartsRc1IntactsRestentAFaire(@TempDir Path tmp) throws IOException {
        var catalogue = ExerciseCatalog.scan(REPO.resolve("exercises"));
        int tested = 0;
        for (String group : java.util.List.of("5.3", "6.2")) {
            for (var entry : catalogue.sousGroupe(group).exercices()) {
                if (!entry.id().equals("5.3.1") && !group.equals("6.2")) continue;
                Path dest = tmp.resolve(entry.id());
                Files.createDirectories(dest);
                for (Path path : StudentSources.files(entry, entry.exerciseDir())) {
                    var old = Files.readString(entry.exerciseDir().resolve(path))
                        .replace("{@code split(\",\", -1)}", "{@code split(\",\")}")
                        .replace("String stderr) { }", "String stderr) {}")
                        .replace("\r\n", "\n").replace("\n", "\r\n");
                    Files.createDirectories(dest.resolve(path).getParent());
                    Files.writeString(dest.resolve(path), old);
                }
                assertThat(StudentSources.untouched(entry, dest)).as(entry.id()).isTrue();
                Path file = StudentSources.files(entry, dest).stream().filter(p ->
                    java.util.Set.of("ImportCsv.java", "GitCommandes.java").contains(p.getFileName().toString()))
                    .findFirst().orElseThrow();
                Files.writeString(dest.resolve(file), "// mon essai\n", java.nio.file.StandardOpenOption.APPEND);
                assertThat(StudentSources.untouched(entry, dest)).as(entry.id()).isFalse();
                tested++;
            }
        }
        assertThat(tested).isEqualTo(4);
    }

    @Test
    void module4_collection_solution_passe_publics_et_prives(@TempDir Path tmp) throws IOException {
        CheckerContext ctx = renduAvecCodeSolution(tmp, "module-4-collections-generiques-lambdas/4.1.1-annuaire-membre");
        assertThat(new PublicTestChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
        assertThat(new PrivateTestChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
    }

    @Test
    void module5_io_solution_passe_publics_et_prives(@TempDir Path tmp) throws IOException {
        CheckerContext ctx = renduAvecCodeSolution(tmp, "module-5-exceptions-io/5.2.1-compteur-lignes");
        assertThat(new PublicTestChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
        assertThat(new PrivateTestChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
    }

    @Test
    void module6_ecriture_de_tests_suite_modele_donne_mutation_OK(@TempDir Path tmp) throws IOException {
        CheckerContext ctx = renduAvecTestsSolution(tmp, "module-6-tests-git/6.1.1-tests-classe-existante");
        assertThat(new MutationChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
    }

    @Test
    void module6_git_commit_propre_solution_passe(@TempDir Path tmp) throws IOException {
        CheckerContext ctx = renduAvecCodeSolution(tmp, "module-6-tests-git/6.2.1-commit-propre");
        assertThat(new PublicTestChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
        assertThat(new PrivateTestChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
    }

    @Test
    void module6_git_resolution_conflit_solution_passe(@TempDir Path tmp) throws IOException {
        CheckerContext ctx = renduAvecCodeSolution(tmp, "module-6-tests-git/6.2.2-resolution-conflit");
        assertThat(new PublicTestChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
        assertThat(new PrivateTestChecker(tk).check(ctx).status()).isEqualTo(CheckResult.Status.OK);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /** Rendu « écriture de code » : starter + le code main de la solution de référence. */
    private static CheckerContext renduAvecCodeSolution(Path tmp, String exoRel) throws IOException {
        Path exoRef = REPO.resolve("exercises").resolve(exoRel);
        Path rendu = tmp.resolve("ws");
        copyTree(exoRef.resolve("starter"), rendu.resolve("starter"));
        copyTree(exoRef.resolve("solution/src/main/java"), rendu.resolve("starter/src/main/java"));
        return new CheckerContext(idDe(exoRel), rendu, exoRef);
    }

    /** Rendu « écriture de tests » : starter + la suite de tests modèle de la solution. */
    private static CheckerContext renduAvecTestsSolution(Path tmp, String exoRel) throws IOException {
        Path exoRef = REPO.resolve("exercises").resolve(exoRel);
        Path rendu = tmp.resolve("ws");
        copyTree(exoRef.resolve("starter"), rendu.resolve("starter"));
        copyTree(exoRef.resolve("solution/src/test/java"), rendu.resolve("starter/src/test/java"));
        return new CheckerContext(idDe(exoRel), rendu, exoRef);
    }

    private static String idDe(String exoRel) {
        return Path.of(exoRel).getFileName().toString().split("-")[0]; // "6.2.2-..." -> "6.2.2"
    }

    private static void copyTree(Path src, Path dst) throws IOException {
        if (!Files.isDirectory(src)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(src)) {
            for (Path p : walk.toList()) {
                Path target = dst.resolve(src.relativize(p));
                if (Files.isDirectory(p)) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("exercises"))) {
            p = p.getParent();
        }
        if (p == null) {
            throw new IllegalStateException("racine du repo (dossier avec exercises/) introuvable");
        }
        return p;
    }
}
