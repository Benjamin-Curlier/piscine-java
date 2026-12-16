package piscine.moulinette.console.git;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import piscine.moulinette.runner.ProcessRunner;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public class ProcessGitClient implements GitClient {
    private static final Logger LOG = LoggerFactory.getLogger(ProcessGitClient.class);
    private final ProcessRunner runner = new ProcessRunner();

    private final Map<Path, List<RefUpdate>> lastPushByRepo = new HashMap<>();

    /**
     * Exécutable git à utiliser : propriété système {@code piscine.git} (chemin complet,
     * positionnée par la GUI quand un MinGit est embarqué dans l'app installée) →
     * env {@code PISCINE_GIT_HOME} ({@code <home>/cmd/git.exe} ou {@code <home>/bin/git}) →
     * {@code git} du PATH.
     */
    public static String gitExecutable() {
        String prop = System.getProperty("piscine.git");
        if (prop != null && !prop.isBlank()) return prop;
        String home = System.getenv("PISCINE_GIT_HOME");
        if (home != null && !home.isBlank()) {
            Path cmd = Path.of(home, "cmd", "git.exe");
            if (java.nio.file.Files.isRegularFile(cmd)) return cmd.toString();
            Path bin = Path.of(home, "bin", "git");
            if (java.nio.file.Files.isRegularFile(bin)) return bin.toString();
        }
        return "git";
    }

    @Override
    public GitResult run(Path repo, List<String> args) {
        List<String> cmd = new ArrayList<>();
        cmd.add(gitExecutable());
        cmd.addAll(args);
        try {
            var output = runner.run(repo, cmd, Map.of("LC_ALL", "C", "GIT_TERMINAL_PROMPT", "0"));
            GitResult res = new GitResult(output.exitCode(), output.stdout(), output.stderr());
            if (!args.isEmpty() && "push".equals(args.get(0)) && res.ok()) {
                lastPushByRepo.put(repo.toAbsolutePath().normalize(), parsePushRefs(output.stdout()));
            }
            LOG.debug("git {} -> exit={}", args, res.exitCode());
            return res;
        } catch (IOException e) {
            return new GitResult(-1, "", e.getMessage());
        }
    }

    @Override
    public String currentBranch(Path repo) {
        return run(repo, List.of("rev-parse", "--abbrev-ref", "HEAD")).stdout().trim();
    }

    @Override
    public List<RefUpdate> lastPushRefs(Path repo) {
        return lastPushByRepo.getOrDefault(repo.toAbsolutePath().normalize(), List.of());
    }

    /**
     * Parse la sortie de {@code git push --porcelain}.
     *
     * <p>Format porcelain (stdout) :
     * <pre>
     * To &lt;url&gt;
     * &lt;flag&gt;\t&lt;from&gt;:&lt;to&gt;\t&lt;summary&gt;
     * Done
     * </pre>
     * On ne garde que les lignes de ref (contenant {@code :refs/} dans le 2e champ tab-séparé).
     */
    static List<RefUpdate> parsePushRefs(String stdout) {
        List<RefUpdate> refs = new ArrayList<>();
        for (String line : stdout.split("\n")) {
            if (line.startsWith("To ") || line.equals("Done")) continue;
            String[] parts = line.split("\t");
            if (parts.length < 2) continue;
            String refspec = parts[1];
            int colon = refspec.indexOf(':');
            if (colon < 0) continue;
            String to = refspec.substring(colon + 1).trim();
            if (to.isEmpty()) continue;
            refs.add(new RefUpdate(to, "", ""));
        }
        return refs;
    }
}
