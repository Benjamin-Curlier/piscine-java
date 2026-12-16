package piscine.moulinette.console.trigger;

import piscine.moulinette.console.workspace.ExerciseCatalog;
import piscine.moulinette.console.workspace.ExerciseEntry;
import piscine.moulinette.console.workspace.SousGroupe;
import piscine.moulinette.console.workspace.StudentSources;
import piscine.moulinette.framework.CheckResult;
import piscine.moulinette.framework.Checker;
import piscine.moulinette.framework.CheckerContext;
import piscine.moulinette.framework.EvaluationReport;
import piscine.moulinette.reports.ReportGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lance la moulinette sur un sous-groupe d'exercices.
 *
 * <p>Les exercices sont évalués dans l'ordre de difficulté croissante (position).
 * <strong>Tous</strong> les exercices du groupe sont évalués et rapportés — le stagiaire voit
 * l'ensemble des résultats — mais la <em>progression</em> reste séquentielle : seuls les exos
 * réussis sans interruption depuis le début du groupe sont validés.
 */
public interface MoulinetteRunner {

    GroupReport runGroup(String sousGroupeId, Path repoRoot);

    record GroupReport(String sousGroupeId, List<ExoOutcome> outcomes, boolean tousReussis, Path reportPath) {}

    enum Outcome {
        TODO("À FAIRE"), FAIL("✗ ÉCHEC"),
        ERROR("ERREUR TECHNIQUE — relancez la vérification ; si elle persiste, signalez-la"),
        PENDING("Tests réussis — terminez d’abord les exercices précédents du groupe"), OK("✓ OK");

        final String label;
        Outcome(String label) { this.label = label; }
    }

    record ExoOutcome(String exoId, Outcome status, String message) {
        public ExoOutcome(String id, boolean ok, String message) {
            this(id, ok ? Outcome.OK : Outcome.FAIL, message);
        }

        public boolean ok() { return status == Outcome.OK || status == Outcome.PENDING; }
        public String label() { return status.label; }
    }

    /**
     * Implémentation par défaut : exécute une liste de {@link Checker} sur chaque exercice du groupe,
     * écrit un rapport Markdown horodaté listant <strong>tous</strong> les exercices, et valide la
     * progression jusqu'au premier exercice en échec (gating séquentiel).
     */
    final class Default implements MoulinetteRunner {
        private static final Logger LOG = LoggerFactory.getLogger(Default.class);
        private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss-SSS");

        private final ExerciseCatalog catalog;
        private final List<Checker> checkers;
        private final Path reportsDir;

        public Default(ExerciseCatalog catalog, List<Checker> checkers, Path reportsDir) {
            this.catalog = catalog;
            this.checkers = List.copyOf(checkers);
            this.reportsDir = reportsDir;
        }

        @Override
        public GroupReport runGroup(String sgId, Path repoRoot) {
            SousGroupe sg = catalog.sousGroupe(sgId);
            List<ExoOutcome> outcomes = new ArrayList<>();
            boolean previousPassed = true;
            for (ExerciseEntry e : sg.exercices()) {
                Path renduDir = repoRoot.resolve("exercises").resolve(e.exerciseDir().getFileName());
                if (StudentSources.untouched(e, renduDir)) {
                    var todo = new CheckResult(CheckResult.Status.TODO, List.of(), List.of());
                    ecrireRapportExo(renduDir, e.id(), Map.of("preparation", todo));
                    outcomes.add(new ExoOutcome(e.id(), Outcome.TODO, ""));
                    previousPassed = false;
                    continue;
                }
                nettoyerBuildDir(renduDir);
                Map<String, CheckResult> parChecker = new LinkedHashMap<>();
                Outcome status = previousPassed ? Outcome.OK : Outcome.PENDING;
                StringBuilder msg = new StringBuilder();
                CheckerContext ctx = new CheckerContext(e.id(), renduDir, e.exerciseDir());
                for (Checker checker : checkers) {
                    if (!checker.appliesTo(ctx)) continue;
                    CheckResult result = checker.check(ctx);
                    if (result == null) result = CheckResult.error("Le contrôle n’a renvoyé aucun résultat.");
                    if (result.status() != CheckResult.Status.OK && !checker.isBlocking()) {
                        result = new CheckResult(CheckResult.Status.ADVICE, result.messages(), result.suggestions());
                    }
                    parChecker.put(checker.id(), result);
                    if (result.status() == CheckResult.Status.OK) continue;
                    msg.append(String.join("\n", result.messages())).append('\n');
                    for (String suggestion : result.suggestions()) msg.append(suggestion).append('\n');
                    if (result.status() != CheckResult.Status.ADVICE) {
                        status = result.status() == CheckResult.Status.ERROR ? Outcome.ERROR : Outcome.FAIL;
                        previousPassed = false;
                        break;
                    }
                }
                ecrireRapportExo(renduDir, e.id(), parChecker);
                outcomes.add(new ExoOutcome(e.id(), status, msg.toString()));
            }
            boolean tousReussis = outcomes.stream().allMatch(ExoOutcome::ok);
            Path report = writeReport(sgId, outcomes, tousReussis);
            persisterProgression(repoRoot, outcomes);
            return new GroupReport(sgId, outcomes, tousReussis, report);
        }

