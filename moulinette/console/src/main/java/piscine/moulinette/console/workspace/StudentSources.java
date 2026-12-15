package piscine.moulinette.console.workspace;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
                if (!before.equals(after)) return false;
            }
            return true;
        } catch (IOException e) {
            // Le compilateur indiquera le fichier illisible ou l'erreur d'encodage.
            return false;
        }
    }
}
