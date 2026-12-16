package piscine.moulinette.gui;

import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import piscine.moulinette.console.ateliers.Assessment;
import piscine.moulinette.console.ConsoleSession;
import piscine.moulinette.console.Mode;
import piscine.moulinette.console.commands.CommandRegistry;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.console.git.GitClient;
import piscine.moulinette.console.git.GitResult;
import piscine.moulinette.console.git.RefUpdate;
import piscine.moulinette.console.repl.ReplContext;
import piscine.moulinette.console.trigger.MoulinetteRunner;
import piscine.moulinette.console.trigger.MoulinetteRunner.ExoOutcome;
import piscine.moulinette.console.trigger.MoulinetteRunner.GroupReport;
import piscine.moulinette.console.trigger.MoulinetteRunner.Outcome;
import piscine.moulinette.console.trigger.SubmissionTrigger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OfflineGuideTest {
    @TempDir Path temp;
    private Path content;
    private Path workspace;
    private OfflineGuide guide;

    @BeforeEach void setup() throws IOException {
        content = Files.createDirectories(temp.resolve("distribution"));
        workspace = Files.createDirectories(temp.resolve("espace"));
        Path base = Files.createDirectories(content.resolve("ateliers/autonomie"));
        String unit = """
            {"skill":"Calcul","focus":"Résultat","tip":"Lis","repair":"Trace","course":"1-2","drills":[
              {"prompt":"Premier","code":"20-3","answers":["17"],"why":"Une soustraction."},
              {"prompt":"Deuxième","code":"2+1","answers":["3","trois"],"why":"Une addition."},
              {"prompt":"Troisième","code":"2*2","answers":["4"],"why":"Un produit."}]}
            """;
        Files.writeString(base.resolve("guide.json"), "[" + String.join(",", Collections.nCopies(9, unit)) + "]");
        for (int i = 1; i <= 9; i++) {
            Path folder = Files.createDirectories(base.resolve("epreuve-" + i));
            Files.writeString(folder.resolve("sujet.md"), "# Examen " + i);
        }
        guide = new OfflineGuide(content, workspace);
    }

    private OfflineGuide.Feedback answer(int attempt, String value) throws IOException {
        return (OfflineGuide.Feedback) guide.apply(new OfflineGuide.Action("drill", 1, attempt, value));
    }

    @Test void pasDeSolutionAvantEssaiEtRepriseEntreSessions() throws IOException {
        assertThat(guide.snapshot().solo()).isTrue();
        assertThat(new Gson().toJson(guide.snapshot())).doesNotContain("soustraction", "trois", "answers");
        assertThat(answer(0, "mon texte personnel").ok()).isFalse();
        assertThat(answer(1, " TROIS ").ok()).isTrue();
        assertThat(answer(2, "4").practice().best()).isEqualTo(2);
        assertThat(answer(3, "8").practice().streak()).isZero();
        guide.apply(new OfflineGuide.Action("mode", null, null, "accompagne"));
        var next = new OfflineGuide(content, workspace).snapshot();
        assertThat(next.solo()).isFalse();
        assertThat(next.stages().getFirst().prompt()).isEqualTo("Deuxième");
        assertThat(next.stages().getFirst().practice()).isEqualTo(new OfflineGuide.Practice(4, 2, 0, 2));
        assertThat(next.stages().get(1).practice().attempts()).isZero();
        assertThat(Files.readString(workspace.resolve(".piscine/autonomie-v1.json"))).doesNotContain("personnel", "TROIS");
    }

    @Test void deuxOngletsNePeuventPasValiderLaMemeQuestion() throws IOException {
        answer(0, "17");
        assertThatThrownBy(() -> answer(0, "17")).isInstanceOf(Notebook.StaleAttempt.class);
        assertThatThrownBy(() -> answer(1, "  ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> guide.apply(new OfflineGuide.Action("drill", 10, 0, "1")))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> guide.apply(new OfflineGuide.Action("grade", 1, 0, "true")))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(guide.snapshot().stages().getFirst().practice().attempts()).isEqualTo(1);
    }

    /** Sortie réelle de {@code submit 1.1}, mise en forme par la console à partir des résultats donnés. */
    private CommandResult submit(Outcome first, Outcome second, Outcome third) {
        MoulinetteRunner runner = (group, root) -> new GroupReport(group, List.of(
            new ExoOutcome("1.1.1", first, first == Outcome.FAIL ? "Première différence, ligne 1.\n" : ""),
            new ExoOutcome("1.1.2", second, ""), new ExoOutcome("1.1.3", third, "")), false, root.resolve("rapport.md"));
        GitClient git = new GitClient() {
            @Override public GitResult run(Path repo, List<String> args) { return new GitResult(0, "", ""); }
            @Override public String currentBranch(Path repo) { return "rendu/1.1"; }
            @Override public List<RefUpdate> lastPushRefs(Path repo) { return List.of(new RefUpdate("refs/heads/rendu/1.1", "", "")); }
        };
        var context = new ReplContext(workspace, git, null, Mode.LOCAL);
        return ConsoleSession.of(context, CommandRegistry.defaults(new SubmissionTrigger(runner))).execute("submit 1.1");
    }

    @Test void leDiagnosticSuitLaFicheEtNonLeGroupe() throws IOException {
        var failure = submit(Outcome.OK, Outcome.FAIL, Outcome.TODO);
        for (int i = 0; i < 2; i++) {
            guide.observe("1.1.1", "submit 1.1", failure);
            guide.observe("1.1.2", "submit 1.1", failure);
            guide.observe("1.1.3", "submit 1.1", failure);
        }
        guide.observe("atelier-9", "atelier 9 demarrer", CommandResult.error("port occupé"));
        assertThat(guide.snapshot().blocks()).containsOnlyKeys("1.1.2").containsEntry("1.1.2", 2);
        guide.observe("1.1.2", "submit 1.1", submit(Outcome.OK, Outcome.OK, Outcome.TODO));
        assertThat(guide.snapshot().blocks()).isEmpty();
    }

    /** Des tests réussis en attente des exercices précédents ne sont pas un essai manqué. */
    @Test void unExerciceReussiEnAttenteNEstPasUnEchec() throws IOException {
        var pending = submit(Outcome.FAIL, Outcome.PENDING, Outcome.TODO);
        assertThat(pending.output()).contains("Exo 1.1.2  Tests réussis");
        for (int i = 0; i < 3; i++) guide.observe("1.1.2", "submit 1.1", pending);
        assertThat(guide.snapshot().blocks()).isEmpty();
        guide.observe("1.1.1", "submit 1.1", pending);
        guide.observe("1.1.2", "submit 1.1", submit(Outcome.OK, Outcome.FAIL, Outcome.TODO));
        assertThat(guide.snapshot().blocks()).containsEntry("1.1.1", 1).containsEntry("1.1.2", 1);
        guide.observe("1.1.2", "submit 1.1", pending);
        guide.observe("1.1.1", "submit 1.1", submit(Outcome.ERROR, Outcome.PENDING, Outcome.TODO));
        assertThat(guide.snapshot().blocks()).containsOnlyKeys("1.1.1").containsEntry("1.1.1", 1);
        assertThat(OfflineGuide.outcome("1.1.2", "Exo 1.1.2  libellé inconnu")).isEmpty();
    }

    @Test void unPaquetPartielNeBloquePasLeLancementNiNeffaceLeCarnet() throws IOException {
        answer(0, "17");
        Path log = workspace.resolve(".piscine/autonomie-v1.json");
        String before = Files.readString(log);
        Files.writeString(content.resolve("ateliers/autonomie/guide.json"), "{");
        var incomplete = new OfflineGuide(content, workspace);
        assertThatThrownBy(incomplete::snapshot).isInstanceOf(IOException.class).hasMessageContaining("ZIP");
        incomplete.observe("atelier-2", "atelier 2", CommandResult.error("Échec"));
        assertThat(Files.readString(log)).isEqualTo(before);
    }

    @Test void nePasEcraserUnProfilIllisible() throws IOException {
        Path file = Files.createDirectories(workspace.resolve(".piscine")).resolve("autonomie-v1.json");
        Files.writeString(file, "{");
        assertThatThrownBy(() -> answer(0, "17")).isInstanceOf(IOException.class);
        assertThat(Files.readString(file)).isEqualTo("{");
    }

    @Test void lesResultatsAbimesRestentRecuperables() throws IOException {
        Path path = Files.createDirectories(workspace.resolve(".piscine/autonomie")).resolve("epreuve-1.json");
        Files.writeString(path, "null");
        assertThat(guide.snapshot().warnings()).hasSize(1);
        assertThat(guide.snapshot().grades()).hasSize(10);
        assertThatThrownBy(() -> new Assessment("../epreuve-1")).isInstanceOf(IllegalArgumentException.class);
        assertThat(Files.readString(path)).isEqualTo("null");
    }
}
