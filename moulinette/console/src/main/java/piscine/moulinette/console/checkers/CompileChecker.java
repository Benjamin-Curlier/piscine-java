package piscine.moulinette.console.checkers;

import piscine.moulinette.framework.CheckResult;
import piscine.moulinette.framework.Checker;
import piscine.moulinette.framework.CheckerContext;
import piscine.moulinette.runner.ProcessResult;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Compile le code stagiaire (sans les tests). Premier gardien de la chaîne. */
public final class CompileChecker implements Checker {

    private final JavaToolkit toolkit;

    public CompileChecker(JavaToolkit toolkit) { this.toolkit = toolkit; }

    @Override public String id() { return "compile"; }

    /**
     * Inactif sur les exos « écriture de tests » : il n'y a pas de code stagiaire à compiler
     * (l'impl est fournie correcte), et le {@link MutationChecker} porte le diagnostic de
     * compilation du fichier de test du stagiaire.
     */
    @Override public boolean appliesTo(CheckerContext ctx) { return !MutationChecker.estEcritureDeTests(ctx); }

    @Override
    public CheckResult check(CheckerContext ctx) {
        Path mainSrc = ctx.renduPath().resolve("starter/src/main/java");
        Path out = ctx.renduPath().resolve(".piscine/build/classes-main");
        try {
            ProcessResult r = toolkit.compile(List.of(mainSrc), out, toolkit.toolingClasspath());
            if (r.timedOut()) return CheckResult.error("Délai dépassé pendant la compilation.");
            if (r.exitCode() == 0) return CheckResult.ok();
            return CheckResult.fail(
                "Votre code ne compile pas :\n" + tronquer(r.stderr()),
                "Corrigez les erreurs de compilation ci-dessus avant de continuer.");
        } catch (IOException e) {
            return CheckResult.error("Échec technique de la compilation : " + e.getMessage());
        }
    }

    static String tronquer(String s) {
        String[] lignes = s.split("\n");
        if (lignes.length <= 30) return s;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 30; i++) sb.append(lignes[i]).append('\n');
        sb.append("… (").append(lignes.length - 30).append(" lignes de plus)");
        return sb.toString();
    }
}
