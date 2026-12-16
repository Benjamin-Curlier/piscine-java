package piscine.moulinette.console.checkers;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

import java.time.Duration;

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
    void messageJUnitAvantAttenduEtObtenu() {
        Throwable failure = catchThrowable(() -> org.junit.jupiter.api.Assertions.assertEquals("Aube\n17\n",
            "Aube\n10\n", "Respectez l’ordre des lignes et le coût de 3 unités."));
        String text = TestLauncher.describe("réserve", failure);
        assertThat(text)
            .startsWith("✗ réserve\n   Respectez l’ordre des lignes et le coût de 3 unités.\n   attendu : \"Aube\\n17\\n\"\n")
            .contains("obtenu  : \"Aube\\n10\\n\"", "ligne 2, colonne 2")
            .doesNotContain("==>", "expected:", "but was");

        Throwable condition = catchThrowable(() -> org.junit.jupiter.api.Assertions.assertTrue(false,
            "Location doit désigner la tâche créée."));
        assertThat(TestLauncher.describe("adresse", condition))
            .isEqualTo("✗ adresse\n   Location doit désigner la tâche créée.\n   attendu : true\n   obtenu  : false\n");

        Throwable plain = catchThrowable(() -> org.junit.jupiter.api.Assertions.assertEquals(3, 4));
        assertThat(TestLauncher.describe("compte", plain)).isEqualTo("✗ compte\n   attendu : 3\n   obtenu  : 4\n");
    }

    @Test
    void repliSurLeMessageSansValeurStructuree() {
        assertThat(TestLauncher.describe("nom", new AssertionError("Entrez un nom.")))
            .isEqualTo("✗ nom\n   a échoué : AssertionError — Entrez un nom.\n");
        assertThat(TestLauncher.describe("nom", new AssertionError()))
            .isEqualTo("✗ nom\n   a échoué : AssertionError\n");
    }

    @Test
    void sansMessageUneFlecheDansLaValeurNEstPasUnMessage() {
        Throwable failure = catchThrowable(() -> Assertions.assertEquals("Lune\n", "Lune ==> x\n"));
        assertThat(TestLauncher.describe("lune", failure)).isEqualTo("""
            ✗ lune
               attendu : "Lune\\n"
               obtenu  : "Lune ==> x\\n"
               Première différence, ligne 1, colonne 5. Attendu un saut de ligne (\\n), obtenu une espace.
            """);

        Throwable nullMessage = catchThrowable(() -> Assertions.assertEquals(1, 2, (String) null));
        assertThat(TestLauncher.describe("compte", nullMessage)).isEqualTo("✗ compte\n   attendu : 1\n   obtenu  : 2\n");
    }

    @Test
    void leMessageGardeSesFlechesEtSesLignes() {
        Throwable arrow = catchThrowable(() -> Assertions.assertEquals(1, 2, "Format : a ==> b"));
        assertThat(TestLauncher.describe("format", arrow))
            .isEqualTo("✗ format\n   Format : a ==> b\n   attendu : 1\n   obtenu  : 2\n");

        Throwable lines = catchThrowable(() -> Assertions.assertEquals(1, 2, "Ligne un\nLigne deux"));
        assertThat(TestLauncher.describe("lignes", lines))
            .isEqualTo("✗ lignes\n   Ligne un\n   Ligne deux\n   attendu : 1\n   obtenu  : 2\n");

        Throwable bracket = catchThrowable(() -> Assertions.assertEquals(1, 2, "[Bonus] Ajoutez un point."));
        assertThat(TestLauncher.describe("bonus", bracket))
            .isEqualTo("✗ bonus\n   [Bonus] Ajoutez un point.\n   attendu : 1\n   obtenu  : 2\n");

        Throwable array = catchThrowable(() -> Assertions.assertArrayEquals(new int[]{1, 2}, new int[]{1, 3},
            "Ordre : 1 ==> 2"));
        assertThat(TestLauncher.describe("tableau", array))
            .isEqualTo("✗ tableau\n   Ordre : 1 ==> 2\n   attendu : 2\n   obtenu  : 3\n");
    }

    @Test
    void descriptionAssertJAvecFleche() {
        Throwable condition = catchThrowable(() -> assertThat(false).as("x ==> y").isTrue());
        assertThat(TestLauncher.describe("condition", condition))
            .isEqualTo("✗ condition\n   x ==> y\n   attendu : true\n   obtenu  : false\n");

        Throwable text = catchThrowable(() -> assertThat("a").as("Première ligne\nseconde ==> ligne").isEqualTo("b"));
        assertThat(TestLauncher.describe("texte", text))
            .startsWith("✗ texte\n   Première ligne\n   seconde ==> ligne\n   attendu : \"b\"\n   obtenu  : \"a\"\n");
    }

    @Test
    void exceptionAttendue() {
        Throwable other = catchThrowable(() -> Assertions.assertThrows(IllegalArgumentException.class,
            () -> { throw new NullPointerException(); }, "Refusez un titre vide."));
        assertThat(TestLauncher.describe("titre vide", other)).isEqualTo("""
            ✗ titre vide
               Refusez un titre vide.
               attendu : class java.lang.IllegalArgumentException
               obtenu  : class java.lang.NullPointerException
            """);

        Throwable none = catchThrowable(() -> Assertions.assertThrows(IllegalArgumentException.class,
            () -> { }, "Refusez un titre vide."));
        assertThat(TestLauncher.describe("titre vide", none)).isEqualTo("""
            ✗ titre vide
               Refusez un titre vide.
               a échoué : AssertionFailedError — Expected java.lang.IllegalArgumentException to be thrown, \
            but nothing was thrown.
            """);
    }

    @Test
    void delaiDepasseAvecMessage() {
        Throwable failure = catchThrowable(() -> Assertions.assertTimeoutPreemptively(Duration.ofMillis(10),
            () -> Thread.sleep(5_000), "Évitez la boucle infinie."));
        assertThat(TestLauncher.describe("boucle", failure))
            .isEqualTo("✗ boucle\n   Évitez la boucle infinie.\n   a échoué : AssertionFailedError — "
                + "execution timed out after 10 ms\n");
    }
}
