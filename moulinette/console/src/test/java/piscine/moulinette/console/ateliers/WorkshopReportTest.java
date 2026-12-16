package piscine.moulinette.console.ateliers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import piscine.moulinette.runner.ProcessResult;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Les rapports de {@code surefire/} viennent de vraies exécutions de Maven sur les ateliers (JUnit 6.1.3,
 * Surefire 3.6.1, AssertJ et Spring aux ateliers 8 et 9), sans les propriétés système ni la fin des piles
 * d’appels. Celles de l’atelier 9 gardent leurs lignes « Caused by: », avec une ligne « at » chacune.
 */
@DisplayName("WorkshopReport — rapports Surefire du stagiaire et des tests fournis")
class WorkshopReportTest {
    private static final String LEARNER = "fr.piscine.escale.DepartsTest";
    private static final String COPY = "fr.piscine.escale.ReferenceDepartsTest";
    private static final ReferenceTests.Plan PLAN =
        new ReferenceTests.Plan(List.of(), List.of(LEARNER), Map.of(COPY, LEARNER), List.of());
    private static final ReferenceTests.Plan TITRES = new ReferenceTests.Plan(List.of(),
        List.of("fr.piscine.taches.TitresTest"),
        Map.of("fr.piscine.taches.ReferenceTitresTest", "fr.piscine.taches.TitresTest"), List.of());
    private static final ProcessResult SUCCESS = new ProcessResult(0, "", "");
    private static final ProcessResult FAILURE = new ProcessResult(1, "[ERROR] Tests run: 4, Failures: 1", "");
    private static final String STOPPED = "Les tests se sont arrêtés avant leur verdict : votre code a arrêté Java "
        + "(appel à System.exit, mémoire épuisée ou plantage).\n";
    private static final String ADVICE =
        "Retirez les appels à System.exit et vérifiez qu’aucune boucle ne remplit la mémoire, puis relancez.\n";
    private static final String INTERRUPTED = "Vérification interrompue. Lisez la première erreur. "
        + "Vérifiez le fichier, le numéro de ligne et les outils disponibles.\n";

