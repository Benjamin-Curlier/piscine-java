package piscine.moulinette.gui;

import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class NotebookTest {
    @TempDir Path temp;
    private static final LocalDate START = LocalDate.of(2027, 1, 4);

    @BeforeEach void content() throws IOException {
        Path dir = Files.createDirectories(temp.resolve("ateliers"));
        Files.writeString(dir.resolve("indices.json"), """
            {"1.1.1":["observer","chercher","appliquer"]}
            """);
        Files.writeString(dir.resolve("revisions.json"), """
            [{"id":"r1-1","step":1,"title":"Essai","prompt":"Que vaut ce calcul ?","code":"1 + 1",
              "choices":["1","2","3"],"answer":1,"why":"Justification privée","lesson":"1.1.1"}]
            """);
    }

    private Notebook at(int day) throws IOException {
        var clock = Clock.fixed(START.plusDays(day).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        return new Notebook(temp, temp.resolve("stagiaire"), clock);
    }

    private Notebook.Feedback answer(int day, int value, int attempt) throws IOException {
        return (Notebook.Feedback) at(day).apply(new Notebook.Action("review", "r1-1", value, attempt));
    }

    @Test void pasDeSolutionNiIndiceAvantLaDemande() throws IOException {
        String data = new Gson().toJson(at(0).snapshot());
        assertThat(data).contains("Que vaut ce calcul").doesNotContain("Justification privée", "answer", "observer");
    }

    @Test void indicesSuccessifsConservesAuRedemarrage() throws IOException {
        var first = new Notebook.Action("hint", "1.1.1", 1, null);
        var book = at(0);
        assertThatThrownBy(() -> book.apply(new Notebook.Action("hint", "1.1.1", 3, null)))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(book.apply(first)).isEqualTo(List.of("observer"));
        assertThat(book.apply(first)).isEqualTo(List.of("observer"));
        assertThat(book.apply(new Notebook.Action("hint", "1.1.1", 2, null)))
            .isEqualTo(List.of("observer", "chercher"));
        assertThat(at(1).snapshot().hints().get("1.1.1")).containsExactly("observer", "chercher");
    }

    @Test void rappelDuJourEtIntervallesCroissants() throws IOException {
        var one = answer(0, 1, 0);
        assertThat(one.ok()).isTrue();
        assertThat(one.why()).isEqualTo("Justification privée");
        assertThat(one.review().due()).isEqualTo("2027-01-05");
        assertThat(answer(0, 1, 1).review().level()).isEqualTo(1);
        assertThat(answer(1, 1, 2).review().due()).isEqualTo("2027-01-08");
        assertThat(answer(4, 1, 3).review().due()).isEqualTo("2027-01-15");
        assertThat(answer(11, 1, 4).review().due()).isEqualTo("2027-01-29");
        assertThat(answer(25, 1, 5).review().due()).isEqualTo("2027-02-28");
        assertThat(answer(55, 1, 6).review().level()).isEqualTo(5);
    }

    @Test void erreurARetravaillerSansAttendreUneNouvelleSemaine() throws IOException {
        answer(0, 1, 0);
        answer(1, 1, 1);
        var bad = answer(2, 0, 2);
        assertThat(bad.ok()).isFalse();
        assertThat(bad.review().level()).isZero();
        assertThat(bad.review().due()).isEqualTo("2027-01-06");
        var again = answer(2, 1, 3);
        assertThat(again.review().due()).isEqualTo("2027-01-07");
        assertThat(again.review().correct()).isEqualTo(3);
    }

    @Test void deuxOngletsNeComptentPasDeuxTentatives() throws IOException {
        answer(0, 1, 0);
        assertThatThrownBy(() -> answer(0, 0, 0)).isInstanceOf(Notebook.StaleAttempt.class);
        assertThat(at(0).snapshot().reviews().get("r1-1").attempts()).isEqualTo(1);
    }

    @Test void memoriserLeMeilleurScoreEtLeDernier() throws IOException {
        at(0).apply(new Notebook.Action("game", "cale", 4, 0));
        at(1).apply(new Notebook.Action("game", "cale", 2, 1));
        assertThat(at(2).snapshot().games().get("cale")).isEqualTo(new Notebook.Round(2, 4, 2, "2027-01-05"));
        assertThatThrownBy(() -> at(1).apply(new Notebook.Action("game", "cale", 7, 2)))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> answer(0, -1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> at(1).apply(new Notebook.Action("hint", "x", 1, 0)))
            .isInstanceOf(java.util.NoSuchElementException.class);
    }

    @Test void unContenuAbimeNeBloquePasLeCarnet() throws IOException {
        Path revisions = temp.resolve("ateliers/revisions.json");
        String complete = Files.readString(revisions);
        Files.writeString(revisions, complete.substring(0, 40));
        var book = at(0);
        assertThat(book.snapshot().cards()).isEmpty();
        assertThat(book.snapshot().warnings()).anyMatch(w -> w.contains("revisions.json")).anyMatch(w -> w.contains("ZIP"));
        assertThat(book.apply(new Notebook.Action("hint", "1.1.1", 1, null))).isEqualTo(List.of("observer"));

        Files.writeString(revisions, complete);
        Files.writeString(temp.resolve("ateliers/indices.json"), "{\"1.1.1\":null}");
        var other = at(0);
        assertThat(other.snapshot().hints()).isEmpty();
        assertThat(other.warnings()).anyMatch(w -> w.contains("indices.json"));
        assertThat(((Notebook.Feedback) other.apply(new Notebook.Action("review", "r1-1", 1, 0))).ok()).isTrue();

        Files.writeString(temp.resolve("ateliers/indices.json"), "");
        Files.writeString(revisions, "[{\"id\":\"r1-2\",\"prompt\":\"?\",\"choices\":[\"a\"],\"answer\":3,\"why\":\"\"}]");
        assertThat(at(0).warnings()).hasSize(3);
        assertThat(at(0).snapshot().cards()).isEmpty();
    }

    @Test void leCarnetGardeLesDroitsHabituelsDuDossier() throws IOException {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        at(0).apply(new Notebook.Action("hint", "1.1.1", 1, null));
        Path file = temp.resolve("stagiaire/.piscine/carnet-v1.json");
        Path probe = Files.createFile(file.resolveSibling("temoin.json"));
        assertThat(Files.getPosixFilePermissions(file)).isEqualTo(Files.getPosixFilePermissions(probe));
        var chosen = PosixFilePermissions.fromString("rw-r-----");
        Files.setPosixFilePermissions(file, chosen);
        at(0).apply(new Notebook.Action("hint", "1.1.1", 2, null));
        assertThat(Files.getPosixFilePermissions(file)).isEqualTo(chosen);
    }

    @Test void unCarnetIllisibleNestJamaisRemplace() throws IOException {
        Path file = temp.resolve("stagiaire/.piscine/carnet-v1.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "incomplet");
        assertThatThrownBy(() -> answer(1, 1, 0)).isInstanceOf(IOException.class)
            .hasMessageContaining("renommez-le").hasMessageNotContaining("formateur");
        assertThat(Files.readString(file)).isEqualTo("incomplet");
    }
}
