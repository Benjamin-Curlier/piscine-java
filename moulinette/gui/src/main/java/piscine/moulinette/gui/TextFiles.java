package piscine.moulinette.gui;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.util.concurrent.ThreadLocalRandom;

/** Lecture tolérante et remplacement atomique des fichiers texte du dossier de travail. */
final class TextFiles {
    /** Encodage des éditeurs Windows en mode « ANSI » (Bloc-notes, anciens Eclipse). */
    static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    /** Contenu lu et encodage d’origine : {@code utf8} est faux si le texte a été lu en Windows-1252. */
    record Decoded(String content, boolean utf8) {}

    /** Condition revérifiée juste avant le remplacement, par exemple l’absence de modification externe. */
    @FunctionalInterface
    interface Check {
        boolean holds() throws IOException;
    }

    private TextFiles() {}

    /** Un octet hors UTF-8 ne doit pas bloquer la fiche : le texte est alors lu en Windows-1252. */
    static Decoded read(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        try {
            String text = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString();
            return new Decoded(text, true);
        } catch (CharacterCodingException notUtf8) {
            return new Decoded(new String(bytes, WINDOWS_1252), false);
        }
    }

    static String text(Path file) throws IOException {
        return read(file).content();
    }

    static void replace(Path target, String content, String prefix) throws IOException {
        replace(target, content, prefix, () -> true);
    }

    /**
     * Écrit {@code content} en UTF-8 dans un fichier voisin puis le renomme sur {@code target}.
     * Le fichier temporaire est créé avec les droits par défaut du système (umask), puis reçoit
     * les droits POSIX du fichier remplacé : un enregistrement ne rend pas un fichier illisible
     * pour les autres comptes du poste. Rend {@code false} sans rien remplacer si {@code check} échoue.
     */
    static boolean replace(Path target, String content, String prefix, Check check) throws IOException {
        Path folder = target.toAbsolutePath().getParent();
        Files.createDirectories(folder);
        Path temp = create(folder, prefix);
        try {
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            if (Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)
                    && Files.getFileStore(temp).supportsFileAttributeView(PosixFileAttributeView.class)) {
                Files.setPosixFilePermissions(temp, Files.getPosixFilePermissions(target, LinkOption.NOFOLLOW_LINKS));
            }
            if (!check.holds()) return false;
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Contrairement à {@code Files.createTempFile}, n’impose pas les droits 0600. */
    private static Path create(Path folder, String prefix) throws IOException {
        for (int i = 0; ; i++) {
            Path candidate = folder.resolve(prefix + Long.toUnsignedString(ThreadLocalRandom.current().nextLong(), 36) + ".tmp");
            try {
                return Files.createFile(candidate);
            } catch (FileAlreadyExistsException taken) {
                if (i == 100) throw taken;
            }
        }
    }
}
