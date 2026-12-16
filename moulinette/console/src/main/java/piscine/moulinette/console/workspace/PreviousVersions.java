package piscine.moulinette.console.workspace;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import piscine.moulinette.console.git.GitClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

/**
 * Met à jour les fichiers d’origine que le stagiaire n’a jamais modifiés. L’initialisation ne recopie pas un
 * dossier {@code src} existant : sans cette mise à jour, un test corrigé après une version n’atteindrait pas
 * les espaces déjà créés.
 *
 * <p>Un fichier n’est remplacé que si son contenu a l’empreinte SHA-256 d’une version publiée de ce même
 * chemin. L’empreinte porte sur le texte normalisé : fins de ligne CRLF ramenées à LF et marque d’ordre des
 * octets retirée, car Git sous Windows ({@code core.autocrlf}) peut réécrire un fichier sans que le stagiaire
 * l’ait touché. Le manifeste est produit par {@code scripts/anciennes-versions.py}, qui applique la même
 * normalisation. Un fichier modifié, même d’un caractère, reste tel quel. Rien n’est supprimé.
 *
 * <p>Une classe fournie dont la nouvelle version retire une méthode que le code du stagiaire peut appeler
 * n’est pas citée dans le manifeste : le script la garde explicitement hors de la mise à jour.
 *
 * <p>Les fichiers remplacés sont enregistrés dans un commit à part ({@link #record}) : le rendu suivant
 * ({@code git add -A}) ne les mêle pas au travail du stagiaire.
 */
public final class PreviousVersions {
    /** Manifeste livré avec le contenu, relatif à la racine du contenu. */
    public static final String MANIFEST = "ateliers/versions-precedentes.json";

    private static final Gson JSON = new Gson();

    /** Dossier des fichiers en cours d’écriture, dans {@code .piscine/} que Git ignore. */
    static final String STAGING = ".piscine/maj";

    /** Message du commit qui enregistre les fichiers remplacés, à part du travail du stagiaire. */
    public static final String COMMIT_MESSAGE = "piscine: mise à jour des fichiers fournis";

    /**
     * Message lu par Git dans un fichier UTF-8 : passé en argument, son « à » deviendrait « ? » sous Linux avec
     * la locale C, où la JVM encode les arguments en ASCII.
     */
    static final String MESSAGE_FILE = STAGING + "/message.txt";

    /**
     * Dossier de hooks qui n’existe pas : aucun hook ne s’exécute, ni ceux copiés par {@code init.templateDir}
     * ni ceux de {@code core.hooksPath}. {@code --no-verify} n’arrête que pre-commit et commit-msg ; un
     * prepare-commit-msg bloqué ferait attendre le démarrage jusqu’au délai et laisserait {@code index.lock}.
     */
    static final String NO_HOOKS = STAGING + "/sans-hooks";

    /**
     * Chemins remplacés dont le commit n’a pas pu être créé, un par ligne, dans {@code .piscine/} que Git
     * ignore : le commit est retenté au démarrage suivant ({@link #pending}).
     */
    static final String PENDING = ".piscine/maj-en-attente.txt";

    /** Auteur du commit des fichiers remplacés : le journal ne l’attribue pas au stagiaire. */
    static final String AUTHOR = "Piscine Java <piscine@piscine.piscine>";

    /**
     * Présents dans {@code .git} pendant une autre écriture ou une opération Git en cours (fusion,
     * rebasage, cherry-pick, revert) : le commit est alors remis au démarrage suivant.
     */
    private static final List<String> GIT_BUSY = List.of("index.lock", "MERGE_HEAD", "CHERRY_PICK_HEAD",
        "REVERT_HEAD", "rebase-merge", "rebase-apply", "sequencer");

    /** Champs lus dans le manifeste : chemin dans l’espace de travail vers les empreintes publiées. */
    private record Manifest(Map<String, List<String>> fichiers) {}

