package piscine.moulinette.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import piscine.moulinette.console.ConsoleSession;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.console.gamification.AdaptateurCatalogue;
import piscine.moulinette.console.gamification.Gamification;
import piscine.moulinette.console.gamification.Profil;
import piscine.moulinette.console.trigger.MoulinetteRunner;
import piscine.moulinette.console.workspace.ExerciseEntry;
import piscine.moulinette.console.workspace.SousGroupe;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Serveur HTTP local de la GUI : expose une {@link ConsoleSession} en JSON et sert
 * le frontend statique embarqué (classpath {@code /web}). Lié à 127.0.0.1 uniquement.
 *
 * <p>Les routes {@code /api/*} exigent un Host local, refusent les Origin étrangères et
 * demandent la clé de session du lancement dans l'en-tête {@code X-Piscine-Cle}. Le Host et
 * l'Origin arrêtent les pages web. La clé arrête les programmes qui joignent le port local sans
 * la connaître, par exemple ceux d'un autre compte. Elle ne protège pas des programmes lancés
 * sous le compte du stagiaire ; ses limites sont décrites dans docs/architecture-moulinette.md.
 */
public final class GuiServer {

    private static final Pattern REPORT_NAME = Pattern.compile("[A-Za-z0-9._-]+\\.md");
    /** Forme d'une clé de session : base64url sans remplissage, 32 à 128 caractères. */
    static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]{32,128}");
    static final String KEY_HEADER = "X-Piscine-Cle";
    /**
     * Début reconnu par l'interface pour afficher ce refus tel quel. L'application installée n'a pas de
     * console : seule l'entrée du menu de l'icône (Main) rouvre la page avec la clé. Relancer l'application
     * démarrerait une seconde instance sur le même espace de travail.
     */
    static final String KEY_REFUSED = "Clé de session absente ou périmée. Près de l’horloge, faites un clic droit "
        + "sur l’icône Piscine Java (au besoin, cliquez d’abord sur la flèche ^), puis choisissez "
        + Main.OPEN_ITEM + ". Ne relancez pas l’application : elle tourne déjà.";
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final Gson JSON = new GsonBuilder().serializeNulls().create();

    /** Lance l’explorateur de fichiers ou le terminal du système dans un dossier. */
    @FunctionalInterface
    interface Launcher {
        void open(List<String> command, Path directory) throws IOException;
    }

    private static final Launcher SYSTEM = (command, directory) ->
        new ProcessBuilder(command).directory(directory.toFile()).start();

    private final AtomicBoolean executing = new AtomicBoolean();
    private final Launcher launcher;
    private final Classroom classroom;
    private final Notebook notebook;
    private final OfflineGuide guide;
    private final HttpServer server;
    private final ConsoleSession session;
    private final String coursesUrl; // URL du site de cours (serveur dédié), peut être null
    private final String key;
    private final List<String> notices;

    private GuiServer(HttpServer server, ConsoleSession session, String coursesUrl, String key, List<String> notices,
                      Launcher launcher) {
        this.server = server;
        this.launcher = launcher;
        this.session = session;
        this.key = key;
        this.notices = Stream.concat(notices.stream(), session.notices().stream()).toList();
        this.classroom = new Classroom(session);
        this.notebook = new Notebook(session.catalog() == null ? null : session.catalog().contentRoot(),
            session.repoRoot(), java.time.Clock.systemDefaultZone());
        notebook.warnings().forEach(warning -> System.err.println("[gui] " + warning));
        this.guide = new OfflineGuide(session.catalog() == null ? null : session.catalog().contentRoot(),
            session.repoRoot());
        this.coursesUrl = coursesUrl;
    }

    /** Démarre sur {@code port} (0 = port éphémère libre) avec une clé aléatoire, lisible par {@link #key()}. */
    public static GuiServer start(ConsoleSession session, int port) {
        return start(session, port, null, randomKey());
    }

    /**
     * Variante avec site de cours et clé de session. Le site Docusaurus est construit avec
     * {@code baseUrl: '/'} (assets en chemins absolus) : il est servi à la racine de son propre
     * serveur ({@code CourseSiteServer}) et la GUI ne fait que pointer dessus.
     */
    public static GuiServer start(ConsoleSession session, int port, String coursesUrl, String key) {
        return start(session, port, coursesUrl, key, List.of());
    }

    /**
     * Variante avec les messages du lancement préparés avant la session (espace de travail mis
     * de côté) : ils s’affichent en haut des pages et sous la bannière du terminal, avant ceux de la session.
     */
    public static GuiServer start(ConsoleSession session, int port, String coursesUrl, String key, List<String> notices) {
        return start(session, port, coursesUrl, key, notices, SYSTEM);
    }

    static GuiServer start(ConsoleSession session, int port, String coursesUrl, String key, List<String> notices,
                           Launcher launcher) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Clé de session invalide");
        }
        try {
            var addr = new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port);
            HttpServer s = HttpServer.create(addr, 0);
            GuiServer gui = new GuiServer(s, session, coursesUrl, key, notices, launcher);
            s.createContext("/", gui::handleStatic);
            gui.route("/api/terminal", gui::handleTerminal);
            gui.route("/api/state", gui::handleState);
            gui.route("/api/profil", gui::handleProfil);
            gui.route("/api/progress", gui::handleProgress);
            gui.route("/api/reports", gui::handleReports);
            gui.route("/api/report", gui::handleReport);
            gui.route("/api/open", gui::handleOpen);
            gui.route("/api/lesson", gui::handleLesson);
            gui.route("/api/save", gui::handleSave);
            gui.route("/api/trial", gui::handleTrial);
            gui.route("/api/aventure", ex -> sendJson(ex, gui.notebook.snapshot()));
            gui.route("/api/pratique", gui::handlePractice);
            gui.route("/api/autonomie", ex -> sendJson(ex, gui.guide.snapshot()));
            gui.route("/api/accompagnement", gui::handlePractice);
            s.setExecutor(Thread::startVirtualThread);
            s.start();
            return gui;
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de démarrer le serveur GUI", e);
        }
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public URI url() {
        return URI.create("http://127.0.0.1:" + port() + "/");
    }

    /** Adresse à ouvrir dans le navigateur : la page la range puis la retire de la barre d'adresse. */
    public URI launchUrl() {
        return URI.create(url() + "?cle=" + key);
    }

    String key() {
        return key;
    }

    /** 32 octets aléatoires en base64url sans remplissage (43 caractères). */
    static String randomKey() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public void stop() {
        server.stop(0);
    }

    private void route(String path, HttpHandler handler) {
        server.createContext(path, ex -> {
            String host = ex.getRequestHeaders().getFirst("Host");
            String origin = ex.getRequestHeaders().getFirst("Origin");
            if (!(("127.0.0.1:" + port()).equals(host) || ("localhost:" + port()).equals(host))
                    || (origin != null && !origin.equals("http://" + host))) {
                respond(ex, 403, "text/plain", "Accès local uniquement");
                return;
            }
            String given = ex.getRequestHeaders().getFirst(KEY_HEADER);
            if (given == null || !MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8),
                    key.getBytes(StandardCharsets.UTF_8))) {
                respond(ex, 403, "text/plain", KEY_REFUSED);
                return;
            }
            boolean write = path.equals("/api/save") || path.equals("/api/terminal")
                || path.equals("/api/open") || path.equals("/api/trial") || path.equals("/api/pratique")
                || path.equals("/api/accompagnement");
            if (!path.equals(ex.getRequestURI().getPath())) {
                respond(ex, 404, "text/plain", "Ressource inconnue");
                return;
            }
            if (!(write ? "POST" : "GET").equals(ex.getRequestMethod())) {
                respond(ex, 405, "text/plain", "Méthode non autorisée");
                return;
            }
            ex.getResponseHeaders().set("Cache-Control", "no-store");
            ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
            try {
                handler.handle(ex);
            } catch (IllegalArgumentException | JsonParseException e) {
                respond(ex, 400, "text/plain", "Requête incorrecte");
            } catch (NoSuchElementException e) {
                respond(ex, 404, "text/plain", "Exercice ou fichier introuvable");
            } catch (IOException e) {
                respond(ex, 500, "text/plain", "Accès impossible au dossier de travail. " + e.getMessage());
            }
        });
    }

    private static String body(HttpExchange ex) throws IOException {
        byte[] bytes = ex.getRequestBody().readNBytes(1_000_001);
        if (bytes.length > 1_000_000) throw new IllegalArgumentException("Requête trop grande");
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static void sendJson(HttpExchange ex, Object value) throws IOException {
        respond(ex, 200, "application/json; charset=utf-8", JSON.toJson(value));
    }

    private void handleLesson(HttpExchange ex) throws IOException {
        String query = ex.getRequestURI().getQuery();
        if (query == null || !query.startsWith("id=")) throw new IllegalArgumentException();
        String id = query.substring(3).split("&", 2)[0];
        sendJson(ex, classroom.lesson(id, query.endsWith("&correction=1")));
    }

    private void handleSave(HttpExchange ex) throws IOException {
        if (!"application/json".equalsIgnoreCase(ex.getRequestHeaders().getFirst("Content-Type"))) {
            respond(ex, 415, "text/plain", "JSON attendu");
            return;
        }
        var edit = JSON.fromJson(body(ex), Classroom.Edit.class);
        if (edit == null) throw new IllegalArgumentException();
        synchronized (session) {
            if (!classroom.save(edit)) {
                respond(ex, 409, "text/plain", "Le fichier a changé dans un autre éditeur. "
                    + "Copiez vos modifications puis rechargez le fichier.");
                return;
            }
        }
        sendJson(ex, Map.of("ok", true));
    }

    private void handlePractice(HttpExchange ex) throws IOException {
        if (!"application/json".equalsIgnoreCase(ex.getRequestHeaders().getFirst("Content-Type"))) {
            respond(ex, 415, "text/plain", "JSON attendu");
            return;
        }
        try {
            if (ex.getRequestURI().getPath().equals("/api/accompagnement")) {
                sendJson(ex, guide.apply(JSON.fromJson(body(ex), OfflineGuide.Action.class)));
            } else {
                sendJson(ex, notebook.apply(JSON.fromJson(body(ex), Notebook.Action.class)));
            }
        } catch (Notebook.StaleAttempt e) {
            respond(ex, 409, "text/plain", "Cette activité a déjà été enregistrée. Actualisez la page.");
        }
    }

    private void handleTrial(HttpExchange ex) throws IOException {
        if (!"application/json".equalsIgnoreCase(ex.getRequestHeaders().getFirst("Content-Type"))) {
            respond(ex, 415, "text/plain", "JSON attendu");
            return;
        }
        var trial = JSON.fromJson(body(ex), Classroom.Trial.class);
        if (!executing.compareAndSet(false, true)) {
            sendJson(ex, CommandResult.error("Une commande est déjà en cours. Attendez son résultat.\n"));
            return;
        }
        CommandResult result;
        try {
            synchronized (session) {
                result = classroom.runTrial(trial);
            }
        } finally {
            executing.set(false);
        }
        // Réponse envoyée après la libération : la commande suivante du navigateur n’est pas refusée.
        sendJson(ex, result);
    }

    private record TerminalInput(String cmd, String lesson) {}

    private void handleTerminal(HttpExchange ex) throws IOException {
        var input = JSON.fromJson(body(ex), TerminalInput.class);
        if (input == null || input.cmd() == null) throw new IllegalArgumentException();
        if (!executing.compareAndSet(false, true)) {
            sendJson(ex, CommandResult.error("Une commande est déjà en cours. Attendez son résultat.\n"));
            return;
        }
        CommandResult result;
        try {
            result = session.execute(input.cmd());
            try {
                guide.observe(input.lesson(), input.cmd(), result);
            } catch (IOException ignored) {
                // Le verdict du programme reste visible. Le guide affiche ses propres erreurs de lecture.
            }
        } catch (Exception e) {
            result = new CommandResult(3, "Erreur technique. Conservez le message et vérifiez le dossier de travail. " + e.getMessage(), false);
        } finally {
            executing.set(false);
        }
        sendJson(ex, result);
    }

    /**
     * {@code notices} : messages du démarrage (espace mis de côté, fichiers d’origine mis à jour),
     * affichés en haut des pages jusqu’au clic sur « Compris » et sous la bannière du terminal.
     */
    private record State(String branch, String repoRoot, String coursesUrl, boolean serverRunning, String activeLesson,
                         List<String> notices) {}

    private void handleState(HttpExchange ex) throws IOException {
        sendJson(ex, new State(session.currentBranch(), session.repoRoot().toString(), coursesUrl,
            session.serverRunning(), session.activeLesson(), notices));
    }

    /** Profil de jeu (XP, niveau, progression, badges) calculé à partir de progress.json. */
    private void handleProfil(HttpExchange ex) throws IOException {
        if (session.catalog() == null) {
            respond(ex, 200, "application/json",
                "{\"xp\":0,\"niveau\":1,\"titre\":\"Débutant\",\"xpProchain\":100,\"pct\":0,\"badges\":[]}");
            return;
        }
        Set<String> valides = MoulinetteRunner.Default.lireProgression(
            session.repoRoot().resolve(".piscine/progress.json"));
        Profil p = Gamification.evaluer(valides, AdaptateurCatalogue.exos(session.catalog()));
        sendJson(ex, Map.of("xp", p.xp(), "niveau", p.niveau(), "titre", p.titre(),
            "xpProchain", p.xpProchainNiveau(), "pct", p.progressionPourcent(),
            "badges", p.badges().stream()
                .map(b -> Map.of("nom", b.nom(), "description", b.description())).toList()));
    }

    /** L'ordre de validation concerne uniquement les exercices d'un même groupe. */
    private void handleProgress(HttpExchange ex) throws IOException {
        if (session.catalog() == null) { sendJson(ex, Map.of("modules", List.of(), "ateliers", List.of())); return; }
        Set<String> valides = MoulinetteRunner.Default.lireProgression(
            session.repoRoot().resolve(".piscine/progress.json"));
        Map<Integer, List<Object>> modules = new LinkedHashMap<>();
        for (SousGroupe group : session.catalog().sousGroupes()) {
            List<Object> items = new ArrayList<>();
            boolean current = true;
            for (ExerciseEntry e : group.exercices()) {
                boolean done = valides.contains(e.id());
                String status = done ? "done" : current ? "current" : "todo";
                items.add(Map.of("id", e.id(), "slug", e.slug(), "title", e.title(), "status", status,
                    "attempted", done || classroom.attempted(e)));
                if (!done) current = false;
            }
            int module = group.exercices().getFirst().module();
            modules.computeIfAbsent(module, k -> new ArrayList<>()).add(Map.of("id", group.id(), "exos", items));
        }
        sendJson(ex, Map.of("modules", modules.entrySet().stream()
            .map(entry -> Map.of("module", entry.getKey(), "sousGroupes", entry.getValue())).toList(),
            "ateliers", classroom.progress()));
    }

    private Path reportsDir() {
        return session.repoRoot().resolve(".piscine/reports");
    }

    private void handleReports(HttpExchange ex) throws IOException {
        List<String> names = new ArrayList<>();
        Path dir = reportsDir();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.list(dir)) {
                files.filter(p -> REPORT_NAME.matcher(p.getFileName().toString()).matches())
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified())
                        .thenComparing(Path::toString).reversed())
                    .forEach(p -> names.add(p.getFileName().toString()));
            }
        }
        sendJson(ex, Map.of("reports", names));
    }

    private void handleReport(HttpExchange ex) throws IOException {
        String query = ex.getRequestURI().getQuery();
        String name = (query != null && query.startsWith("name=")) ? query.substring(5) : null;
        if (name == null || !REPORT_NAME.matcher(name).matches()) {
            respond(ex, 404, "text/plain", "rapport introuvable");
            return;
        }
        Path file = reportsDir().resolve(name);
        if (!Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) { respond(ex, 404, "text/plain", "rapport introuvable"); return; }
        respond(ex, 200, "text/markdown; charset=utf-8", TextFiles.text(file));
    }

    /**
     * Ouvre le workspace dans l'explorateur de fichiers ou un terminal (fire-and-forget). Un outil
     * absent du système (xdg-open, x-terminal-emulator…) n’est pas une panne du dossier de travail :
     * le message nomme l’outil et donne le chemin à ouvrir soi-même.
     */
    private record OpenInput(String target, String id, String path) {}

    private void handleOpen(HttpExchange ex) throws IOException {
        var request = JSON.fromJson(body(ex), OpenInput.class);
        if (request == null) throw new IllegalArgumentException();
        String target = request.target();
        Path directory = request.id() == null ? session.repoRoot() : classroom.folder(request.id(), request.path());
        String dir = directory.toAbsolutePath().toString();
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<String> cmd;
        if ("explorer".equals(target)) {
            cmd = os.contains("win") ? List.of("explorer.exe", dir)
                : os.contains("mac") ? List.of("open", dir)
                : List.of("xdg-open", dir);
        } else if ("terminal".equals(target)) {
            cmd = os.contains("win")
                ? List.of("cmd", "/c", "start", "powershell", "-NoExit")
                : os.contains("mac") ? List.of("open", "-a", "Terminal", dir)
                : List.of("x-terminal-emulator", "--working-directory=" + dir);
        } else {
            respond(ex, 400, "application/json", "{\"error\":\"target inconnu\"}");
            return;
        }
        try {
            launcher.open(cmd, directory);
        } catch (IOException unavailable) {
            String tool = "explorer".equals(target) ? "l’explorateur de fichiers" : "un terminal";
            respond(ex, 501, "text/plain", "Piscine Java n’a pas pu ouvrir " + tool + " sur cet ordinateur ("
                + cmd.getFirst() + " introuvable ou refusé). Ouvrez vous-même ce dossier : " + dir);
            return;
        }
        sendJson(ex, Map.of("ok", true));
    }

    private void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        if (path.contains("..")) { respond(ex, 404, "text/plain", "introuvable"); return; }
        try (InputStream in = GuiServer.class.getResourceAsStream("/web" + path)) {
            if (in == null) { respond(ex, 404, "text/plain", "introuvable : " + path); return; }
            byte[] bytes = in.readAllBytes();
            ex.getResponseHeaders().set("Content-Type", contentType(path));
            ex.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'; object-src 'none'");
            ex.getResponseHeaders().set("Referrer-Policy", "no-referrer");
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
        } finally {
            ex.close();
        }
    }

    private static String contentType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (path.endsWith(".css")) return "text/css; charset=utf-8";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".ico")) return "image/x-icon";
        if (path.endsWith(".json")) return "application/json";
        if (path.endsWith(".woff2")) return "font/woff2";
        return "application/octet-stream";
    }

    private static void respond(HttpExchange ex, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType + (contentType.startsWith("text/plain") ? "; charset=utf-8" : ""));
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
