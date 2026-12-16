package piscine.moulinette.gui;

import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import piscine.moulinette.console.ateliers.Assessment;
import piscine.moulinette.console.commands.CommandResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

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

    @Test void leDiagnosticSuitLaFicheEtNonLeGroupe() throws IOException {
        var failure = CommandResult.ok("Exo 1.1.1  ✓ OK\nExo 1.1.2  ÉCHEC\nExo 1.1.3  À FAIRE");
        for (int i = 0; i < 2; i++) {
            guide.observe("1.1.1", "submit 1.1", failure);
            guide.observe("1.1.2", "submit 1.1", failure);
            guide.observe("1.1.3", "submit 1.1", failure);
        }
        guide.observe("atelier-9", "atelier 9 demarrer", CommandResult.error("port occupé"));
        assertThat(guide.snapshot().blocks()).containsOnlyKeys("1.1.2").containsEntry("1.1.2", 2);
        guide.observe("1.1.2", "submit 1.1", CommandResult.ok("Exo 1.1.2  ✓ OK"));
        assertThat(guide.snapshot().blocks()).isEmpty();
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
