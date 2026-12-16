package piscine.moulinette.console.workspace;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/** Fichiers dont le stagiaire est responsable. Pour le groupe 6.1, ce sont les tests. */
public final class StudentSources {
    private StudentSources() {}

    public static Path folder(ExerciseEntry exercise) {
        return Path.of(Files.isDirectory(exercise.exerciseDir().resolve("mutants"))
            ? "starter/src/test/java" : "starter/src/main/java");
    }

    /** Chemins relatifs à la racine de l'exercice. */
    public static List<Path> files(ExerciseEntry exercise, Path dir) {
        Path sources = dir.resolve(folder(exercise));
        if (!Files.isDirectory(sources)) return List.of();
        try (var paths = Files.walk(sources)) {
            return paths.filter(path -> path.toString().endsWith(".java") && Files.isRegularFile(path))
                .map(dir::relativize).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture des sources impossible", e);
        }
    }

    public static boolean untouched(ExerciseEntry exercise, Path dir) {
        Path original = exercise.exerciseDir();
        List<Path> paths = files(exercise, original);
        if (paths.isEmpty() || !paths.equals(files(exercise, dir))) return false;
        try {
            for (Path path : paths) {
                String before = Files.readString(original.resolve(path)).replace("\r\n", "\n");
                String after = Files.readString(dir.resolve(path)).replace("\r\n", "\n");
                if (!before.equals(after) && !originalRc1(exercise, path, after)) return false;
            }
            return true;
        } catch (IOException e) {
            // Le compilateur indiquera le fichier illisible ou l'erreur d'encodage.
            return false;
        }
    }

    /** Changements de commentaire et de style depuis v1.0.0-rc.1. On ne réécrit jamais le code local.
     * Seules les empreintes des départs d’origine (UTF-8, fins de ligne LF) sont admises.
     */
    private static boolean originalRc1(ExerciseEntry exercise, Path path, String content) {
        String name = path.getFileName().toString();
        String expected;
        if ("5.3.1".equals(exercise.id()) && "ImportCsv.java".equals(name)) {
            expected = "0905a5f483d3d437638d2c4294a62483988e3516177ef01d9f43378dad593d8e";
        } else if ("6.2".equals(exercise.sousGroupe()) && "GitCommandes.java".equals(name)) {
            expected = "4553015d842ece983409eb3a7ba604c1860d0171a9bf9622ed536afcfb166fb4";
        } else return false;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            return expected.equals(HexFormat.of().formatHex(digest));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
