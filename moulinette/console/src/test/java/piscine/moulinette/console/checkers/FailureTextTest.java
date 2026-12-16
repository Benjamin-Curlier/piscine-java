package piscine.moulinette.console.checkers;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Les ateliers ne disposent que du message et du type écrits par Surefire. Pour une même assertion, ils
 * affichent les lignes de la vérification sans Maven, qui lit l’exception elle-même.
 */
@DisplayName("FailureText — mêmes lignes avec ou sans Maven")
class FailureTextTest {
    private static final String MARGIN = "   ";

    @Test
    @DisplayName("le texte relu dans le rapport donne les lignes de TestLauncher")
    void memesLignesQueSansMaven() {
        List<Throwable> failures = List.of(
            catchThrowable(() -> Assertions.assertEquals("Aube\n17\n", "Aube\n10\n", "Respectez l’ordre des lignes.")),
            catchThrowable(() -> Assertions.assertEquals("Lune\n", "Lune ==> x\n")),
            catchThrowable(() -> Assertions.assertEquals(3, 4)),
            catchThrowable(() -> Assertions.assertFalse(true, "Trois espaces ne décrivent aucune tâche")),
            catchThrowable(() -> Assertions.assertArrayEquals(new int[]{1, 2}, new int[]{1, 3}, "Ordre : 1 ==> 2")),
            catchThrowable(() -> Assertions.assertNotEquals(2, 2, "Deux identifiants distincts")),
            catchThrowable(() -> Assertions.fail("Entrez un nom.")),
            catchThrowable(() -> assertThat("").as("La fiche doit être exacte").isEqualTo("=== Fiche membre ===\nNom    : Martin\n")),
            catchThrowable(() -> assertThat("a").as("Première ligne\nseconde ==> ligne").isEqualTo("b")),
            catchThrowable(() -> assertThat("  Lire  ").isEqualTo("Lire")),
            catchThrowable(() -> assertThat(4).isEqualTo(3)),
            catchThrowable(() -> assertThat(false).as("x ==> y").isTrue()),
            new AssertionError(),
            new NullPointerException("Cannot invoke \"String.length()\" because \"s\" is null"));
        for (Throwable failure : failures) {
            String lines = TestLauncher.describe("t", failure).substring("✗ t\n".length());
            assertThat(FailureText.describe(failure.getMessage(), failure.getClass().getName(),
                failure instanceof AssertionError, MARGIN)).as(String.valueOf(failure.getMessage())).isEqualTo(lines);
        }
    }

    @Test
    @DisplayName("un texte JUnit sans caractère invisible reste sans guillemets : son type n’est pas connu")
    void texteSimpleSansGuillemets() {
        assertThat(FailureText.describe("expected: <longue> but was: <courte>", "org.opentest4j.AssertionFailedError",
            true, "  ")).isEqualTo("  attendu : longue\n  obtenu  : courte\n"
                + "  Première différence, ligne 1, colonne 1. Attendu « l », obtenu « c ».\n");
        // Une valeur vide reste visible, même face à une valeur qui n’est pas un texte.
        assertThat(FailureText.describe("expected: <> but was: <null>", "org.opentest4j.AssertionFailedError", true, "  "))
            .isEqualTo("  attendu : \"\"\n  obtenu  : null\n");
    }

    @Test
    @DisplayName("AssertJ sous Windows : valeurs séparées par CRLF, sans retrait")
    void assertJSousWindows() {
        String message = "[La fiche doit être exacte] \r\nexpected: \"Lune\nAube\"\r\n but was: \"Lune\"";
        assertThat(FailureText.describe(message, "org.opentest4j.AssertionFailedError", true, "  ")).isEqualTo("""
              La fiche doit être exacte
              attendu : "Lune\\nAube"
              obtenu  : "Lune"
              Première différence, ligne 1, colonne 5. Attendu un saut de ligne (\\n), obtenu la fin du texte.
            """);
        String block = "\r\nexpected: \r\n  \"a\r\n  b\"\r\n but was: \r\n  \"a\"";
        assertThat(FailureText.describe(block, "org.opentest4j.AssertionFailedError", true, "  "))
            .startsWith("  attendu : \"a\\r\\nb\"\n  obtenu  : \"a\"\n");
    }

    @Test
    @DisplayName("message absent, type imbriqué ou absent : l’échec reste nommé")
    void typesEtMessagesAbsents() {
        assertThat(FailureText.describe(null, "fr.piscine.Outil$Panne", false, "  ")).isEqualTo("  a échoué : Panne\n");
        assertThat(FailureText.describe("", "", true, "  ")).isEqualTo("  a échoué : AssertionError\n");
        assertThat(FailureText.describe("Arrêt", null, false, "  ")).isEqualTo("  a échoué : Exception — Arrêt\n");
    }

    @Test
    @DisplayName("un arrêt de Java a le même texte dans les vérifications avec et sans Maven")
    void arret() {
        assertThat(FailureText.stopped("")).isEqualTo("Les tests se sont arrêtés avant leur verdict : votre code a "
            + "arrêté Java (appel à System.exit, mémoire épuisée ou plantage).\n"
            + "Retirez les appels à System.exit et vérifiez qu’aucune boucle ne remplit la mémoire, puis relancez.\n");
        assertThat(FailureText.stopped(" java.lang.OutOfMemoryError: Java heap space\n"))
            .contains("plantage).\njava.lang.OutOfMemoryError: Java heap space\nRetirez");
        var checker = AbstractTestChecker.stopped("Les tests publics",
            new JavaToolkit.StoppedBeforeVerdictException(""));
        assertThat(checker.messages()).containsExactly(FailureText.stoppedCause("Les tests publics"));
        assertThat(checker.suggestions()).containsExactly(FailureText.STOPPED_ADVICE);
    }

    @Test
    @DisplayName("valeurs de même texte : le type les distingue")
    void memeTexte() {
        var failure = (AssertionFailedError) catchThrowable(() -> Assertions.assertEquals((Object) 1, (Object) 1L));
        assertThat(FailureText.describe(failure.getMessage(), failure.getClass().getName(), true, "  "))
            .isEqualTo("  attendu : 1 (java.lang.Integer)\n  obtenu  : 1 (java.lang.Long)\n");
    }
}
