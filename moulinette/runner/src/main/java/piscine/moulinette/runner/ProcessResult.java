package piscine.moulinette.runner;

/**
 * Résultat d'une exécution lancée par {@link ProcessRunner}.
 *
 * @param exitCode code de retour du processus (0 = succès POSIX ; -1 après un délai dépassé)
 * @param stdout   sortie standard capturée (peut être vide, jamais null)
 * @param stderr   sortie d'erreur capturée (peut être vide, jamais null)
 * @param timedOut {@code true} si {@link ProcessRunner} a arrêté le processus faute de fin dans le délai.
 *                 Le code de retour ne suffit pas : sous Windows, {@code System.exit(-1)} rend aussi -1.
 */
public record ProcessResult(int exitCode, String stdout, String stderr, boolean timedOut) {

    /** Code de retour conventionnel d'un processus arrêté après le délai. */
    static final int TIMEOUT = -1;

    public ProcessResult {
        stdout = stdout == null ? "" : stdout;
        stderr = stderr == null ? "" : stderr;
    }

    /** Résultat d'un processus terminé de lui-même. */
    public ProcessResult(int exitCode, String stdout, String stderr) {
        this(exitCode, stdout, stderr, false);
    }

    /** Résultat d'un processus arrêté après le délai. */
    static ProcessResult timeout(String stdout, String stderr) {
        return new ProcessResult(TIMEOUT, stdout, stderr, true);
    }

    /**
     * @return {@code true} si le processus s'est terminé de lui-même avec le code 0
     */
    public boolean success() {
        return !timedOut && exitCode == 0;
    }
}
