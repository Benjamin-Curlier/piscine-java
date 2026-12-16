package piscine.moulinette.console.workspace;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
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
 * <p>Les sources principales d’un projet ({@code src/main}) forment un tout : le code du stagiaire peut
 * appeler une classe fournie. Si l’une d’elles a été modifiée ou ajoutée, aucune n’est remplacée.
 */
public final class PreviousVersions {
    /** Manifeste livré avec le contenu, relatif à la racine du contenu. */
    public static final String MANIFEST = "ateliers/versions-precedentes.json";

    private static final Gson JSON = new Gson();

    /** Dossier des fichiers en cours d’écriture, dans {@code .piscine/} que Git ignore. */
    static final String STAGING = ".piscine/maj";

    private static final String MAIN_SOURCES = "/src/main/";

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
                if (refresh(workspace, content, staging, manifest, entry.getKey(), entry.getValue())) {
                    refreshed.add(entry.getKey());
                }
            } catch (IOException | InvalidPathException e) {
                // Fichier ouvert ailleurs ou protégé : il reste tel quel. Nouvel essai au prochain démarrage.
            }
        }
        clean(staging);
        return List.copyOf(refreshed);
    }

    /** Annonce courte pour le stagiaire, vide si rien n’a changé. */
    public static String summary(List<String> refreshed) {
        if (refreshed.isEmpty()) return "";
        return refreshed.size() == 1
            ? "1 fichier d’origine mis à jour (version corrigée). Vos fichiers modifiés restent intacts."
            : refreshed.size() + " fichiers d’origine mis à jour (versions corrigées). Vos fichiers modifiés restent intacts.";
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

    private static boolean refresh(Path workspace, Path content, Path staging, Map<String, List<String>> manifest,
                                   String name, List<String> previous) throws IOException {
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
        if (name.contains(MAIN_SOURCES) && !mainSourcesIntact(workspace, content, manifest, name)) return false;
        return replace(target, staging, current, before);
    }

    /**
     * Vrai si chaque fichier de {@code src/main} du projet est une version publiée ou la version actuelle.
     * Un fichier ajouté par le stagiaire compte comme une modification.
     */
    private static boolean mainSourcesIntact(Path workspace, Path content, Map<String, List<String>> manifest,
                                             String name) throws IOException {
        String main = name.substring(0, name.indexOf(MAIN_SOURCES) + MAIN_SOURCES.length() - 1);
        try (Stream<Path> files = Files.walk(workspace.resolve(main))) {
            for (Path file : (Iterable<Path>) files::iterator) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) continue;
                String sibling = workspace.relativize(file).toString().replace('\\', '/');
                byte[] text = normalized(Files.readAllBytes(file));
                if (manifest.getOrDefault(sibling, List.of()).contains(sha256(text))) continue;
                Path original = content.resolve(LocalWorkspaceInitializer.contentPath(sibling));
                if (Files.isRegularFile(original) && Arrays.equals(text, normalized(Files.readAllBytes(original)))) continue;
                return false;
            }
        }
        return true;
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
