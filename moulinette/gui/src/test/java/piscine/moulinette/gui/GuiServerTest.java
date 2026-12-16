package piscine.moulinette.gui;

import piscine.moulinette.console.ConsoleSession;
import piscine.moulinette.console.Mode;
import piscine.moulinette.console.commands.CommandRegistry;
import piscine.moulinette.console.git.GitClient;
import piscine.moulinette.console.git.GitResult;
import piscine.moulinette.console.git.RefUpdate;
import piscine.moulinette.console.repl.ReplContext;
import piscine.moulinette.console.workspace.ExerciseCatalog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.Gson;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.attribute.PosixFilePermissions;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class GuiServerTest {

    /** Git factice : toute commande réussit, branche fixe. */
    private static final class StubGit implements GitClient {
        @Override public GitResult run(Path repo, List<String> args) { return new GitResult(0, "", ""); }
        @Override public String currentBranch(Path repo) { return "main"; }
        @Override public List<RefUpdate> lastPushRefs(Path repo) { return List.of(); }
    }

    private GuiServer server;
    private HttpClient http;

    @BeforeEach
    void setUp() {
        var ctx = new ReplContext(Paths.get("."), new StubGit(), null, Mode.LOCAL);
        var session = ConsoleSession.of(ctx, CommandRegistry.defaults(null));
        server = GuiServer.start(session, 0);
        http = HttpClient.newHttpClient();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    /** Requête de l’interface : la clé de session du serveur accompagne chaque appel. */
    private static HttpRequest.Builder api(GuiServer s, String path) {
        return HttpRequest.newBuilder(s.url().resolve(path)).header("X-Piscine-Cle", s.key());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        var req = api(server, path).POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(api(server, path).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void terminal_execute_une_commande_et_rend_le_resultat_json() throws Exception {
        var r = post("/api/terminal", "{\"cmd\":\"help\"}");
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("\"exitCode\":0").contains("Commandes supportées");
    }

    @Test
    void terminal_commande_inconnue_rend_exitcode_non_nul() throws Exception {
        var r = post("/api/terminal", "{\"cmd\":\"git checkout main\"}");
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("\"exitCode\":1");
    }

    @Test
    void state_rend_la_branche_courante() throws Exception {
        var r = get("/api/state");
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("\"branch\":\"main\"").contains("\"notices\":[]");
    }

    /** L’application installée n’a pas de console : l’espace mis de côté s’annonce dans l’interface web. */
    @Test
    void lEspaceMisDeCoteSAnnonceDansLInterface(@TempDir Path tmp) throws Exception {
        Path repo = Files.createDirectories(tmp.resolve("workspace/.piscine/remote.git"));
        Files.writeString(repo.getParent().getParent().resolve("notes.txt"), "à garder");
        var clock = java.time.Clock.fixed(java.time.Instant.parse("2027-01-04T09:30:00Z"), java.time.ZoneOffset.UTC);
        String notice = Main.setAsideInterrupted(tmp.resolve("workspace"), new StubGit(), clock).orElseThrow();
        Path aside = tmp.resolve("workspace-incomplet-20270104-093000");
        assertThat(aside.resolve("notes.txt")).hasContent("à garder");
        assertThat(notice).isEqualTo("Votre dossier de travail était incomplet. Il a été renommé en " + aside
            + " sans rien supprimer, et un nouveau dossier de travail a été créé. Avant de supprimer l’ancien, "
            + "vérifiez qu’il ne contient aucun fichier dont vous avez besoin.");
        assertThat(Main.setAsideInterrupted(tmp.resolve("workspace"), new StubGit(), clock))
            .as("Un emplacement libéré ne donne aucun message").isEmpty();

        var ctx = new ReplContext(Paths.get("."), new StubGit(), null, Mode.LOCAL);
        GuiServer s = GuiServer.start(ConsoleSession.of(ctx, CommandRegistry.defaults(null)), 0, null,
            GuiServer.randomKey(), List.of(notice));
        try {
            var state = new Gson().fromJson(get(s, "api/state").body(), java.util.Map.class);
            assertThat(state.get("notices")).isEqualTo(List.of(notice));
        } finally {
            s.stop();
        }
    }

    @Test
    void racine_sert_la_page_html() throws Exception {
        var r = get("/");
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("<title>");
    }

    @Test
    void open_cible_inconnue_rend_400() throws Exception {
        var r = post("/api/open", "{\"target\":\"calculatrice\"}");
        assertThat(r.statusCode()).isEqualTo(400);
    }

    /** Serveur câblé sur un vrai mini-workspace : catalogue 2 exos, 1 validé, 1 rapport. */
    private GuiServer serverAvecWorkspace(Path tmp) throws Exception {
        preparerWorkspace(tmp);
        return demarrer(tmp);
    }

    private static GuiServer demarrer(Path tmp) {
        return demarrer(tmp, (command, directory) -> { throw new AssertionError("Aucun programme attendu"); });
    }

    private static GuiServer demarrer(Path tmp, GuiServer.Launcher launcher) {
        var ctx = new ReplContext(tmp.resolve("repo"), new StubGit(),
            ExerciseCatalog.scan(tmp.resolve("piscine/exercises")), Mode.LOCAL);
        return GuiServer.start(ConsoleSession.of(ctx, CommandRegistry.defaults(null)), 0, null,
            GuiServer.randomKey(), List.of(), launcher);
    }

    private HttpResponse<String> open(GuiServer s, String json) throws Exception {
        var request = api(s, "api/open")
            .POST(HttpRequest.BodyPublishers.ofString(json)).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void unOutilDeBureauAbsentNestPasUnePanneDuDossier(@TempDir Path tmp) throws Exception {
        preparerWorkspace(tmp);
        GuiServer s = demarrer(tmp, (command, directory) -> {
            throw new java.io.IOException("Cannot run program \"" + command.getFirst() + "\": error=2");
        });
        try {
            var r = open(s, "{\"target\":\"terminal\"}");
            assertThat(r.statusCode()).isEqualTo(501);
            assertThat(r.body()).contains("n’a pas pu ouvrir un terminal", "Ouvrez vous-même ce dossier",
                tmp.resolve("repo").toString()).doesNotContain("Accès impossible au dossier de travail");
        } finally {
            s.stop();
        }
    }

    @Test
    void ouvrirUnDossierSupprimeLeRecreeDansLEspace(@TempDir Path tmp) throws Exception {
        preparerWorkspace(tmp);
        var opened = new java.util.ArrayList<Path>();
        GuiServer s = demarrer(tmp, (command, directory) -> {
            assertThat(command).contains(directory.toAbsolutePath().toString());
            opened.add(directory);
        });
        try {
            Path folder = tmp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java");
            Files.delete(folder.resolve("Test.java"));
            Files.delete(folder);
            var r = open(s, "{\"target\":\"explorer\",\"id\":\"9.9.2\",\"path\":\"starter/src/main/java/Test.java\"}");
            assertThat(r.statusCode()).isEqualTo(200);
            assertThat(folder).isEmptyDirectory();
            assertThat(opened).containsExactly(folder);
            assertThat(open(s, "{\"target\":\"explorer\",\"id\":\"9.9.2\",\"path\":\"../../x\"}").statusCode())
                .isEqualTo(404);
        } finally {
            s.stop();
        }
    }

    private static void preparerWorkspace(Path tmp) throws Exception {
        Path exos = tmp.resolve("piscine/exercises");
        ecrireExo(exos, "9.9.1-alpha", "alpha", 1);
        ecrireExo(exos, "9.9.2-beta", "beta", 2);
        Path sources = exos.resolve("9.9.2-beta/starter/src/main/java");
        Files.createDirectories(sources);
        Files.writeString(sources.resolve("Test.java"), "// TODO");
        Files.writeString(exos.resolve("9.9.2-beta/sujet.md"), "Lisez le code.");
        Files.writeString(exos.resolve("9.9.2-beta/correction.md"), "Une piste");
        Path repo = tmp.resolve("repo");
        Path dest = repo.resolve("exercises/9.9.2-beta/starter/src/main/java");
        Files.createDirectories(dest);
        Files.writeString(dest.resolve("Test.java"), "// TODO");
        Files.createDirectories(repo.resolve(".piscine/reports"));
        Files.writeString(repo.resolve(".piscine/progress.json"), "{\n  \"9.9.1\": true\n}\n");
        Files.writeString(repo.resolve(".piscine/reports/9.9-2026-01-01-0900.md"),
            "# Rapport moulinette — sous-groupe 9.9\n");
    }

    private static void ecrireExo(Path exosRoot, String dir, String slug, int position) throws Exception {
        Path exo = exosRoot.resolve(dir);
        Files.createDirectories(exo);
        Files.writeString(exo.resolve("metadata.yml"),
            "slug: " + slug + "\nmodule: 9\nsous_groupe: \"9.9\"\nposition: " + position + "\nnotions: []\n");
    }

    @Test
    void progress_rend_les_statuts_sequentiels(@TempDir Path tmp) throws Exception {
        GuiServer s = serverAvecWorkspace(tmp);
        try {
            var r = http.send(api(s, "/api/progress").build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(r.statusCode()).isEqualTo(200);
            assertThat(r.body())
                .contains("\"id\":\"9.9.1\"").contains("\"status\":\"done\"")
                .contains("\"id\":\"9.9.2\"").contains("\"status\":\"current\"");
        } finally {
            s.stop();
        }
    }

    private HttpResponse<String> save(GuiServer s, Classroom.Edit edit, String origin) throws Exception {
        var request = api(s, "api/save")
            .header("Content-Type", "application/json").header("Origin", origin)
            .POST(HttpRequest.BodyPublishers.ofString(new Gson().toJson(edit))).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void editionDuFichierDuCatalogueEtConflitAvecIde(@TempDir Path temp) throws Exception {
        GuiServer s = serverAvecWorkspace(temp);
        try {
            String origin = "http://127.0.0.1:" + s.port();
            var edit = new Classroom.Edit("9.9.2", "starter/src/main/java/Test.java", "// TODO",
                "class Test { String titre = \"École\"; }");
            Path file = temp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java/Test.java");
            assertThat(save(s, edit, "http://localhost:9000").statusCode()).isEqualTo(403);
            assertThat(save(s, new Classroom.Edit("9.9.2", "../inconnu", "", ""), origin)
                .statusCode()).isEqualTo(404);
            assertThat(save(s, edit, origin).statusCode()).isEqualTo(200);
            assertThat(Files.readString(file)).isEqualTo(edit.content());
            Files.writeString(file, "// version IDE");
            assertThat(save(s, edit, origin).statusCode()).isEqualTo(409);
            assertThat(file).hasContent("// version IDE");
        } finally {
            s.stop();
        }
    }

    /** Bloc-notes en mode « ANSI » : un accent en Windows-1252 ne doit pas bloquer la fiche. */
    @Test
    void unFichierHorsUtf8RestOuvrableEtEstEnregistreEnUtf8(@TempDir Path temp) throws Exception {
        GuiServer s = serverAvecWorkspace(temp);
        try {
            Path file = temp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java/Test.java");
            Files.write(file, "// Créé à la main\n".getBytes(TextFiles.WINDOWS_1252));
            Path report = temp.resolve("repo/exercises/9.9.2-beta/.piscine/reports/9.9.2.json");
            Files.createDirectories(report.getParent());
            Files.write(report, "{\"results\":{\"compile\":{\"messages\":[\"Créé\"],\"suggestions\":[]}}}"
                .getBytes(TextFiles.WINDOWS_1252));
            var lesson = get(s, "api/lesson?id=9.9.2");
            assertThat(lesson.statusCode()).isEqualTo(200);
            var source = new Gson().fromJson(lesson.body(), Classroom.Lesson.class).files().getFirst();
            assertThat(source.content()).isEqualTo("// Créé à la main\n");
            assertThat(source.utf8()).isFalse();
            assertThat(lesson.body()).contains("\"lastResult\":\"Créé\"");

            String origin = "http://127.0.0.1:" + s.port();
            String path = "starter/src/main/java/Test.java";
            assertThat(save(s, new Classroom.Edit("9.9.2", path, "// Cree", "// Autre"), origin).statusCode())
                .isEqualTo(409);
            assertThat(save(s, new Classroom.Edit("9.9.2", path, source.content(), source.content()), origin)
                .statusCode()).isEqualTo(200);
            assertThat(Files.readAllBytes(file)).isEqualTo("// Créé à la main\n".getBytes(StandardCharsets.UTF_8));
            assertThat(new Gson().fromJson(get(s, "api/lesson?id=9.9.2").body(), Classroom.Lesson.class)
                .files().getFirst().utf8()).isTrue();

            Path md = temp.resolve("repo/.piscine/reports/9.9-2026-01-02-0900.md");
            Files.write(md, "# Rapport — Créé\n".getBytes(TextFiles.WINDOWS_1252));
            var one = get(s, "api/report?name=9.9-2026-01-02-0900.md");
            assertThat(one.statusCode()).isEqualTo(200);
            assertThat(one.body()).contains("Créé");
        } finally {
            s.stop();
        }
    }

    @Test
    void lEnregistrementConserveLesDroitsDuFichier(@TempDir Path temp) throws Exception {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        GuiServer s = serverAvecWorkspace(temp);
        try {
            Path file = temp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java/Test.java");
            var shared = PosixFilePermissions.fromString("rw-r-----");
            Files.setPosixFilePermissions(file, shared);
            var edit = new Classroom.Edit("9.9.2", "starter/src/main/java/Test.java", "// TODO", "class Test {}");
            assertThat(save(s, edit, "http://127.0.0.1:" + s.port()).statusCode()).isEqualTo(200);
            assertThat(file).hasContent("class Test {}");
            assertThat(Files.getPosixFilePermissions(file)).isEqualTo(shared);
            try (var left = Files.list(file.getParent())) {
                assertThat(left).extracting(f -> f.getFileName().toString()).containsExactly("Test.java");
            }
        } finally {
            s.stop();
        }
    }

    /** Exercice du module 1 : la référence du catalogue et la copie de l’espace de travail. */
    private static void ecrireExoModule1(Path tmp, String dir, int position, String name, String reference,
                                         String workspace) throws Exception {
        Path exo = tmp.resolve("piscine/exercises").resolve(dir);
        Files.createDirectories(exo.resolve("starter/src/main/java"));
        Files.writeString(exo.resolve("metadata.yml"), "slug: " + dir.substring(6) + "\nmodule: 1\n"
            + "sous_groupe: \"1.9\"\nposition: " + position + "\nnotions: []\n");
        Files.writeString(exo.resolve("starter/src/main/java").resolve(name), reference);
        Path copy = Files.createDirectories(tmp.resolve("repo/exercises").resolve(dir).resolve("starter/src/main/java"));
        Files.writeString(copy.resolve(name), workspace);
    }

    private HttpResponse<String> trial(GuiServer s, String id, String input) throws Exception {
        var request = api(s, "api/trial").header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(new Gson().toJson(new Classroom.Trial(id, input)))).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void essaiLibreReserveAuxSourcesPrevues(@TempDir Path temp) throws Exception {
        preparerWorkspace(temp);
        String salut = """
            import java.util.Scanner;

            public class Salut {
                public static void main(String[] args) {
                    String nom = new Scanner(System.in).nextLine();
                    System.out.println("Bonjour " + nom + " !");
                }
            }
            """;
        // Le stagiaire a modifié son départ : c’est sa copie qui s’exécute, pas la référence.
        ecrireExoModule1(temp, "1.9.1-salut", 1, "Salut.java", salut, salut.replace("Bonjour", "Salut"));
        String calcul = "public class Calcul {\n    static int doubler(int x) { return 2 * x; }\n}\n";
        ecrireExoModule1(temp, "1.9.2-calcul", 2, "Calcul.java", calcul, calcul);
        // 9.9.2 a une méthode main, mais l’essai libre est réservé aux modules 1 et 2.
        String test = salut.replace("class Salut", "class Test");
        Files.writeString(temp.resolve("piscine/exercises/9.9.2-beta/starter/src/main/java/Test.java"), test);
        Files.writeString(temp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java/Test.java"), test);
        GuiServer s = demarrer(temp);
        try {
            assertThat(get(s, "api/trial").statusCode()).isEqualTo(405);
            var run = trial(s, "1.9.1", "Élodie");
            assertThat(run.statusCode()).isEqualTo(200);
            assertThat(run.body()).contains("\"exitCode\":0", "Salut Élodie !").doesNotContain("Bonjour");
            for (int i = 0; i < 5; i++) {
                // Un essai terminé libère la place avant sa réponse : la commande suivante passe.
                assertThat(trial(s, "1.9.1", "Lina").statusCode()).isEqualTo(200);
                assertThat(post(s, "api/terminal", "{\"cmd\":\"help\"}").body()).doesNotContain("déjà en cours");
            }
            for (String id : List.of("1.9.2", "9.9.2", "../inconnu", "1.1.1")) {
                assertThat(trial(s, id, "1").statusCode()).as(id).isEqualTo(404);
            }
            assertThat(trial(s, "1.9.1", null).statusCode()).isEqualTo(400);
        } finally {
            s.stop();
        }
    }

    /**
     * Requête HTTP écrite à la main : HttpClient ne laisse pas choisir l’en-tête Host. Elle porte la
     * bonne clé de session : un refus vient donc du contrôle Host/Origin.
     */
    private static String brut(GuiServer s, String method, String path, String host, String origin, String body)
            throws Exception {
        var request = new StringBuilder(method + " " + path + " HTTP/1.1\r\nHost: " + host + "\r\n"
            + "X-Piscine-Cle: " + s.key() + "\r\n");
        if (origin != null) request.append("Origin: ").append(origin).append("\r\n");
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        request.append("Content-Type: application/json\r\nContent-Length: ").append(bytes.length)
            .append("\r\nConnection: close\r\n\r\n").append(body);
        return brut(s, request.toString());
    }

    private static String brut(GuiServer s, String request) throws Exception {
        try (var socket = new Socket("127.0.0.1", s.port())) {
            socket.setSoTimeout(10_000);
            var out = socket.getOutputStream();
            out.write(request.getBytes(StandardCharsets.UTF_8));
            out.flush();
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Rebinding DNS : une page de evil.example dont le nom est ensuite résolu en 127.0.0.1 envoie
     * Host et Origin cohérents entre eux. Seule la comparaison de Host avec le port local la bloque.
     */
    @Test
    void unNomDHoteEtrangerEstRefuse(@TempDir Path tmp) throws Exception {
        preparerWorkspace(tmp);
        var opened = new ArrayList<List<String>>();
        GuiServer s = demarrer(tmp, (command, directory) -> opened.add(command));
        try {
            int port = s.port();
            String evil = "evil.example:" + port;
            for (String host : List.of(evil, "127.0.0.1:" + (port + 1), "127.0.0.1")) {
                assertThat(brut(s, "GET", "/api/state", host, null, "")).as(host)
                    .startsWith("HTTP/1.1 403").contains("Accès local uniquement").doesNotContain("branch");
            }
            // HTTP/1.0 autorise l’absence de Host ; en HTTP/1.1, le serveur du JDK la refuse lui-même.
            assertThat(brut(s, "GET /api/state HTTP/1.0\r\n\r\n")).startsWith("HTTP/1.1 403");
            assertThat(brut(s, "POST", "/api/terminal", evil, "http://" + evil, "{\"cmd\":\"help\"}"))
                .startsWith("HTTP/1.1 403").doesNotContain("Commandes supportées");
            assertThat(brut(s, "POST", "/api/open", evil, "http://" + evil, "{\"target\":\"terminal\"}"))
                .startsWith("HTTP/1.1 403");
            assertThat(opened).isEmpty();

            for (String local : List.of("127.0.0.1:" + port, "localhost:" + port)) {
                assertThat(brut(s, "GET", "/api/state", local, null, "")).as(local)
                    .startsWith("HTTP/1.1 200").contains("\"branch\":\"main\"");
                assertThat(brut(s, "POST", "/api/open", local, "http://" + local, "{\"target\":\"terminal\"}"))
                    .as(local).startsWith("HTTP/1.1 200");
            }
            assertThat(opened).hasSize(2);
        } finally {
            s.stop();
        }
    }

    /** Une page d’un autre site ne peut ni lancer une commande, ni exécuter un programme, ni ouvrir un outil. */
    @Test
    void uneAutreOrigineNePeutRienModifier(@TempDir Path tmp) throws Exception {
        preparerWorkspace(tmp);
        var opened = new ArrayList<List<String>>();
        GuiServer s = demarrer(tmp, (command, directory) -> opened.add(command));
        try {
            Path file = tmp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java/Test.java");
            var requests = List.of(
                List.of("api/terminal", "{\"cmd\":\"help\"}"),
                List.of("api/trial", "{\"id\":\"9.9.2\",\"input\":\"1\"}"),
                List.of("api/open", "{\"target\":\"explorer\"}"),
                List.of("api/save", new Gson().toJson(new Classroom.Edit("9.9.2",
                    "starter/src/main/java/Test.java", "// TODO", "// modifié"))),
                List.of("api/pratique", "{\"type\":\"game\",\"id\":\"signaux\",\"value\":1,\"attempt\":0}"),
                List.of("api/accompagnement", "{\"type\":\"mode\",\"value\":\"accompagne\"}"));
            for (String origin : List.of("http://evil.example", "null", "http://localhost:" + s.port())) {
                for (var request : requests) {
                    var r = http.send(api(s, request.get(0))
                        .header("Content-Type", "application/json").header("Origin", origin)
                        .POST(HttpRequest.BodyPublishers.ofString(request.get(1))).build(),
                        HttpResponse.BodyHandlers.ofString());
                    assertThat(r.statusCode()).as(origin + " " + request.get(0)).isEqualTo(403);
                    assertThat(r.body()).isEqualTo("Accès local uniquement");
                }
            }
            assertThat(opened).isEmpty();
            assertThat(file).hasContent("// TODO");
            assertThat(tmp.resolve("repo/.piscine/carnet-v1.json")).doesNotExist();
        } finally {
            s.stop();
        }
    }

    private HttpResponse<String> post(GuiServer s, String path, String json) throws Exception {
        var request = api(s, path).header("Content-Type", "application/json")
            .header("Origin", "http://127.0.0.1:" + s.port()).POST(HttpRequest.BodyPublishers.ofString(json)).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void carnetEtEntrainementPassentParLHttp(@TempDir Path tmp) throws Exception {
        preparerWorkspace(tmp);
        Path ateliers = Files.createDirectories(tmp.resolve("piscine/ateliers"));
        Files.writeString(ateliers.resolve("indices.json"), "{\"9.9.2\":[\"Relisez le sujet\",\"Comparez\"]}");
        Files.writeString(ateliers.resolve("revisions.json"), """
            [{"id":"r1-1","step":1,"title":"Essai","prompt":"Que vaut ce calcul ?","code":"1 + 1",
              "choices":["1","2"],"answer":1,"why":"Une addition.","lesson":"9.9.2"}]
            """);
        String unit = """
            {"skill":"Calcul","focus":"Résultat","tip":"Lisez","repair":"Tracez","course":"1-2","drills":[
              {"prompt":"Premier","code":"20-3","answers":["17"],"why":"Une soustraction."},
              {"prompt":"Deuxième","code":"2+1","answers":["3"],"why":"Une addition."},
              {"prompt":"Troisième","code":"2*2","answers":["4"],"why":"Un produit."}]}
            """;
        Path autonomie = Files.createDirectories(ateliers.resolve("autonomie"));
        Files.writeString(autonomie.resolve("guide.json"), "[" + String.join(",", Collections.nCopies(9, unit)) + "]");
        for (int i = 1; i <= 9; i++) {
            Files.writeString(Files.createDirectories(autonomie.resolve("epreuve-" + i)).resolve("sujet.md"),
                "# Examen " + i);
        }
        GuiServer s = demarrer(tmp);
        try {
            var book = get(s, "api/aventure");
            assertThat(book.statusCode()).isEqualTo(200);
            assertThat(book.body()).contains("Que vaut ce calcul").doesNotContain("Une addition.", "Relisez");
            var hint = post(s, "api/pratique", "{\"type\":\"hint\",\"id\":\"9.9.2\",\"value\":1}");
            assertThat(hint.statusCode()).isEqualTo(200);
            assertThat(hint.body()).isEqualTo("[\"Relisez le sujet\"]");
            String review = "{\"type\":\"review\",\"id\":\"r1-1\",\"value\":1,\"attempt\":0}";
            var feedback = post(s, "api/pratique", review);
            assertThat(feedback.statusCode()).isEqualTo(200);
            assertThat(feedback.body()).contains("\"ok\":true", "Une addition.");
            var again = post(s, "api/pratique", review);
            assertThat(again.statusCode()).isEqualTo(409);
            assertThat(again.body()).contains("déjà été enregistrée");
            assertThat(http.send(api(s, "api/pratique")
                .header("Origin", "http://127.0.0.1:" + s.port())
                .POST(HttpRequest.BodyPublishers.ofString(review)).build(), HttpResponse.BodyHandlers.ofString())
                .statusCode()).isEqualTo(415);
            assertThat(get(s, "api/aventure").body()).contains("Relisez le sujet", "\"attempts\":1");
            assertThat(tmp.resolve("repo/.piscine/carnet-v1.json")).exists();

            var guide = get(s, "api/autonomie");
            assertThat(guide.statusCode()).isEqualTo(200);
            assertThat(guide.body()).contains("\"solo\":true", "Premier", "Examen 1").doesNotContain("soustraction");
            var drill = post(s, "api/accompagnement", "{\"type\":\"drill\",\"step\":1,\"attempt\":0,\"value\":\" 17 \"}");
            assertThat(drill.statusCode()).isEqualTo(200);
            assertThat(drill.body()).contains("\"ok\":true", "Une soustraction.");
            assertThat(post(s, "api/accompagnement", "{\"type\":\"mode\",\"value\":\"accompagne\"}").statusCode())
                .isEqualTo(200);
            assertThat(get(s, "api/autonomie").body()).contains("\"solo\":false", "Deuxième");
        } finally {
            s.stop();
        }
    }

    @Test
    void correctionSurDemandeApresUnVraiEssai(@TempDir Path temp) throws Exception {
        GuiServer s = serverAvecWorkspace(temp);
        try {
            var req = api(s, "api/lesson?id=9.9.2&correction=1").build();
            assertThat(http.send(req, HttpResponse.BodyHandlers.ofString()).body())
                .contains("Lisez le code.", "// TODO").doesNotContain("Une piste");
            Path report = temp.resolve("repo/exercises/9.9.2-beta/.piscine/reports/9.9.2.json");
            Files.createDirectories(report.getParent());
            Files.writeString(report, "{\"results\":{\"preparation\":{\"status\":\"TODO\"}}}");
            assertThat(http.send(req, HttpResponse.BodyHandlers.ofString()).body()).doesNotContain("Une piste");
            Files.writeString(report, "{\"results\":{\"compile\":{\"messages\":[\"Erreur\"],\"suggestions\":[]}}}");
            assertThat(http.send(req, HttpResponse.BodyHandlers.ofString()).body())
                .contains("Une piste", "Erreur");
            var simple = api(s, "api/lesson?id=9.9.2").build();
            assertThat(http.send(simple, HttpResponse.BodyHandlers.ofString()).body()).doesNotContain("Une piste");
        } finally {
            s.stop();
        }
    }

    @Test
    void unFichierDeContenuAbimeNEmpechePasLeDemarrage(@TempDir Path tmp) throws Exception {
        preparerWorkspace(tmp);
        Path ateliers = Files.createDirectories(tmp.resolve("piscine/ateliers"));
        Files.writeString(ateliers.resolve("revisions.json"), "[{\"id\":\"r1-1\",\"why\":\"Une phrase coup");
        Files.write(ateliers.resolve("indices.json"), new byte[]{'{', '"', (byte) 0xE9, '"', ':', '['});
        GuiServer s = demarrer(tmp);
        try {
            var r = http.send(api(s, "api/aventure").build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(r.statusCode()).isEqualTo(200);
            assertThat(r.body()).contains("revisions.json", "indices.json", "\"cards\":[]");
            assertThat(get(s, "api/progress").statusCode()).isEqualTo(200);
        } finally {
            s.stop();
        }
    }

    private HttpResponse<String> get(GuiServer s, String path) throws Exception {
        return http.send(api(s, path).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void reports_liste_et_sert_les_rapports(@TempDir Path tmp) throws Exception {
        GuiServer s = serverAvecWorkspace(tmp);
        try {
            var list = http.send(api(s, "/api/reports").build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(list.body()).contains("9.9-2026-01-01-0900.md");

            var one = http.send(api(s, "/api/report?name=9.9-2026-01-01-0900.md").build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(one.statusCode()).isEqualTo(200);
            assertThat(one.body()).contains("Rapport moulinette");

            var bad = http.send(api(s, "/api/report?name=../../secret.md").build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(bad.statusCode()).isEqualTo(404);
        } finally {
            s.stop();
        }
    }

    /** Appel d’un autre programme du poste : Host local, sans Origin, sans clé ou avec {@code cle}. */
    private HttpResponse<String> sansLaBonneCle(GuiServer s, String method, String path, String cle) throws Exception {
        var builder = HttpRequest.newBuilder(s.url().resolve(path)).header("Content-Type", "application/json");
        if (cle != null) builder.header("X-Piscine-Cle", cle);
        builder.method(method, method.equals("GET") ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(switch (path) {
                case "api/terminal" -> "{\"cmd\":\"help\"}";
                case "api/open" -> "{\"target\":\"terminal\"}";
                default -> new Gson().toJson(new Classroom.Edit("9.9.2", "starter/src/main/java/Test.java",
                    "// TODO", "class Pirate {}"));
            }));
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static final List<List<String>> ROUTES_SENSIBLES = List.of(List.of("GET", "api/state"),
        List.of("POST", "api/terminal"), List.of("POST", "api/save"), List.of("POST", "api/open"));

    /**
     * L’application installée n’a pas de console : le refus renvoie vers l’entrée du menu de l’icône, et
     * non vers l’exécutable qui lancerait une seconde instance. La première phrase sert de repère aux
     * tableaux de dépannage de la documentation.
     */
    @Test
    void leRefusDeCleCiteLEntreeDuMenuDeLIcone() {
        assertThat(GuiServer.KEY_REFUSED)
            .startsWith("Clé de session absente ou périmée. ")
            .contains("clic droit", "choisissez " + Main.OPEN_ITEM + ".", "Ne relancez pas l’application")
            .doesNotContain("adresse");
    }

    /** Un autre programme du poste, ou d’un autre compte, joint le port local mais ignore la clé. */
    @Test
    void unAppelSansCleDeSessionEstRefuse(@TempDir Path tmp) throws Exception {
        preparerWorkspace(tmp);
        var opened = new ArrayList<List<String>>();
        GuiServer s = demarrer(tmp, (command, directory) -> opened.add(command));
        try {
            for (var route : ROUTES_SENSIBLES) {
                var r = sansLaBonneCle(s, route.get(0), route.get(1), null);
                assertThat(r.statusCode()).as(route.get(1)).isEqualTo(403);
                assertThat(r.body()).as(route.get(1)).isEqualTo(GuiServer.KEY_REFUSED)
                    .startsWith("Clé de session absente ou périmée.")
                    .doesNotContain("branch", "Commandes supportées");
            }
            assertThat(opened).isEmpty();
            assertThat(tmp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java/Test.java")).hasContent("// TODO");
        } finally {
            s.stop();
        }
    }

    @Test
    void uneCleErroneeEstRefuseeEtLaBonneAcceptee(@TempDir Path tmp) throws Exception {
        preparerWorkspace(tmp);
        var opened = new ArrayList<List<String>>();
        GuiServer s = demarrer(tmp, (command, directory) -> opened.add(command));
        try {
            String cle = s.key();
            String unCaractereDifferent = (cle.charAt(0) == 'A' ? "B" : "A") + cle.substring(1);
            for (String fausse : List.of(unCaractereDifferent, cle.substring(1), cle + "A", "", GuiServer.randomKey())) {
                for (var route : ROUTES_SENSIBLES) {
                    assertThat(sansLaBonneCle(s, route.get(0), route.get(1), fausse).statusCode())
                        .as(route.get(1) + " avec " + fausse).isEqualTo(403);
                }
            }
            assertThat(opened).isEmpty();
            assertThat(tmp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java/Test.java")).hasContent("// TODO");

            var state = sansLaBonneCle(s, "GET", "api/state", cle);
            assertThat(state.statusCode()).isEqualTo(200);
            assertThat(state.body()).contains("\"branch\":\"main\"");
            assertThat(sansLaBonneCle(s, "POST", "api/terminal", cle).body()).contains("Commandes supportées");
            assertThat(sansLaBonneCle(s, "POST", "api/open", cle).statusCode()).isEqualTo(200);
            assertThat(opened).hasSize(1);
            assertThat(sansLaBonneCle(s, "POST", "api/save", cle).statusCode()).isEqualTo(200);
            assertThat(tmp.resolve("repo/exercises/9.9.2-beta/starter/src/main/java/Test.java"))
                .hasContent("class Pirate {}");
        } finally {
            s.stop();
        }
    }

    /** Les fichiers statiques sont du contenu public : la page doit se charger avant de connaître la clé. */
    @Test
    void lesFichiersStatiquesRestentPublics() throws Exception {
        for (String path : List.of("/", "/index.html", "/cle.js", "/app.js", "/dashboard.js", "/cap/index.html",
                "/cap/mer.js", "/parcours.json")) {
            var r = http.send(HttpRequest.newBuilder(server.url().resolve(path)).build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(r.statusCode()).as(path).isEqualTo(200);
        }
    }

    @Test
    void laPageChargeLaCleAvantLesScriptsQuiAppellentLApi() throws Exception {
        String page = get("/").body();
        assertThat(page.indexOf("src=\"/cle.js\"")).isPositive()
            .isLessThan(page.indexOf("src=\"/app.js\"")).isLessThan(page.indexOf("src=\"/dashboard.js\""));
        assertThat(server.launchUrl()).hasToString(server.url() + "?cle=" + server.key());
    }

    @Test
    void laCleDeSessionEstAleatoireEtBienFormee() {
        String cle = GuiServer.randomKey();
        assertThat(cle).hasSize(43).matches(GuiServer.KEY);
        assertThat(GuiServer.randomKey()).isNotEqualTo(cle);
        assertThat(server.key()).matches(GuiServer.KEY);
        var ctx = new ReplContext(Paths.get("."), new StubGit(), null, Mode.LOCAL);
        var session = ConsoleSession.of(ctx, CommandRegistry.defaults(null));
        for (String invalide : java.util.Arrays.asList(null, "", "trop-courte", "x".repeat(31) + "!")) {
            assertThatThrownBy(() -> GuiServer.start(session, 0, null, invalide))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
