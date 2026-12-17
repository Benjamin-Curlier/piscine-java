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

    /** Record comme ceux de Cap Luciole et des escales : il n’est pas sérialisable. */
    private record Traversee(int position, int energie, String phares) {}

    @Test
    @DisplayName("le texte relu dans le rapport donne les lignes de TestLauncher")
    void memesLignesQueSansMaven() {
        List<Throwable> failures = List.of(
            catchThrowable(() -> Assertions.assertEquals("Aube\n17\n", "Aube\n10\n", "Respectez l’ordre des lignes.")),
            catchThrowable(() -> Assertions.assertEquals("Lune\n", "Lune ==> x\n")),
            catchThrowable(() -> Assertions.assertEquals(3, 4)),
            catchThrowable(() -> Assertions.assertFalse(true, "Trois espaces ne décrivent aucune tâche")),
            catchThrowable(() -> Assertions.assertNotEquals(2, 2, "Deux identifiants distincts")),
            catchThrowable(() -> Assertions.fail("Entrez un nom.")),
            catchThrowable(() -> assertThat("").as("La fiche doit être exacte").isEqualTo("=== Fiche membre ===\nNom    : Martin\n")),
            catchThrowable(() -> assertThat("a").as("Première ligne\nseconde ==> ligne").isEqualTo("b")),
            catchThrowable(() -> assertThat("  Lire  ").isEqualTo("Lire")),
            catchThrowable(() -> assertThat(4).isEqualTo(3)),
            catchThrowable(() -> assertThat(false).as("x ==> y").isTrue()),
            new AssertionError(),
            new NullPointerException("Cannot invoke \"String.length()\" because \"s\" is null"),
            // Records (Etape4Test, BaliseTest, PontTest), listes et listes de records : ni guillemets ni première
            // différence, que la valeur soit lue dans l’exception ou dans le texte de JUnit.
            catchThrowable(() -> Assertions.assertEquals(new Traversee(15, 9, "CA"), new Traversee(20, 10, "C"))),
            catchThrowable(() -> Assertions.assertEquals(new Traversee(15, 9, "CA"), null, "Après le cap N")),
            catchThrowable(() -> Assertions.assertEquals(null, new Traversee(0, 10, ""))),
            catchThrowable(() -> Assertions.assertEquals(List.of("Corail", "Brise"), List.of("Brise", "Halo", "Corail"))),
            catchThrowable(() -> Assertions.assertEquals(List.of(new Traversee(1, 2, "A")), List.of())),
            catchThrowable(() -> Assertions.assertEquals(java.util.Map.of("Lire", 2), java.util.Map.of("Lire", 3))),
            // assertAll de LivraisonTest (projet final), puis un groupe sans titre aux échecs variés.
            catchThrowable(() -> Assertions.assertAll("Bilan du port",
                () -> Assertions.assertEquals(1L, 1L, "Nombre à faire"),
                () -> Assertions.assertEquals(1L, 0L, "Nombre terminé"),
                () -> Assertions.assertEquals(2L, 1L, "Nombre total"))),
            catchThrowable(() -> Assertions.assertAll(
                () -> Assertions.assertEquals("Aube\nPort", "Aube\nPorte", "Fiche"),
                () -> Assertions.assertTrue(false),
                () -> { throw new IllegalStateException("Quai fermé"); },
                () -> Assertions.fail((String) null))));
        for (Throwable failure : failures) {
            String lines = TestLauncher.describe("t", failure).substring("✗ t\n".length());
            assertThat(FailureText.describe(failure.getMessage(), failure.getClass().getName(),
                failure instanceof AssertionError, MARGIN)).as(String.valueOf(failure.getMessage())).isEqualTo(lines);
        }
    }

    @Test
    @DisplayName("sans Maven, un record n’est plus affiché « null » : OpenTest4J n’en garde que le texte")
    void recordSansMaven() {
        Throwable records = catchThrowable(() -> Assertions.assertEquals(new Traversee(15, 9, "CA"),
            new Traversee(20, 10, "C")));
        assertThat(TestLauncher.describe("uneNouvellePositionConserveLAncienne()", records)).isEqualTo("""
            ✗ uneNouvellePositionConserveLAncienne()
               attendu : Traversee[position=15, energie=9, phares=CA]
               obtenu  : Traversee[position=20, energie=10, phares=C]
            """);
        Throwable absent = catchThrowable(() -> Assertions.assertEquals(new Traversee(15, 9, "CA"), null));
        assertThat(TestLauncher.describe("t", absent))
            .isEqualTo("✗ t\n   attendu : Traversee[position=15, energie=9, phares=CA]\n   obtenu  : null\n");
        // Un texte face à un record garde ses guillemets.
        Throwable texte = catchThrowable(() -> Assertions.assertEquals("CA", new Traversee(15, 9, "CA")));
        assertThat(TestLauncher.describe("t", texte))
            .isEqualTo("✗ t\n   attendu : \"CA\"\n   obtenu  : Traversee[position=15, energie=9, phares=CA]\n");
    }

    @Test
    @DisplayName("un texte en capitales reste un texte ; deux constantes d’énumération n’ont pas de première différence")
    void capitalesEtConstantes() {
        // Etape3Test de Cap Luciole : la vérification sans Maven donne aussi la première différence.
        Throwable phares = catchThrowable(() -> Assertions.assertEquals("CB", "C"));
        assertThat(TestLauncher.describe("t", phares)).isEqualTo("✗ t\n   attendu : \"CB\"\n   obtenu  : \"C\"\n"
            + "   Première différence, ligne 1, colonne 2. Attendu « B », obtenu la fin du texte.\n");
        assertThat(FailureText.describe(phares.getMessage(), phares.getClass().getName(), true, "  ")).isEqualTo(
            "  attendu : CB\n  obtenu  : C\n  Première différence, ligne 1, colonne 2. Attendu « B », obtenu la fin du texte.\n");
        for (String[] texts : new String[][]{{"CBA", "CB"}, {"N", "S"}, {"CA", "CAB"}, {"OUEST", "EST"}}) {
            Throwable failure = catchThrowable(() -> Assertions.assertEquals(texts[0], texts[1]));
            assertThat(FailureText.describe(failure.getMessage(), failure.getClass().getName(), true, "  "))
                .as(texts[0] + " et " + texts[1]).contains("Première différence");
        }
        // Statut des ateliers 4 à 9 et du projet final, et constantes d’au moins quatre lettres.
        for (String[] constants : new String[][]{{"FAITE", "A_FAIRE"}, {"A_FAIRE", "FAITE"}, {"FAITE", "PRETE"},
                {"SENIOR", "LEAD"}, {"X_Y", "Z"}}) {
            Throwable failure = catchThrowable(() -> Assertions.assertEquals(constants[0], constants[1]));
            assertThat(FailureText.describe(failure.getMessage(), failure.getClass().getName(), true, "  "))
                .as(constants[0] + " et " + constants[1])
                .isEqualTo("  attendu : " + constants[0] + "\n  obtenu  : " + constants[1] + "\n");
        }
    }

    @Test
    @DisplayName("Spring qui ne démarre pas : la dernière cause de la pile d’appels, sans le nom des exceptions de Spring")
    void causeDeSpring() {
        // Pile réelle de l’atelier 8 dont DepotMemoire a perdu @Repository, sans la fin des appels.
        String atelier8 = """
            java.lang.IllegalStateException: Failed to load ApplicationContext for [WebMergedContextConfiguration@1f]
            	at org.springframework.test.context.cache.DefaultCacheAwareContextLoaderDelegate.lambda$loadContext$0(DefaultCacheAwareContextLoaderDelegate.java:195)
            Caused by: org.springframework.beans.factory.UnsatisfiedDependencyException: Error creating bean with name 'serviceTaches': Unsatisfied dependency expressed through constructor parameter 0: No qualifying bean of type 'fr.piscine.taches.DepotTaches' available: expected at least 1 bean which qualifies as autowire candidate. Dependency annotations: {}
            	at org.springframework.beans.factory.support.ConstructorResolver.createArgumentArray(ConstructorResolver.java:804)
            	... 21 more
            Caused by: org.springframework.beans.factory.NoSuchBeanDefinitionException: No qualifying bean of type 'fr.piscine.taches.DepotTaches' available: expected at least 1 bean which qualifies as autowire candidate. Dependency annotations: {}
            	at org.springframework.beans.factory.support.DefaultListableBeanFactory.raiseNoMatchingBeanFound(DefaultListableBeanFactory.java:2365)
            	... 35 more
            """;
        assertThat(FailureText.rootCause(atelier8)).isEqualTo("No qualifying bean of type 'fr.piscine.taches.DepotTaches' "
            + "available: expected at least 1 bean which qualifies as autowire candidate. Dependency annotations: {}");
        // Une exception d’une autre bibliothèque ou du stagiaire garde son nom, et son message sur plusieurs lignes.
        assertThat(FailureText.rootCause("x\nCaused by: org.h2.jdbc.JdbcSQLSyntaxErrorException: Table \"TACHES\" "
            + "not found; SQL statement:\nSELECT * FROM taches [42102-232]\n\tat org.h2.message.DbException.get(DbException.java:514)\n"))
            .isEqualTo("JdbcSQLSyntaxErrorException — Table \"TACHES\" not found; SQL statement:\nSELECT * FROM taches [42102-232]");
        assertThat(FailureText.rootCause("x\nCaused by: fr.piscine.taches.Panne$Grave\n\tat fr.piscine.taches.Depot.<init>(Depot.java:9)"))
            .isEqualTo("Grave");
        assertThat(FailureText.rootCause("java.lang.IllegalStateException: Failed to load ApplicationContext\n\tat x(X.java:1)"))
            .isEmpty();
        assertThat(FailureText.springFailed("Table \"TACHES\" not found;\nSELECT", "  "))
            .isEqualTo("  Spring n’a pas pu démarrer : Table \"TACHES\" not found;\n  SELECT\n");
        assertThat(FailureText.springFailed(null, "  ")).isEqualTo("  Spring n’a pas pu démarrer : même cause que ci-dessus.\n");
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
    @DisplayName("assertAll : un échec par vérification du groupe, sous le titre du test")
    void groupe() {
        Throwable bilan = catchThrowable(() -> Assertions.assertAll("Bilan du port",
            () -> Assertions.assertEquals(1L, 0L, "Nombre terminé"),
            () -> Assertions.assertEquals(2L, 1L, "Nombre total")));
        assertThat(TestLauncher.describe("bilan()", bilan)).isEqualTo("""
            ✗ bilan()
               Bilan du port
               2 vérifications échouent :
               – Nombre terminé
                 attendu : 1
                 obtenu  : 0
               – Nombre total
                 attendu : 2
                 obtenu  : 1
            """);
        // OpenTest4J récent écrit « type: <no message> » ; le rapport XML change la tabulation en espace.
        String report = "Multiple Failures (2 failures)\n org.opentest4j.AssertionFailedError: <no message>\n"
            + " java.lang.IllegalStateException: Quai\nfermé";
        assertThat(FailureText.describe(report, "org.opentest4j.MultipleFailuresError", true, "  ")).isEqualTo("""
              2 vérifications échouent :
              – a échoué : AssertionFailedError
              – a échoué : IllegalStateException — Quai
                fermé
            """);
        // Un texte qui n’a pas la forme d’assertAll reste décrit comme avant.
        assertThat(FailureText.describe("Bilan (2 failures)", "org.opentest4j.MultipleFailuresError", true, "  "))
            .isEqualTo("  a échoué : MultipleFailuresError — Bilan (2 failures)\n");
    }

    @Test
    @DisplayName("tableaux : la raison de JUnit est traduite avant les valeurs, seulement aux ateliers")
    void tableaux() {
        var lengths = catchThrowable(() -> Assertions.assertArrayEquals(new int[]{1, 2}, new int[]{1}, "Durées"));
        assertThat(FailureText.describe(lengths.getMessage(), lengths.getClass().getName(), true, "  "))
            .isEqualTo("  Durées\n  Les tableaux n’ont pas la même longueur.\n  attendu : 2\n  obtenu  : 1\n");
        var contents = catchThrowable(() -> Assertions.assertArrayEquals(new int[]{1, 2}, new int[]{1, 3}, "Ordre : 1 ==> 2"));
        assertThat(FailureText.describe(contents.getMessage(), contents.getClass().getName(), true, "  "))
            .isEqualTo("  Ordre : 1 ==> 2\n  Premier élément différent à l’indice 1.\n  attendu : 2\n  obtenu  : 3\n");
        // La vérification sans Maven garde ses lignes (AbstractTestCheckerTest) : les escales n’en changent pas.
        assertThat(TestLauncher.describe("tableau", contents))
            .isEqualTo("✗ tableau\n   Ordre : 1 ==> 2\n   attendu : 2\n   obtenu  : 3\n");
    }

    @Test
    @DisplayName("aux ateliers, un échec sans valeurs comparées garde 500 caractères, comme avant")
    void detailLimite() {
        String spring = "Failed to load ApplicationContext for [" + "x".repeat(2000) + "]";
        assertThat(FailureText.describe(spring, "java.lang.IllegalStateException", false, "  "))
            .isEqualTo("  a échoué : IllegalStateException — " + spring.substring(0, 500) + "…\n");
    }

    @Test
    @DisplayName("valeurs de même texte : le type les distingue")
    void memeTexte() {
        var failure = (AssertionFailedError) catchThrowable(() -> Assertions.assertEquals((Object) 1, (Object) 1L));
        assertThat(FailureText.describe(failure.getMessage(), failure.getClass().getName(), true, "  "))
            .isEqualTo("  attendu : 1 (java.lang.Integer)\n  obtenu  : 1 (java.lang.Long)\n");
    }
}