    private PreviousVersions() {}

    /**
     * Remplace chaque fichier d’origine resté intact par sa version actuelle.
     *
     * @return chemins remplacés, relatifs à l’espace de travail, avec {@code /} pour séparateur
     */
    public static List<String> refresh(Path workspace, Path content) {
        Map<String, List<String>> manifest = read(content.resolve(MANIFEST));
        if (manifest.isEmpty()) return List.of();
        Path staging = workspace.resolve(STAGING);
        clean(staging);
        var refreshed = new ArrayList<String>();
        for (var entry : manifest.entrySet()) {
            try {
                if (refresh(workspace, content, staging, entry.getKey(), entry.getValue())) {
                    refreshed.add(entry.getKey());
                }
            } catch (IOException | InvalidPathException e) {
                // Fichier ouvert ailleurs ou protégé : il reste tel quel. Nouvel essai au prochain démarrage.
            }
        }
        clean(staging);
        return List.copyOf(refreshed);
    }

    /**
     * Enregistre les fichiers remplacés dans un commit à part, sur la branche courante. Sans lui, Git les
     * montre comme modifiés et le rendu suivant ({@code git add -A}) les mêle au travail du stagiaire.
     *
     * <p>Seuls ces chemins entrent dans le commit ({@code git commit -- <chemins>}) : les autres
     * modifications du stagiaire, indexées ou non, restent telles quelles. Au mieux et sans attente : rien
     * n’est fait sur une tête détachée, pendant une opération Git en cours ou une autre écriture de l’index.
     * Après un échec, les fichiers restent remplacés, non commités et retirés de l’index ; rien n’est levé.
     * La configuration de l’utilisateur ne peut pas bloquer le démarrage : aucun hook ({@link #NO_HOOKS}) et
     * pas de signature. L’auteur est {@link #AUTHOR} ; le commiteur garde l’identité que l’initialisation a
     * écrite dans le dépôt. Des chemins déjà identiques au dernier commit ne créent aucun commit vide.
     *
     * @param refreshed chemins relatifs à l’espace de travail, avec {@code /} pour séparateur
     * @return vrai si le commit a été créé
     */
    public static boolean record(Path workspace, List<String> refreshed, GitClient git) {
        if (refreshed.isEmpty() || busy(workspace.resolve(".git"))) return false;
        Path staging = workspace.resolve(STAGING);
        try {
            // Code 1 : tête détachée. Le commit n’appartiendrait à aucune branche.
            if (!git.run(workspace, List.of("symbolic-ref", "-q", "HEAD")).ok()) return false;
            // Écrit avant l’ajout : un échec ici ne laisse rien d’indexé.
            Files.createDirectories(staging);
            Files.writeString(workspace.resolve(MESSAGE_FILE), COMMIT_MESSAGE + "\n");
            // Un fichier fourni copié après la création de l’espace n’est peut-être pas encore suivi.
            if (!git.run(workspace, pathspecs(List.of("add"), refreshed)).ok()) return false;
            // Code 0 : rien ne diffère du dernier commit (déjà enregistrés, par exemple par un rendu).
            if (git.run(workspace, pathspecs(List.of("diff", "--cached", "--quiet"), refreshed)).ok()) return true;
            if (git.run(workspace, pathspecs(List.of("-c", "commit.gpgsign=false", "commit", "--no-verify",
                    "--quiet", "--author=" + AUTHOR, "-F", MESSAGE_FILE), refreshed)).ok()) {
                return true;
            }
            // L’index de ces chemins revient à son état d’avant : le stagiaire ne les trouve pas indexés.
            git.run(workspace, pathspecs(List.of("reset", "--quiet"), refreshed));
            return false;
        } catch (IOException | RuntimeException e) {
            return false;
        } finally {
            clean(staging);
        }
    }

