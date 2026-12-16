package piscine.moulinette.console.checkers;

import piscine.moulinette.framework.CheckResult;
import piscine.moulinette.framework.Checker;
import piscine.moulinette.framework.CheckerContext;
import piscine.moulinette.runner.ProcessResult;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Vérificateur des exercices « écriture de tests » (sous-groupe 6.1) : le livrable du stagiaire
 * est <em>la suite de tests</em>, pas le code. Le checker exécute les tests du stagiaire contre
 * l'implémentation <strong>correcte</strong> de référence (ils doivent passer) et contre chaque
 * implémentation <strong>mutée</strong> cachée (ils doivent échouer = « tuer » le mutant).
 *
 * <p>Un test qui passe partout, mutants compris, ne capture rien : il est inutile. Le score
 * <em>proportionnel</em> (mutants tués / total) vit dans le message ; le verdict reste binaire
 * (OK seulement si tous les mutants sont tués), car le modèle {@link CheckResult} ne porte pas
 * de note fractionnaire (cf. spec #57 §3).
 */
public final class MutationChecker implements Checker {

    private final JavaToolkit toolkit;

    public MutationChecker(JavaToolkit toolkit) { this.toolkit = toolkit; }

    @Override public String id() { return "mutation"; }

    /** Ne s'applique qu'aux exos « écriture de tests », reconnus à leur dossier {@code mutants/}. */
    @Override public boolean appliesTo(CheckerContext ctx) { return estEcritureDeTests(ctx); }

    /**
     * Vrai si l'exercice est de type « écriture de tests » : sa référence porte un dossier
     * {@code mutants/}. Utilisé aussi par les checkers normaux pour se désactiver sur ces exos.
     */
    static boolean estEcritureDeTests(CheckerContext ctx) {
        return Files.isDirectory(ctx.exerciseRefPath().resolve("mutants"));
    }

    @Override
    public CheckResult check(CheckerContext ctx) {
        Path studentTestSrc = ctx.renduPath().resolve("starter/src/test/java");
        Path correctSrc = ctx.exerciseRefPath().resolve("solution/src/main/java");
        Path mutantsRoot = ctx.exerciseRefPath().resolve("mutants");
        Path build = ctx.renduPath().resolve(".piscine/build/mutation");
        String tooling = toolkit.toolingClasspath();
        try {
            // 1. Compiler l'implémentation correcte de référence.
            Path classesCorrect = build.resolve("classes-correct");
            ProcessResult comCorrect = toolkit.compile(List.of(correctSrc), classesCorrect, tooling);
            if (comCorrect.exitCode() != 0) {
                return CheckResult.error("L'implémentation correcte de référence ne compile pas "
                    + "(problème côté exercice) :\n" + CompileChecker.tronquer(comCorrect.stderr()));
            }

            // 2. Compiler le test du stagiaire contre l'impl correcte (il faut une classe à tester).
            Path classesTest = build.resolve("classes-test");
            String cpCompileTest = tooling + File.pathSeparator + classesCorrect;
            ProcessResult comTest = toolkit.compile(List.of(studentTestSrc), classesTest, cpCompileTest);
            if (comTest.exitCode() != 0) {
                return CheckResult.fail("Votre fichier de test ne compile pas :\n"
                        + CompileChecker.tronquer(comTest.stderr()),
                    "Corrigez la syntaxe de votre classe de test avant de la soumettre.");
            }
            List<String> testClasses = FqcnExtractor.fqcnsUnder(studentTestSrc);
            if (testClasses.isEmpty()) {
                return CheckResult.fail("Aucune classe de test trouvée dans votre rendu.",
                    "Écrivez au moins une classe de test avec des méthodes annotées @Test.");
            }

            // 3. Les tests du stagiaire DOIVENT passer sur l'implémentation correcte.
            String cpCorrect = tooling + File.pathSeparator + classesCorrect + File.pathSeparator + classesTest;
            ProcessResult runCorrect = toolkit.runJUnit(classesTest, cpCorrect, testClasses);
            if (runCorrect.timedOut()) return AbstractTestChecker.timeout(runCorrect);
            if (runCorrect.exitCode() != 0) {
                return CheckResult.fail(
                    "Vos tests ne passent pas sur une implémentation correcte. "
                        + "Vérifiez le premier échec ou l’absence de test.\n"
                        + runCorrect.stdout(),
                    "Vérifiez vos valeurs attendues "
                        + "et la présence d’au moins une méthode @Test.");
            }

            // 4. Les tests du stagiaire DOIVENT échouer (tuer) sur chaque mutant.
            List<String> mutantIds = sousDossiers(mutantsRoot);
            if (mutantIds.isEmpty()) return CheckResult.error("Aucun mutant dans cet exercice.");
            List<String> survivants = new ArrayList<>();
            for (String mid : mutantIds) {
                Path classesMut = build.resolve("classes-mut-" + mid);
                ProcessResult comMut = toolkit.compile(List.of(mutantsRoot.resolve(mid)), classesMut, tooling);
                if (comMut.exitCode() != 0) {
                    return CheckResult.error("Le mutant « " + mid + " » ne compile pas "
                        + "(problème côté exercice) :\n" + CompileChecker.tronquer(comMut.stderr()));
                }
                String cpMut = tooling + File.pathSeparator + classesMut + File.pathSeparator + classesTest;
                ProcessResult runMut = toolkit.runJUnit(classesTest, cpMut, testClasses);
                if (runMut.timedOut()) return AbstractTestChecker.timeout(runMut);
                if (runMut.exitCode() == 2) return CheckResult.fail("Aucun test exécuté pour " + mid + ".",
                    "Vérifiez les annotations et conditions de vos tests.");
                if (runMut.exitCode() == 0) {
                    survivants.add(mid); // aucun test n'a détecté ce mutant : il survit
                }
            }

            int total = mutantIds.size();
            int tues = total - survivants.size();
            if (survivants.isEmpty()) {
                return CheckResult.ok();
            }
            return CheckResult.fail(
                tues + "/" + total + " mutants détectés. Mutants non détectés (vos tests les laissent "
                    + "passer) : " + String.join(", ", survivants) + ".",
                "Ajoutez des cas de test qui distinguent une implémentation correcte d'une implémentation "
                    + "erronée. Essayez les valeurs limites.");
        } catch (JavaToolkit.StoppedBeforeVerdictException e) {
            return AbstractTestChecker.stopped("Vos tests", e);
        } catch (IOException e) {
            return CheckResult.error("Échec technique du MutationChecker : " + e.getMessage());
        }
    }

    /** Liste triée des sous-dossiers directs de {@code root} (un par mutant). */
    private static List<String> sousDossiers(Path root) throws IOException {
        if (!Files.isDirectory(root)) return List.of();
        try (Stream<Path> s = Files.list(root)) {
            return s.filter(Files::isDirectory)
                .map(p -> p.getFileName().toString())
                .sorted()
                .toList();
        }
    }
}
