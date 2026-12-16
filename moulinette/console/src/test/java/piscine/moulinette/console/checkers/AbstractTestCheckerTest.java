package piscine.moulinette.console.checkers;

import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Une vraie assertion AssertJ vérifie aussi la représentation multiligne de la fiche. */
class AbstractTestCheckerTest {
    @Test
    void assertionLisible() {
        Throwable failure = catchThrowable(() -> assertThat("").as("La fiche doit être exacte")
            .isEqualTo("=== Fiche membre ===\nNom    : Martin\n"));
        assertThat(TestLauncher.describe("affiche la fiche", failure))
            .contains("✗ affiche la fiche", "La fiche doit être exacte", "attendu : \"=== Fiche membre ===\\nNom",
                "obtenu  : \"\"", "ligne 1, colonne 1", "fin du texte")
            .doesNotContain("MethodSource", "Method.invoke", "tests failed");
    }

    @Test
    void premiereDifferenceCompteLesEspacesEtLesLignes() {
        var failure = new AssertionFailedError(null, "un\r\nNom    :", "un\r\nNom   :");
        assertThat(TestLauncher.describe("colonnes", failure))
            .contains("ligne 2, colonne 7", "une espace", "« : »");
        assertThat(TestLauncher.difference("A\n", "A")).contains("saut de ligne", "fin du texte");
        assertThat(TestLauncher.difference("😃b", "😃\t")).contains("colonne 2", "tabulation");
    }

    @Test
    void exceptionLisible() {
        assertThat(TestLauncher.describe("titre non vide", new NullPointerException("nom")))
            .contains("✗ titre non vide", "a échoué : NullPointerException", "nom")
            .doesNotContain("java.base/");
    }

    @Test
    void repliSurLeMessageSansValeurStructuree() {
        assertThat(TestLauncher.describe("nom", new AssertionError("Entrez un nom.")))
            .contains("Entrez un nom.");
    }
}