    /**
     * Chemins d’un commit resté en attente qui ont encore exactement leur version actuelle : un fichier
     * modifié depuis par le stagiaire n’entre plus dans le commit des fichiers fournis.
     */
    public static List<String> pending(Path workspace, Path content) {
        Path list = workspace.resolve(PENDING);
        if (!Files.isRegularFile(list, LinkOption.NOFOLLOW_LINKS)) return List.of();
        var names = new ArrayList<String>();
        try {
            Path folder = workspace.resolve("ateliers").normalize();
            for (String line : Files.readAllLines(list, StandardCharsets.UTF_8)) {
                String name = line.strip();
                if (name.isEmpty()) continue;
                try {
                    Path target = workspace.resolve(name).normalize();
                    Path source = content.resolve(LocalWorkspaceInitializer.contentPath(name)).normalize();
                    if (target.startsWith(folder) && Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)
                            && Files.isRegularFile(source) && Arrays.equals(normalized(Files.readAllBytes(target)),
                            normalized(Files.readAllBytes(source)))) {
                        names.add(name);
                    }
                } catch (IOException | InvalidPathException e) {
                    // Fichier illisible : il sort de la liste, le stagiaire le garde tel quel.
                }
            }
        } catch (IOException e) {
            return List.of();
        }
        return List.copyOf(names);
    }

    /** Note les chemins dont le commit reste à faire, ou efface la note quand la liste est vide. Au mieux. */
    public static void remember(Path workspace, List<String> paths) {
        Path list = workspace.resolve(PENDING);
        try {
            if (paths.isEmpty()) {
                Files.deleteIfExists(list);
            } else {
                Files.createDirectories(list.getParent());
                Files.write(list, paths, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            // Sans note, ces fichiers resteront non commités : ils ne bloquent jamais le démarrage.
        }
    }

    private static boolean busy(Path gitDir) {
        return GIT_BUSY.stream().anyMatch(name -> Files.exists(gitDir.resolve(name), LinkOption.NOFOLLOW_LINKS));
    }

    /**
     * Commande Git suivie des chemins, lus tels quels : un crochet ou une étoile n’est pas un motif. Chaque
     * écriture de l’index peut lancer un hook (post-index-change) : aucun ne s’exécute.
     */
    private static List<String> pathspecs(List<String> command, List<String> paths) {
        var args = new ArrayList<String>();
        args.add("--literal-pathspecs");
        args.add("-c");
        args.add("core.hooksPath=" + NO_HOOKS);
        args.addAll(command);
        args.add("--");
        args.addAll(paths);
        return args;
    }

    /** Annonce pour le stagiaire, vide si rien n’a changé. */
    public static String summary(List<String> refreshed) {
        if (refreshed.isEmpty()) return "";
        String files = refreshed.size() == 1
            ? "1 fichier fourni (sujet, test, fichier de départ ou de configuration) que vous n’aviez pas modifié "
                + "a reçu sa version corrigée."
            : refreshed.size() + " fichiers fournis (sujets, tests, fichiers de départ et de configuration) que vous "
                + "n’aviez pas modifiés ont reçu leur version corrigée.";
        return "Piscine Java a été mise à jour : " + files + " Vos propres modifications n’ont pas été touchées. "
            + "Si une activité déjà réussie échoue maintenant, lisez son résultat : il montre le cas que le test vérifie "
            + "désormais.";
    }

    /** Un manifeste absent ou illisible ne bloque jamais le démarrage : aucun fichier n’est alors remplacé. */
    private static Map<String, List<String>> read(Path manifest) {
        if (!Files.isRegularFile(manifest)) return Map.of();
        try {
            Manifest parsed = JSON.fromJson(Files.readString(manifest), Manifest.class);
            if (parsed == null || parsed.fichiers() == null) return Map.of();
            var files = new TreeMap<String, List<String>>();
            parsed.fichiers().forEach((name, hashes) -> {
                if (name != null && hashes != null) files.put(name, List.copyOf(hashes));
            });
            return files;
        } catch (IOException | JsonParseException | NullPointerException e) {
            return Map.of();
        }
    }

    private static boolean refresh(Path workspace, Path content, Path staging, String name, List<String> previous)
            throws IOException {
        Path folder = workspace.resolve("ateliers").normalize();
        Path target = workspace.resolve(name).normalize();
        Path source = content.resolve(LocalWorkspaceInitializer.contentPath(name)).normalize();
        if (!target.startsWith(folder) || !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(source)) {
            return false;
        }
        // Un dossier lié par le stagiaire vers un autre emplacement n’est pas parcouru.
        if (!target.toRealPath().startsWith(workspace.toRealPath())) return false;
        byte[] before = Files.readAllBytes(target);
        byte[] current = Files.readAllBytes(source);
        if (!previous.contains(sha256(normalized(before)))) return false;
        if (Arrays.equals(normalized(before), normalized(current))) return false;
        return replace(target, staging, current, before);
    }


    /** Texte comparé : sans marque d’ordre des octets UTF-8, avec des fins de ligne LF. */
    static byte[] normalized(byte[] bytes) {
        int start = bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB
            && (bytes[2] & 0xFF) == 0xBF ? 3 : 0;
        var out = new java.io.ByteArrayOutputStream(bytes.length);
        for (int i = start; i < bytes.length; i++) {
            if (bytes[i] == '\r' && i + 1 < bytes.length && bytes[i + 1] == '\n') continue;
            out.write(bytes[i]);
        }
        return out.toByteArray();
    }

    /**
     * Écrit dans {@code .piscine/maj} puis renomme d’un seul mouvement vers la cible. Le fichier garde les droits
     * POSIX de celui qu’il remplace. Rien n’est remplacé si le fichier a changé depuis sa lecture. Un fichier
     * restant dans {@code .piscine/maj} est ignoré par Git et effacé au démarrage suivant.
     */
    private static boolean replace(Path target, Path staging, byte[] content, byte[] before) throws IOException {
        Path temp = create(Files.createDirectories(staging));
        try {
            Files.write(temp, content);
            if (Files.getFileStore(temp).supportsFileAttributeView(PosixFileAttributeView.class)) {
                Files.setPosixFilePermissions(temp, Files.getPosixFilePermissions(target, LinkOption.NOFOLLOW_LINKS));
            }
            if (!Arrays.equals(before, Files.readAllBytes(target))) return false;
            move(temp, target);
            return true;
        } finally {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // Encore ouvert par un antivirus : effacé au démarrage suivant.
            }
        }
    }

    /** Sous Windows, un antivirus ou l’indexation peut garder quelques instants un fichier neuf ouvert. */
    private static void move(Path temp, Path target) throws IOException {
        for (int attempt = 1; ; attempt++) {
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (AccessDeniedException e) {
                if (attempt == 10) throw e;
                try {
                    Thread.sleep(100);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    private static void clean(Path staging) {
        if (!Files.isDirectory(staging, LinkOption.NOFOLLOW_LINKS)) return;
        try (Stream<Path> files = Files.list(staging)) {
            for (Path file : (Iterable<Path>) files::iterator) Files.deleteIfExists(file);
            Files.deleteIfExists(staging);
        } catch (IOException ignored) {
            // Un reste encore ouvert sera effacé plus tard ; il ne gêne ni Git ni la correction.
        }
    }

    /** Contrairement à {@code Files.createTempFile}, n’impose pas les droits 0600. */
    private static Path create(Path folder) throws IOException {
        for (int i = 0; ; i++) {
            Path candidate = folder.resolve(".piscine-maj-"
                + Long.toUnsignedString(ThreadLocalRandom.current().nextLong(), 36) + ".tmp");
            try {
                return Files.createFile(candidate);
            } catch (FileAlreadyExistsException taken) {
                if (i == 100) throw taken;
            }
        }
    }

    static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