        /**
         * Merge les exos validés dans {@code .piscine/progress.json} ({@code {"1.1.1": true}}).
         * Un exo validé ne redevient jamais non-validé (la GUI lit ce fichier pour le
         * tableau de bord). Format plat, écrit à la main comme le reste des rapports.
         */
        private void persisterProgression(Path repoRoot, List<ExoOutcome> outcomes) {
            try {
                Path file = repoRoot.resolve(".piscine/progress.json");
                java.util.Set<String> valides = new java.util.TreeSet<>(lireProgression(file));
                // Progression séquentielle : on ne valide que le préfixe d'exos réussis sans
                // interruption. Un exo réussi « en avance » (après un échec plus tôt dans le
                // groupe) n'est pas encore débloqué — il le sera quand l'échec sera corrigé.
                for (ExoOutcome o : outcomes) {
                    if (!o.ok()) break;
                    valides.add(o.exoId());
                }
                Files.createDirectories(file.getParent());
                StringBuilder sb = new StringBuilder("{\n");
                var it = valides.iterator();
                while (it.hasNext()) {
                    sb.append("  \"").append(it.next()).append("\": true");
                    if (it.hasNext()) sb.append(',');
                    sb.append('\n');
                }
                sb.append("}\n");
                Files.writeString(file, sb.toString());
            } catch (IOException e) {
                throw new UncheckedIOException("Impossible d’enregistrer la progression", e);
            }
        }

        /** Ids d'exos marqués {@code true} dans le fichier de progression (absent ⇒ vide). */
        public static java.util.Set<String> lireProgression(Path file) {
            java.util.Set<String> valides = new java.util.TreeSet<>();
            try {
                if (!Files.isRegularFile(file)) return valides;
                var m = java.util.regex.Pattern.compile("\"([^\"]+)\"\\s*:\\s*true")
                    .matcher(Files.readString(file));
                while (m.find()) valides.add(m.group(1));
            } catch (IOException ignore) { }
            return valides;
        }

        private void nettoyerBuildDir(Path renduDir) {
            Path build = renduDir.resolve(".piscine/build");
            if (Files.isDirectory(build)) {
                try (var walk = Files.walk(build)) {
                    walk.sorted(java.util.Comparator.reverseOrder())
                        .forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignore) { } });
                } catch (IOException ignore) { }
            }
        }

        private void ecrireRapportExo(Path renduDir, String exoId, Map<String, CheckResult> parChecker) {
            try {
                Path dir = renduDir.resolve(".piscine/reports");
                Files.createDirectories(dir);
                var report = new EvaluationReport(exoId, parChecker);
                var gen = new ReportGenerator();
                Files.writeString(dir.resolve(exoId + ".md"), gen.toMarkdown(report));
                Files.writeString(dir.resolve(exoId + ".json"), gen.toJson(report));
            } catch (IOException e) {
                throw new UncheckedIOException("Impossible d’enregistrer le rapport de " + exoId, e);
            }
        }

        private Path writeReport(String sgId, List<ExoOutcome> outcomes, boolean tousReussis) {
            try {
                Files.createDirectories(reportsDir);
                Path out = reportsDir.resolve(sgId + "-" + LocalDateTime.now().format(TS) + ".md");
                StringBuilder sb = new StringBuilder();
                sb.append("# Rapport moulinette — sous-groupe ").append(sgId).append("\n\n");
                for (ExoOutcome o : outcomes) {
                    sb.append("## Exo ").append(o.exoId()).append(" — ")
                      .append(o.label()).append("\n\n");
                    if (!o.message().isBlank()) {
                        sb.append("```\n").append(o.message()).append("```\n\n");
                    }
                }
                if (tousReussis) {
                    sb.append("> Groupe complet. Tous les exercices passent.\n");
                } else {
                    sb.append("> Enregistrez votre travail puis relancez `submit " + sgId + "`. "
                            + "La validation suit l’ordre des exercices de ce groupe.\n");
                }
                Files.writeString(out, sb.toString());
                LOG.info("Rapport écrit : {}", out);
                return out;
            } catch (IOException ioe) {
                throw new UncheckedIOException("écriture du rapport échouée", ioe);
            }
        }
    }
}