    @Test
    @DisplayName("tous les tests du stagiaire réussissent")
    void reussite(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"), pass("portSansDepart"), skipped("plusTard"));

        var result = WorkshopReport.summarize(project, SUCCESS);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).isEqualTo("2/2 tests réussis.\nEssayez maintenant une variante sans regarder le corrigé.\n");
    }

    @Test
    @DisplayName("un échec du stagiaire est détaillé en attendu et obtenu")
    void echecDuStagiaire(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"), fail("portSansDepart", "expected: &lt;true&gt; but was: &lt;false&gt;"));

        var result = WorkshopReport.summarize(project, FAILURE);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("1/2 tests réussis.\n• portSansDepart\n  attendu : true\n  obtenu  : false\n"
            + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("un test affaibli réussit, mais sa version fournie bloque la réussite")
    void testAffaibli(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"), pass("portSansDepart"));
        suite(project, COPY, fail("destination", "expected: &lt;[Corail, Brise]&gt;"), pass("portSansDepart"));

        var result = WorkshopReport.summarize(project, FAILURE, PLAN);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("Vos tests : 2/2 réussis, mais un test fourni échoue.\n"
            + "Vous avez modifié DepartsTest.java : c’est permis, mais la version fournie de ce fichier "
            + "s’exécute aussi, et elle échoue :\n"
            + "• destination\n  a échoué : AssertionFailedError — expected: <[Corail, Brise]>\n"
            + "Le test fourni reste exigé. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("plusieurs fichiers modifiés et plusieurs tests fournis en échec : tout est au pluriel")
    void plusieursTestsFournis(@TempDir Path project) throws IOException {
        String other = "fr.piscine.escale.QuaisTest";
        String otherCopy = "fr.piscine.escale.ReferenceQuaisTest";
        var plan = new ReferenceTests.Plan(List.of(), List.of(LEARNER, other), Map.of(COPY, LEARNER, otherCopy, other),
            List.of());
        suite(project, LEARNER, pass("destination"));
        suite(project, other, pass("quai"));
        suite(project, COPY, fail("destination", "Le port d’arrivée"));
        suite(project, otherCopy, fail("quai", "Le quai"));

        var result = WorkshopReport.summarize(project, FAILURE, plan);

        assertThat(result.output()).startsWith("Vos tests : 2/2 réussis, mais des tests fournis échouent.\n"
                + "Vous avez modifié DepartsTest.java et QuaisTest.java : c’est permis, mais les versions fournies "
                + "de ces fichiers s’exécutent aussi, et elles échouent :\n")
            .endsWith("Les tests fournis restent exigés. Comparez leurs exemples au résultat de votre méthode.\n")
            .doesNotContain("tests réussis");
    }

    @Test
    @DisplayName("un test ajouté compte, et un échec déjà signalé n’est pas répété")
    void testAjoute(@TempDir Path project) throws IOException {
        suite(project, LEARNER, fail("destination", "attendu 2"), pass("portSansDepart"), pass("monTest"));
        suite(project, COPY, fail("destination", "attendu 2"), pass("portSansDepart"));

        var result = WorkshopReport.summarize(project, FAILURE, PLAN);

        assertThat(result.output()).isEqualTo("2/3 tests réussis.\n• destination\n  a échoué : AssertionFailedError — attendu 2\n"
            + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("des tests fournis qui réussissent n’apparaissent pas dans le compte")
    void originesReussies(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"), pass("portSansDepart"), pass("monTest"), pass("monAutreTest"));
        suite(project, COPY, pass("destination"), pass("portSansDepart"));

        var result = WorkshopReport.summarize(project, SUCCESS, PLAN);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).startsWith("4/4 tests réussis.\n");
    }

    @Test
    @DisplayName("un fichier vidé de ses tests est représenté par sa version fournie")
    void fichierVide(@TempDir Path project) throws IOException {
        suite(project, COPY, fail("destination", "attendu 2"), pass("portSansDepart"));

        var result = WorkshopReport.summarize(project, FAILURE, PLAN);

        assertThat(result.output()).startsWith("1/2 tests réussis.\n• destination\n  a échoué : AssertionFailedError — attendu 2\n")
            .doesNotContain("Vous avez modifié");
    }

    @Test
    @DisplayName("un fichier restauré est signalé sans changer le verdict")
    void fichierRestaure(@TempDir Path project) throws IOException {
        suite(project, LEARNER, pass("destination"));
        var plan = new ReferenceTests.Plan(List.of(), List.of(LEARNER), Map.of(), List.of("DepartsTest"));

        var result = WorkshopReport.summarize(project, SUCCESS, plan);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).isEqualTo("1/1 tests réussis.\n"
            + "Le fichier DepartsTest.java manquait. Sa version fournie a été utilisée.\n"
            + "Essayez maintenant une variante sans regarder le corrigé.\n");
    }

    @Test
    @DisplayName("délai dépassé et construction interrompue restent distincts des assertions")
    void diagnostics(@TempDir Path project) throws IOException {
        assertThat(WorkshopReport.summarize(project, new ProcessResult(-1, "", "", true)).output())
            .startsWith("Le délai est dépassé.");
        var build = new ProcessResult(1, "[INFO] Compiling\n[ERROR] /ws/src/test/java/fr/piscine/escale/"
            + "ReferenceDepartsTest.java:[15,40] cannot find symbol\n", "");

        var result = WorkshopReport.summarize(project, build, PLAN);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith("Vérification interrompue.")
            .contains("ReferenceDepartsTest.java:[15,40] cannot find symbol")
            .contains("ReferenceDepartsTest.java est la version fournie de votre fichier DepartsTest.java")
            .doesNotContain("[INFO]");
    }

    @Test
    @DisplayName("System.exit dans la méthode testée (atelier 3) : le même message que sans Maven, sans le détail de Maven")
    void arretDeJava(@TempDir Path project) throws Exception {
        // Surefire crée le dossier des rapports, mais la JVM arrêtée n’en écrit aucun.
        Files.createDirectories(project.resolve("target/surefire-reports"));
        var run = new ProcessResult(1, fixture("arret/maven.txt"), "");

        var result = WorkshopReport.summarize(project, run, TITRES);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo(STOPPED + "Arrêt pendant les tests de TitresTest.java.\n" + ADVICE);
        assertThat(WorkshopReport.diagnostic(run).output()).isEqualTo(result.output());
    }

    @Test
    @DisplayName("un arrêt après un premier rapport en échec reste un arrêt, pas un faux bilan")
    void arretApresUnEchec(@TempDir Path project) throws Exception {
        copy(project, "arret-apres-echec", "TEST-fr.piscine.taches.AaaTest.xml");

        var result = WorkshopReport.summarize(project, new ProcessResult(1, fixture("arret-apres-echec/maven.txt"), ""));

        assertThat(result.output()).isEqualTo(STOPPED + "Arrêt pendant les tests de ZzzTest.java.\n" + ADVICE)
            .doesNotContain("tests réussis", "Crashed", "forked");
    }

    @Test
    @DisplayName("Runtime.halt, mémoire épuisée et arrêt dans la copie fournie")
    void autresArrets(@TempDir Path project) throws Exception {
        assertThat(WorkshopReport.diagnostic(new ProcessResult(1, fixture("arret-halt/maven.txt"), "")).output())
            .isEqualTo(STOPPED + "Arrêt pendant les tests de TitresTest.java.\n" + ADVICE);
        assertThat(WorkshopReport.diagnostic(new ProcessResult(1, fixture("memoire/maven.txt"), "")).output())
            .isEqualTo(STOPPED + "java.lang.OutOfMemoryError: Java heap space\n" + ADVICE);
        // Arrêtée dans la copie fournie, la JVM la désigne comme telle : le fichier du stagiaire peut ne pas
        // contenir le cas qui appelle System.exit. Maven écrit aussi sur la sortie d’erreur.
        String copy = fixture("arret/maven.txt").replace("fr.piscine.taches.TitresTest", "fr.piscine.taches.ReferenceTitresTest");
        assertThat(WorkshopReport.diagnostic(new ProcessResult(1, "", copy), TITRES).output())
            .isEqualTo(STOPPED + "Arrêt pendant les tests de la version fournie de TitresTest.java.\n" + ADVICE);
    }

    @Test
    @DisplayName("une JVM de test qui ne démarre pas est une panne de l’outil, pas un arrêt causé par le code")
    void jvmDeTestQuiNeDemarrePas(@TempDir Path project) throws Exception {
        // Vraie sortie de Surefire 3.6.1 sur l’atelier 3 avec -DargLine=-XX:+NoSuchOptionAtAll : la JVM de test
        // refuse l’option avant tout test. Aucun « Running », aucun « Crashed tests: ».
        Files.createDirectories(project.resolve("target/surefire-reports"));
        var run = new ProcessResult(1, fixture("demarrage-impossible/maven.txt"), "");

        var result = WorkshopReport.summarize(project, run, TITRES);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).startsWith(INTERRUPTED)
            .contains("[ERROR] Error occurred in starting fork, check output in log\n", "[ERROR] Process Exit Code: 1\n")
            .doesNotContain(STOPPED, ADVICE, "Help 1", "-X switch", "tests réussis");
        assertThat(WorkshopReport.diagnostic(run).output()).isEqualTo(result.output());
    }

    @Test
    @DisplayName("une erreur de compilation, un test en échec ou une JVM qui ne démarre pas n’est jamais un arrêt de Java")
    void pasDArretSansSurefire() throws Exception {
        for (String output : List.of(fixture("compilation/maven.txt"), fixture("compilation-copie/maven.txt"),
                fixture("atelier-3-modifie/maven.txt"), fixture("demarrage-impossible/maven.txt"))) {
            assertThat(WorkshopReport.stopped(output, TITRES)).isNull();
        }
        assertThat(WorkshopReport.stopped(fixture("arret/maven.txt"), TITRES)).isNotNull();
    }

    @Test
    @DisplayName("erreur de compilation : les lignes de javac, sans l’aide générale de Maven")
    void compilation() throws Exception {
        var result = WorkshopReport.diagnostic(new ProcessResult(1, fixture("compilation/maven.txt"), ""), TITRES);

        String file = "/tmp/pj-verification-1/ateliers/03-titres/src/main/java/fr/piscine/taches/Titres.java";
        assertThat(result.output()).isEqualTo(INTERRUPTED + "[ERROR] COMPILATION ERROR :\n"
            + "[ERROR] " + file + ":[6,22] cannot find symbol\n"
            + "[ERROR]   symbol:   method estVide()\n"
            + "[ERROR]   location: variable titre of type java.lang.String\n");
    }

    @Test
    @DisplayName("erreur dans la copie fournie : chaque erreur une fois, puis la note sur la copie")
    void compilationDeLaCopie() throws Exception {
        var result = WorkshopReport.diagnostic(new ProcessResult(1, fixture("compilation-copie/maven.txt"), ""), TITRES);

        String output = result.output();
        assertThat(output).startsWith(INTERRUPTED + "[ERROR] COMPILATION ERROR :\n")
            .endsWith("ReferenceTitresTest.java est la version fournie de votre fichier TitresTest.java, ajoutée pour "
                + "la vérification. Gardez les noms de classes et de méthodes demandés par le sujet.\n")
            .doesNotContain("Help 1", "-e switch", "-X switch", "For more information", "Failed to execute goal",
                "cwiki.apache.org");
        for (String position : List.of("[11,26]", "[16,27]", "[21,27]")) {
            assertThat(count(output, "ReferenceTitresTest.java:" + position + " cannot find symbol")).isOne();
        }
        assertThat(count(output, "[ERROR]   symbol:   method titreValide(java.lang.String)")).isEqualTo(3);
        assertThat(count(output, "[ERROR]   location: class fr.piscine.taches.Titres")).isEqualTo(3);
    }

    @Test
    @DisplayName("au-delà de cinq erreurs de javac, le nombre restant est indiqué")
    void nombreuxEchecsDeCompilation() {
        var output = new StringBuilder("[ERROR] COMPILATION ERROR : \n");
        for (int line = 1; line <= 7; line++) {
            output.append("[ERROR] /ws/Titres.java:[").append(line).append(",5] cannot find symbol\n");
        }

        String text = WorkshopReport.diagnostic(new ProcessResult(1, output.toString(), "")).output();

        assertThat(text).contains("Titres.java:[5,5]").doesNotContain("Titres.java:[6,5]")
            .endsWith("\n… et 2 autres erreurs du compilateur.\n");
    }

    @Test
    @DisplayName("sans erreur de javac, les lignes d’erreur de Maven restent, sans l’aide générale")
    void autreErreurDeMaven() {
        var run = new ProcessResult(1, """
            [ERROR] Failed to execute goal on project 08-api: Could not resolve dependencies for project \
            fr.piscine:08-api:jar:1.0.0: Cannot access central in offline mode -> [Help 1]
            [ERROR]\s
            [ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
            [ERROR] Re-run Maven using the -X switch to enable full debug logging.
            [ERROR]\s
            [ERROR] For more information about the errors and possible solutions, please read the following articles:
            [ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/DependencyResolutionException
            """, "");

        assertThat(WorkshopReport.diagnostic(run).output()).isEqualTo(INTERRUPTED
            + "[ERROR] Failed to execute goal on project 08-api: Could not resolve dependencies for project "
            + "fr.piscine:08-api:jar:1.0.0: Cannot access central in offline mode\n");
    }

    @Test
    @DisplayName("atelier 3 : un test fourni en échec après modification de TitresTest.java")
    void atelier3Modifie(@TempDir Path project) throws Exception {
        copy(project, "atelier-3-modifie", "TEST-fr.piscine.taches.TitresTest.xml",
            "TEST-fr.piscine.taches.ReferenceTitresTest.xml");

        var result = WorkshopReport.summarize(project,
            new ProcessResult(1, fixture("atelier-3-modifie/maven.txt"), ""), TITRES);

        assertThat(result.exitCode()).isOne();
        assertThat(result.output()).isEqualTo("Vos tests : 4/4 réussis, mais un test fourni échoue.\n"
            + "Vous avez modifié TitresTest.java : c’est permis, mais la version fournie de ce fichier "
            + "s’exécute aussi, et elle échoue :\n"
            + "• refuseUnTitreComposeDEspaces\n"
            + "  Trois espaces ne décrivent aucune tâche\n"
            + "  attendu : false\n"
            + "  obtenu  : true\n"
            + "Le test fourni reste exigé. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("atelier 7 : une liste de records est comparée sur deux lignes, sans première différence, comme sans Maven")
    void atelier7(@TempDir Path project) throws Exception {
        copy(project, "atelier-7", "TEST-fr.piscine.taches.DepotJdbcTest.xml");

        var result = WorkshopReport.summarize(project, FAILURE);

        assertThat(result.output()).isEqualTo("4/5 tests réussis.\n"
            + "• retrouveLesTitresEtLesIdentifiantsDansLOrdre\n"
            + "  Les tâches à faire doivent suivre les identifiants croissants.\n"
            + "  attendu : [Tache[id=1, titre=Lire l'article, statut=A_FAIRE], Tache[id=2, titre=L’équipe d’Ana, "
            + "statut=A_FAIRE], Tache[id=3, titre=Appeler Zoé, statut=A_FAIRE]]\n"
            + "  obtenu  : [Tache[id=3, titre=Appeler Zoé, statut=A_FAIRE], Tache[id=1, titre=Lire l'article, "
            + "statut=A_FAIRE], Tache[id=2, titre=L’équipe d’Ana, statut=A_FAIRE]]\n"
            + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("messages réels de JUnit : textes, conditions, exceptions et valeurs sans texte comparable")
    void messagesJUnit(@TempDir Path project) throws Exception {
        copy(project, "junit", "TEST-fr.piscine.taches.FormatsTest.xml");

        String output = WorkshopReport.summarize(project, FAILURE).output();

        assertThat(output).startsWith("0/20 tests réussis.\n").contains(
            """
            • texteMultiligne
              Respectez l’ordre des lignes.
              attendu : "Aube\\n17\\n"
              obtenu  : "Aube\\n10\\n"
              Première différence, ligne 2, colonne 2. Attendu « 7 », obtenu « 0 ».
            """,
            """
            • texteVide
              attendu : "=== Fiche membre ===\\nNom    : Martin\\n"
              obtenu  : ""
              Première différence, ligne 1, colonne 1. Attendu « = », obtenu la fin du texte.
            """,
            """
            • texteSansMessage
              attendu : "Lire"
              obtenu  : "  Lire  "
              Première différence, ligne 1, colonne 1. Attendu « L », obtenu une espace.
            """,
            """
            • flecheDansLaValeur
              attendu : "Lune\\n"
              obtenu  : "Lune ==> x\\n"
              Première différence, ligne 1, colonne 5. Attendu un saut de ligne (\\n), obtenu une espace.
            """,
            "• conditionAvecMessage\n  Trois espaces ne décrivent aucune tâche\n  attendu : false\n  obtenu  : true\n",
            "• nombre\n  attendu : 3\n  obtenu  : 4\n",
            "• nul\n  attendu : null\n  obtenu  : x\n",
            "• tableau\n  Ordre : 1 ==> 2\n  Premier élément différent à l’indice 1.\n  attendu : 2\n  obtenu  : 3\n",
            "• iterable\n  Premier élément différent à l’indice 1.\n  attendu : b\n  obtenu  : c\n"
                + "  Première différence, ligne 1, colonne 1. Attendu « b », obtenu « c ».\n",
            "• exceptionInattendue\n  Refusez un titre vide.\n  attendu : java.lang.IllegalArgumentException\n"
                + "  obtenu  : java.lang.NullPointerException\n",
            "• memeTexteTypesDifferents\n  attendu : 1 (java.lang.Integer)\n  obtenu  : 1 (java.lang.Long)\n",
            "• pasEgal\n  Deux identifiants distincts\n  a échoué : AssertionFailedError — expected: not equal but was: <2>\n",
            "• delai\n  Évitez la boucle infinie.\n  a échoué : AssertionFailedError — execution timed out after 10 ms\n",
            "• echecSimple\n  a échoué : AssertionFailedError — Entrez un nom.\n",
            "• echecSansMessage\n  a échoué : AssertionError\n",
            "• pointeurNul\n  a échoué : NullPointerException — Cannot invoke \"String.length()\" because \"s\" is null\n")
            .doesNotContain("==> expected", "expected: <");
        // Chaque valeur est limitée à 1 500 caractères ; la différence est cherchée dans le texte entier.
        String longText = output.substring(output.indexOf("• longTexte"));
        longText = longText.substring(0, longText.indexOf("\n•"));
        assertThat(longText.lines()).hasSize(4).allSatisfy(line -> assertThat(line.length()).isLessThan(1520));
        assertThat(longText).endsWith("Première différence, ligne 1, colonne 2000. Attendu « a », obtenu « b ».");
    }

    @Test
    @DisplayName("messages réels d’AssertJ : description, valeurs sur plusieurs lignes et conditions")
    void messagesAssertJ(@TempDir Path project) throws Exception {
        copy(project, "assertj", "TEST-fr.piscine.taches.MesAssertionsTest.xml");

        String output = WorkshopReport.summarize(project, FAILURE).output();

        assertThat(output).contains(
            """
            • texteDecrit
              La fiche doit être exacte
              attendu : "=== Fiche membre ===\\nNom    : Martin\\n"
              obtenu  : ""
              Première différence, ligne 1, colonne 1. Attendu « = », obtenu la fin du texte.
            """,
            """
            • descriptionMultiligne
              Première ligne
              seconde ==> ligne
              attendu : "b"
              obtenu  : "a"
              Première différence, ligne 1, colonne 1. Attendu « b », obtenu « a ».
            """,
            """
            • espaces
              attendu : "Lire"
              obtenu  : "  Lire  "
              Première différence, ligne 1, colonne 1. Attendu « L », obtenu une espace.
            """,
            "• nombre\n  attendu : 3\n  obtenu  : 4\n",
            "• record\n  Tâche relue\n  attendu : Tache[id=2, titre=Lire ]\n  obtenu  : Tache[id=2, titre=Lire]\n",
            "• condition\n  x ==> y\n  attendu : true\n  obtenu  : false\n",
            "• conditionSansDescription\n  attendu : true\n  obtenu  : false\n",
            "• liste\n  a échoué : AssertionFailedError — Expecting actual:\n"
                + "    [Tache[id=2, titre=Lire], Tache[id=1, titre=Écrire]]\n  to contain exactly (and in same order):\n")
            .doesNotContain("\nexpected:", "but was:");
    }

    @Test
    @DisplayName("assertAll : chaque échec du groupe garde son message et ses propres valeurs")
    void assertAllRegroupe(@TempDir Path project) throws Exception {
        // Vrai rapport de Surefire. bilanDuPort reprend l’assertAll de LivraisonTest (projet final) ; le rapport
        // XML ne protège pas la tabulation de JUnit, relue comme une espace.
        copy(project, "regroupes", "TEST-fr.piscine.taches.RegroupesTest.xml");

        String output = WorkshopReport.summarize(project, FAILURE).output();

        assertThat(output).startsWith("0/11 tests réussis.\n").contains(
            """
            • bilanDuPort
              Bilan du port
              2 vérifications échouent :
              – Nombre terminé
                attendu : 1
                obtenu  : 0
              – Nombre total
                attendu : 2
                obtenu  : 1
            """,
            """
            • groupeSansTitre
              4 vérifications échouent :
              – Fiche
                attendu : "Aube\\nPort"
                obtenu  : "Aube\\nPorte"
                Première différence, ligne 2, colonne 5. Attendu la fin du texte, obtenu « e ».
              – attendu : true
                obtenu  : false
              – a échoué : IllegalStateException — Quai fermé
              – a échoué : AssertionFailedError
            """,
            "• unSeulEchecGroupe\n  Fiche\n  1 vérification échoue :\n  – Places\n    attendu : 3\n    obtenu  : 4\n")
            .doesNotContain("failure", "opentest4j", "Multiple Failures", "<no message>");
    }

    @Test
    @DisplayName("tableaux et collections : raison de JUnit traduite, sans première différence pour une collection ou une constante")
    void collectionsEtConstantes(@TempDir Path project) throws Exception {
        copy(project, "regroupes", "TEST-fr.piscine.taches.RegroupesTest.xml");

        String output = WorkshopReport.summarize(project, FAILURE).output();

        assertThat(output).contains(
            "• longueursDeTableaux\n  Durées\n  Les tableaux n’ont pas la même longueur.\n  attendu : 2\n  obtenu  : 1\n•",
            "• longueursDeListes\n  Les collections n’ont pas la même taille.\n  attendu : 2\n  obtenu  : 1\n•",
            "• contenuDeTableauxImbriques\n  Premier élément différent à l’indice [1][0].\n  attendu : 2\n  obtenu  : 3\n•",
            "• listeVide\n  Durées triées\n  attendu : [2, 4, 5, 6, 7]\n  obtenu  : []\n•",
            "• dictionnaireVide\n  attendu : {Lire=2}\n  obtenu  : {}\n•",
            "• statut\n  Statut après redémarrage\n  attendu : FAITE\n  obtenu  : A_FAIRE\n•",
            // Deux listes non vides n’ont pas non plus de première différence : la vérification sans Maven n’en
            // donne aucune pour une valeur qui n’est pas un texte, et la colonne d’un « ] » n’apprend rien.
            "• listesDeLongueursDifferentes\n  attendu : [1, 2]\n  obtenu  : [1, 2, 3]\nOuvrez");
    }

    @Test
    @DisplayName("atelier 8 sans @Repository, pile d’appels sans cause : le texte de Spring n’est donné qu’une fois")
    void contexteSpringIntrouvable(@TempDir Path project) throws Exception {
        // Vrai rapport de l’atelier 8 dont DepotMemoire a perdu @Repository : Spring ne démarre pas. La fin des
        // piles d’appels, avec les lignes « Caused by: », a été retirée : la cause reste introuvable.
        copy(project, "atelier-8-contexte", "TEST-fr.piscine.taches.ApiTachesTest.xml");

        String output = WorkshopReport.summarize(project, FAILURE).output();

        assertThat(output).startsWith("0/6 tests réussis.\n• listeAccessibleEnJson\n"
            + "  a échoué : IllegalStateException — Failed to load ApplicationContext for [WebMergedContextConfiguration@");
        List<String> details = output.lines().filter(line -> line.startsWith("  a échoué : ")).toList();
        assertThat(details).singleElement().satisfies(line -> assertThat(line)
            .hasSize("  a échoué : IllegalStateException — ".length() + 500 + "…".length()).endsWith("…"));
        assertThat(count(output, "\n  Spring n’a pas pu démarrer : même cause que ci-dessus.\n•")).isEqualTo(4);
        assertThat(output).contains("• statutAbsentOuInconnuDonneUneReponse400\n"
            + "  Spring n’a pas pu démarrer : même cause que ci-dessus.\nOuvrez le premier test en échec.");
    }

    @Test
    @DisplayName("atelier 9, méthode de recherche mal nommée : la cause de Spring est donnée une fois, pour tous les tests")
    void contexteSpringCause(@TempDir Path project) throws Exception {
        // Vrai rapport de l’atelier 9 corrigé, dont TableTaches et DepotJpa appellent findByStatusOrderByIdAsc.
        // FiltreTest s’est exécuté en premier : seul son premier test contient la cause, mais ApiTachesTest est lu
        // avant lui. Ses tests disent seulement que Spring ne retente pas le démarrage.
        copy(project, "atelier-9-contexte", "TEST-fr.piscine.taches.ApiTachesTest.xml",
            "TEST-fr.piscine.taches.FiltreTest.xml", "TEST-fr.piscine.taches.ServiceTachesTest.xml");

        String output = WorkshopReport.summarize(project, FAILURE).output();

        String same = "  Spring n’a pas pu démarrer : même cause que ci-dessus.\n";
        assertThat(output).isEqualTo("1/9 tests réussis.\n"
            + "• listeAccessibleEnJson\n"
            + "  Spring n’a pas pu démarrer : No property 'status' found for type 'EntiteTache'; Did you mean 'statut'\n"
            + "• creationLectureEtModificationConserventLaMemeAdresse\n" + same
            + "• numeroInconnuDonneUneReponse404\n" + same
            + "• unTitreBlancEstRefuseAvecUneExplication\n" + same
            + "• unTitreAbsentOuTropLongEstRefuse\n" + same
            + "• statutAbsentOuInconnuDonneUneReponse400\n" + same
            + "• leFiltreConserveLeBonStatutEtLOrdreDeCreation\n" + same
            + "• unFiltreInconnuDonneUneReponse400\n" + same
            + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n");
    }

    @Test
    @DisplayName("atelier 8 : les attentes de Spring gardent leur texte, lu par Lumi et le cours")
    void atelier8(@TempDir Path project) throws Exception {
        copy(project, "atelier-8", "TEST-fr.piscine.taches.ApiTachesTest.xml");

        String output = WorkshopReport.summarize(project, FAILURE).output();

        assertThat(output).startsWith("1/6 tests réussis.\n").contains(
            "• creationLectureEtModificationConserventLaMemeAdresse\n"
                + "  a échoué : AssertionError — Status expected:<201> but was:<405>\n",
            "• numeroInconnuDonneUneReponse404\n  a échoué : AssertionError — No value at JSON path \"$.detail\"\n");
    }

    private static int count(String text, String part) {
        Matcher matcher = Pattern.compile(Pattern.quote(part)).matcher(text);
        int found = 0;
        while (matcher.find()) found++;
        return found;
    }

    private static Path fixtures() throws URISyntaxException {
        return Path.of(WorkshopReportTest.class.getResource("surefire").toURI());
    }

    private static String fixture(String name) throws IOException, URISyntaxException {
        return Files.readString(fixtures().resolve(name));
    }

    private static void copy(Path project, String folder, String... reports) throws IOException, URISyntaxException {
        Path target = Files.createDirectories(project.resolve("target/surefire-reports"));
        for (String report : reports) Files.copy(fixtures().resolve(folder).resolve(report), target.resolve(report));
    }

    private static void suite(Path project, String className, String... cases) throws IOException {
        Path reports = Files.createDirectories(project.resolve("target/surefire-reports"));
        Files.writeString(reports.resolve("TEST-" + className + ".xml"), """
            <?xml version="1.0" encoding="UTF-8"?>
            <testsuite name="%s" tests="%d">
            %s</testsuite>
            """.formatted(className, cases.length, String.join("\n", cases).replace("CLASSE", className)));
    }

    private static String pass(String name) {
        return "  <testcase name=\"" + name + "\" classname=\"CLASSE\" time=\"0.01\"/>";
    }

    private static String skipped(String name) {
        return "  <testcase name=\"" + name + "\" classname=\"CLASSE\" time=\"0\"><skipped/></testcase>";
    }

    private static String fail(String name, String message) {
        return "  <testcase name=\"" + name + "\" classname=\"CLASSE\" time=\"0.01\"><failure message=\"" + message
            + "\" type=\"org.opentest4j.AssertionFailedError\">trace</failure></testcase>";
    }
}
