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
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.attribute.PosixFilePermissions;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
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

    private HttpResponse<String> post(String path, String body) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + path))
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + path)).build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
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
        assertThat(r.body()).contains("\"branch\":\"main\"");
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
        return GuiServer.start(ConsoleSession.of(ctx, CommandRegistry.defaults(null)), 0, null, launcher);
    }

    private HttpResponse<String> open(GuiServer s, String json) throws Exception {
        var request = HttpRequest.newBuilder(s.url().resolve("api/open"))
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
            var r = http.send(HttpRequest.newBuilder(
                    URI.create("http://127.0.0.1:" + s.port() + "/api/progress")).build(),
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
        var request = HttpRequest.newBuilder(s.url().resolve("api/save"))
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

    @Test
    void essaiLibreReserveAuxSourcesPrevues(@TempDir Path temp) throws Exception {
        GuiServer s = serverAvecWorkspace(temp);
        try {
            var url = s.url().resolve("api/trial");
            assertThat(http.send(HttpRequest.newBuilder(url).build(), HttpResponse.BodyHandlers.ofString())
                .statusCode()).isEqualTo(405);
            for (String id : List.of("9.9.2", "../inconnu", "1.1.1")) {
                var req = HttpRequest.newBuilder(url).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(new Gson().toJson(new Classroom.Trial(id, "1")))).build();
                assertThat(http.send(req, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(404);
            }
        } finally {
            s.stop();
        }
    }

    @Test
    void correctionSurDemandeApresUnVraiEssai(@TempDir Path temp) throws Exception {
        GuiServer s = serverAvecWorkspace(temp);
        try {
            var req = HttpRequest.newBuilder(s.url().resolve("api/lesson?id=9.9.2&correction=1")).build();
            assertThat(http.send(req, HttpResponse.BodyHandlers.ofString()).body())
                .contains("Lisez le code.", "// TODO").doesNotContain("Une piste");
            Path report = temp.resolve("repo/exercises/9.9.2-beta/.piscine/reports/9.9.2.json");
            Files.createDirectories(report.getParent());
            Files.writeString(report, "{\"results\":{\"preparation\":{\"status\":\"TODO\"}}}");
            assertThat(http.send(req, HttpResponse.BodyHandlers.ofString()).body()).doesNotContain("Une piste");
            Files.writeString(report, "{\"results\":{\"compile\":{\"messages\":[\"Erreur\"],\"suggestions\":[]}}}");
            assertThat(http.send(req, HttpResponse.BodyHandlers.ofString()).body())
                .contains("Une piste", "Erreur");
            var simple = HttpRequest.newBuilder(s.url().resolve("api/lesson?id=9.9.2")).build();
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
            var r = http.send(HttpRequest.newBuilder(s.url().resolve("api/aventure")).build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(r.statusCode()).isEqualTo(200);
            assertThat(r.body()).contains("revisions.json", "indices.json", "\"cards\":[]");
            assertThat(get(s, "api/progress").statusCode()).isEqualTo(200);
        } finally {
            s.stop();
        }
    }

    private HttpResponse<String> get(GuiServer s, String path) throws Exception {
        return http.send(HttpRequest.newBuilder(s.url().resolve(path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void reports_liste_et_sert_les_rapports(@TempDir Path tmp) throws Exception {
        GuiServer s = serverAvecWorkspace(tmp);
        try {
            var list = http.send(HttpRequest.newBuilder(
                    URI.create("http://127.0.0.1:" + s.port() + "/api/reports")).build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(list.body()).contains("9.9-2026-01-01-0900.md");

            var one = http.send(HttpRequest.newBuilder(
                    URI.create("http://127.0.0.1:" + s.port() + "/api/report?name=9.9-2026-01-01-0900.md")).build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(one.statusCode()).isEqualTo(200);
            assertThat(one.body()).contains("Rapport moulinette");

            var bad = http.send(HttpRequest.newBuilder(
                    URI.create("http://127.0.0.1:" + s.port() + "/api/report?name=../../secret.md")).build(),
                HttpResponse.BodyHandlers.ofString());
            assertThat(bad.statusCode()).isEqualTo(404);
        } finally {
            s.stop();
        }
    }
}
