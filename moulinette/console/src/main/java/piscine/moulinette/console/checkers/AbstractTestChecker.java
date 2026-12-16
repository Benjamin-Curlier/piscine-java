package piscine.moulinette.console.checkers;

import piscine.moulinette.framework.CheckResult;
import piscine.moulinette.framework.Checker;
import piscine.moulinette.framework.CheckerContext;
import piscine.moulinette.runner.ProcessResult;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Base des Checkers de test : compile le code stagiaire + les sources de test, puis exécute
 * via JUnit les classes du jeu de tests ciblé. Chaque sous-classe précise quel répertoire de
 * test sélectionner et lesquels compiler (pour les utilitaires partagés).
 */
abstract class AbstractTestChecker implements Checker {

    protected final JavaToolkit toolkit;

    protected AbstractTestChecker(JavaToolkit toolkit) { this.toolkit = toolkit; }

    /** Sous-dossier (relatif à exerciseRefPath) dont les classes seront SÉLECTIONNÉES à l'exécution. */
    protected abstract Path selectedTestDir(CheckerContext ctx);

    /** Sous-dossiers (relatifs à exerciseRefPath) à COMPILER (inclut les utilitaires partagés). */
    protected abstract List<Path> compiledTestDirs(CheckerContext ctx);

    /** Nom lisible du jeu de tests, pour les messages. */
    protected abstract String label();

    /**
     * Vrai si l'absence de classe de test sélectionnée doit être tolérée (jeu de tests optionnel).
     * Par défaut {@code false} : un jeu de tests vide est une erreur (cas des tests publics, obligatoires).
     * Les tests privés, optionnels (cf. {@code format-exercice.md} §2), surchargent à {@code true}.
     */
    protected boolean optionalWhenEmpty() { return false; }

    @Override
    public CheckResult check(CheckerContext ctx) {
        Path mainSrc = ctx.renduPath().resolve("starter/src/main/java");
        String tag = id();
        Path classesMain = ctx.renduPath().resolve(".piscine/build/" + tag + "/classes-main");
        Path classesTest = ctx.renduPath().resolve(".piscine/build/" + tag + "/classes-test");
        String tooling = toolkit.toolingClasspath();
        try {
            ProcessResult comMain = toolkit.compile(List.of(mainSrc), classesMain, tooling);
            if (comMain.timedOut()) return CheckResult.error("Délai dépassé pendant la compilation.");
            if (comMain.exitCode() != 0) {
                return CheckResult.fail("Le code ne compile pas, impossible de lancer les " + label() + ".",
                    "Vérifiez d’abord que votre code compile (checker `compile`).");
            }
            String cpCompileTests = tooling + File.pathSeparator + classesMain;
            ProcessResult comTest = toolkit.compile(compiledTestDirs(ctx), classesTest, cpCompileTests);
            if (comTest.timedOut()) return CheckResult.error("Délai dépassé pendant la compilation des " + label() + ".");
            if (comTest.exitCode() != 0) {
                // Les tests de référence compilent avec la solution (vérifié en CI) : seul le code
                // du stagiaire peut les empêcher de compiler (nom, paramètres ou type de retour).
                return CheckResult.fail("Les " + label() + " ne compilent pas avec votre code :\n"
                        + CompileChecker.tronquer(comTest.stderr()),
                    "Vérifiez le nom, les paramètres et le type de retour demandés par le sujet "
                        + "pour chaque classe et chaque méthode.");
            }
            List<String> select = FqcnExtractor.fqcnsUnder(ctx.exerciseRefPath().resolve(selectedTestDir(ctx)));
            if (select.isEmpty()) {
                return optionalWhenEmpty()
                    ? CheckResult.ok()
                    : CheckResult.error("Aucune classe de test trouvée pour les " + label() + ".");
            }
            String runCp = tooling + File.pathSeparator + classesMain + File.pathSeparator + classesTest;
            ProcessResult run = toolkit.runJUnit(classesTest, runCp, select);
            if (run.timedOut()) return timeout(run);
            if (run.success()) return CheckResult.ok();
            if (run.exitCode() == 2) return CheckResult.error("Aucun test actif dans les " + label() + ".");
            return CheckResult.fail(
                "Des " + label() + " ont échoué.\n" + run.stdout(),
                "Reproduisez le premier cas qui échoue, puis comparez le résultat avec la consigne.");
        } catch (JavaToolkit.StoppedBeforeVerdictException e) {
            return stopped("Les " + label(), e);
        } catch (IOException e) {
            return CheckResult.error("Échec technique sur les " + label() + " : " + e.getMessage());
        }
    }

    static CheckResult timeout(ProcessResult result) {
        return CheckResult.fail(result.stderr().lines().findFirst().orElse("Délai dépassé."),
            "Vérifiez la condition d’arrêt de vos boucles et les éventuelles attentes de saisie.");
    }

    /** Le code testé a arrêté la JVM de test : c'est un échec du rendu, pas une panne de l'outil. */
    static CheckResult stopped(String tests, JavaToolkit.StoppedBeforeVerdictException e) {
        String details = e.details().isBlank() ? "" : "\n" + e.details().strip();
        return CheckResult.fail(tests + " se sont arrêtés avant leur verdict : votre code a arrêté Java "
                + "(appel à System.exit, mémoire épuisée ou plantage)." + details,
            "Retirez les appels à System.exit et vérifiez qu’aucune boucle ne remplit la mémoire sans fin.");
    }
}
