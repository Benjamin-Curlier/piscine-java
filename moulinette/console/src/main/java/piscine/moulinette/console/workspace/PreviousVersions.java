package piscine.moulinette.console.workspace;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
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

/**
 * Met à jour les fichiers d’origine que le stagiaire n’a jamais modifiés. L’initialisation ne recopie pas un
 * dossier {@code src} existant : sans cette mise à jour, un test corrigé après une version n’atteindrait pas
 * les espaces déjà créés.
 *
 * <p>Un fichier n’est remplacé que si ses octets exacts ont l’empreinte SHA-256 d’une version publiée de ce
 * même chemin. Le manifeste de ces empreintes est produit par {@code scripts/anciennes-versions.py}. Un fichier
 * modifié, même d’un octet, reste tel quel. Rien n’est supprimé.
 */
public final class PreviousVersions {
    /** Manifeste livré avec le contenu, relatif à la racine du contenu. */
    public static final String MANIFEST = "ateliers/versions-precedentes.json";

    private static final Gson JSON = new Gson();

    /** Champs lus dans le manifeste : chemin dans l’espace de travail vers les empreintes publiées. */
    private record Manifest(Map<String, List<String>> fichiers) {}

    private PreviousVersions() {}

    /**
     * Remplace chaque fichier d’origine resté intact par sa version actuelle.
     *
     * @return chemins remplacés, relatifs à l’espace de travail, avec {@code /} pour séparateur
     */
    public static List<String> refresh(Path workspace, Path content) {
        var refreshed = new ArrayList<String>();
        for (var entry : read(content.resolve(MANIFEST)).entrySet()) {
            try {
                if (refresh(workspace, content, entry.getKey(), entry.getValue())) refreshed.add(entry.getKey());
            } catch (IOException | InvalidPathException e) {
                // Fichier ouvert ailleurs ou protégé : il reste tel quel. Nouvel essai au prochain démarrage.
            }
        }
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

    private static boolean refresh(Path workspace, Path content, String name, List<String> previous) throws IOException {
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
        if (!previous.contains(sha256(before))) return false;
        byte[] current = Files.readAllBytes(source);
        if (Arrays.equals(before, current)) return false;
        return replace(target, current, before);
    }

    /**
     * Écrit dans un fichier voisin puis le renomme d’un seul mouvement. Le fichier garde les droits POSIX de
     * celui qu’il remplace. Rien n’est remplacé si le fichier a changé depuis sa lecture.
     */
    private static boolean replace(Path target, byte[] content, byte[] before) throws IOException {
        Path temp = create(target.getParent());
        try {
            Files.write(temp, content);
            if (Files.getFileStore(temp).supportsFileAttributeView(PosixFileAttributeView.class)) {
                Files.setPosixFilePermissions(temp, Files.getPosixFilePermissions(target, LinkOption.NOFOLLOW_LINKS));
            }
            if (!Arrays.equals(before, Files.readAllBytes(target))) return false;
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } finally {
            Files.deleteIfExists(temp);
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
