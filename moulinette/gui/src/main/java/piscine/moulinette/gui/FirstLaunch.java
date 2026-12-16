package piscine.moulinette.gui;

import piscine.moulinette.console.git.GitClient;
import piscine.moulinette.console.git.GitResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Espace de travail du mode installé : une initialisation interrompue ne doit pas bloquer la Piscine. */
final class FirstLaunch {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private FirstLaunch() {}

    /**
     * Vrai si le dossier n’existe pas ou s’il est vide : l’initialisation peut s’y faire. Un lien
     * vers un dossier (posé par le stagiaire ou l’instructeur) est suivi, comme en 1.0.0.
     */
    static boolean empty(Path repo) throws IOException {
        if (Files.notExists(repo, LinkOption.NOFOLLOW_LINKS)) return true;
        if (!Files.isDirectory(repo)) return false;
        try (var entries = Files.list(repo)) {
            return entries.findAny().isEmpty();
        }
    }

    /**
     * Vrai si une première initialisation s’est arrêtée en route : dossier non vide sans dépôt git,
     * ou dépôt sans aucun commit. Dans le doute (lien posé par l’utilisateur, traces d’usage,
     * git indisponible, dépôt abîmé), l’espace est gardé tel quel : les messages de git restent
     * alors visibles à chaque commande.
     */
    static boolean interrupted(Path repo, GitClient git) throws IOException {
        if (empty(repo)) return false;
        // Une initialisation ne crée jamais de lien : celui-ci vient du stagiaire ou de l’instructeur.
        if (Files.isSymbolicLink(repo)) return false;
        if (!Files.isDirectory(repo, LinkOption.NOFOLLOW_LINKS)) return true;
        // Progression ou rapports : l’espace a déjà servi, même si son dépôt est abîmé.
        for (String trace : List.of(".piscine/progress.json", ".piscine/reports")) {
            if (Files.exists(repo.resolve(trace), LinkOption.NOFOLLOW_LINKS)) return false;
        }
        if (Files.notExists(repo.resolve(".git"), LinkOption.NOFOLLOW_LINKS)) return true;
        // git rev-parse --verify --quiet rend 1 pour une branche sans commit, 128 pour un dépôt illisible.
        if (git.run(repo, List.of("rev-parse", "--verify", "--quiet", "HEAD")).exitCode() != 1) return false;
        // Il rend aussi 1 quand le fichier de la branche est vide ou abîmé après un arrêt brutal :
        // seul un dépôt qui ne contient encore aucun commit vient d’une initialisation coupée.
        GitResult objects = git.run(repo,
            List.of("cat-file", "--batch-all-objects", "--batch-check=%(objecttype)"));
        return objects.ok() && objects.stdout().lines().map(String::strip).noneMatch("commit"::equals);
    }

    /** Renomme l’espace incomplet à côté de lui, sans rien supprimer, et rend son nouveau chemin. */
    static Path moveAside(Path repo, Clock clock) throws IOException {
        if (Files.isSymbolicLink(repo)) {
            throw new IOException(repo + " est un lien vers un autre dossier : il n’est jamais mis de côté.");
        }
        String name = repo.getFileName() + "-incomplet-" + LocalDateTime.now(clock).format(STAMP);
        Path aside = repo.resolveSibling(name);
        for (int n = 2; Files.exists(aside, LinkOption.NOFOLLOW_LINKS); n++) aside = repo.resolveSibling(name + "-" + n);
        return Files.move(repo, aside);
    }
}
