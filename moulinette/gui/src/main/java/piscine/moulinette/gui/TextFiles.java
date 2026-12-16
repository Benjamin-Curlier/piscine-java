package piscine.moulinette.gui;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Lecture tolérante des fichiers texte du dossier de travail. */
final class TextFiles {
    /** Encodage des éditeurs Windows en mode « ANSI » (Bloc-notes, anciens Eclipse). */
    static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    /** Contenu lu et encodage d’origine : {@code utf8} est faux si le texte a été lu en Windows-1252. */
    record Decoded(String content, boolean utf8) {}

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
}
