package piscine.moulinette.console.ateliers;

import piscine.moulinette.console.checkers.JavaToolkit;
import piscine.moulinette.console.commands.CommandResult;
import piscine.moulinette.runner.ProcessRunner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Scénarios reproductibles dans un dossier jetable. Ne lit ni scenario.txt ni les données personnelles. */
final class MenuCheck {
    private MenuCheck() {}

    static CommandResult check(Path project) throws IOException {
        var runner = new ProcessRunner(Duration.ofSeconds(15));
        var tools = new JavaToolkit(runner);
        Path classes = project.resolve("classes");
        var compilation = tools.compile(List.of(project.resolve("src/main/java")), classes, null);
        if (!compilation.success()) return CommandResult.error("Compilation interrompue.\n" + compilation.stderr());
        Path csv = Files.createDirectories(project.resolve("donnees")).resolve("taches.csv");
        List<String> checks = new ArrayList<>();
        try {
            // Pas de « quitter » pour que la sauvegarde explicite soit la seule explication possible.
            play(project, runner, "ajouter\nMarée\najouter\nMarée\nsauver\n");
            require(Files.isRegularFile(csv), "Après sauver, le fichier donnees/taches.csv est absent.");
            List<String> rows = Files.readAllLines(csv);
            require(rows.size() == 2 && !rows.getFirst().equals(rows.getLast())
                && rows.stream().allMatch(row -> row.matches("[1-9][0-9]*,Marée,A_FAIRE")),
                "Après deux ajouts de Marée et sauver, attendez deux lignes, deux numéros et deux statuts A_FAIRE.");
            checks.add("Deux titres identiques ont deux numéros. La commande sauver écrit les deux lignes.");

            Files.writeString(csv, "2,Phare,A_FAIRE\nligne abîmée\n7,Phare,A_FAIRE\n");
            String output = play(project, runner, "fait 999\nfait 7\najouter\nBoussole\nlister\nquitter\n");
            require(output.lines().anyMatch(line -> line.matches("(?iu).*ligne\\D*2\\b.*")),
                "Signalez la ligne 2 illisible au chargement, par exemple « Ligne 2 ignorée ».");
            require(output.contains("999"), "Affichez le numéro inconnu 999 puis poursuivez le menu.");
            checks.add("Une ligne incorrecte et un numéro inconnu sont signalés sans bloquer le menu.");
            rows = Files.readAllLines(csv);
            require(rows.size() == 3 && rows.contains("2,Phare,A_FAIRE") && rows.contains("7,Phare,FAITE"),
                "Après fait 7 puis quitter, le numéro 2 doit rester A_FAIRE et le numéro 7 doit être FAITE.");
            String added = rows.stream().filter(row -> row.matches("[1-9][0-9]*,Boussole,A_FAIRE"))
                .findFirst().orElse("");
            require(!added.isEmpty(), "La tâche Boussole doit être enregistrée automatiquement avec quitter.");
            String id = added.split(",")[0];
            require(new java.math.BigInteger(id).compareTo(java.math.BigInteger.valueOf(7)) > 0,
                "Après les numéros 2 et 7, le numéro de Boussole doit dépasser 7.");
            checks.add("Le bon numéro change de statut. Le nouvel identifiant et la sauvegarde automatique sont corrects.");

            String listing = play(project, runner, "lister\nquitter\n");
            require(visible(listing, "2", "Phare", "A_FAIRE") && visible(listing, "7", "Phare", "FAITE")
                    && visible(listing, id, "Boussole", "A_FAIRE"),
                "Après redémarrage, lister doit afficher sur chaque ligne le numéro, le titre et le statut du CSV.");
            checks.add("Le menu relit les trois tâches dans un nouveau processus.");
            return CommandResult.ok("4/4 scénarios réussis.\n" + String.join("\n", checks) + "\n");
        } catch (Mismatch problem) {
            return CommandResult.error(checks.size() + "/4 scénarios réussis.\n"
                + (checks.isEmpty() ? "" : String.join("\n", checks) + "\n") + problem.getMessage() + "\n");
        }
    }

    private static boolean visible(String text, String id, String title, String status) {
        Pattern number = Pattern.compile("(?<![0-9])" + Pattern.quote(id) + "(?![0-9])");
        return text.lines().anyMatch(line -> number.matcher(line).find() && line.contains(title) && line.contains(status));
    }

    private static String play(Path project, ProcessRunner runner, String input) throws IOException, Mismatch {
        Path commands = Files.writeString(project.resolve("entree.txt"), input);
        var run = runner.runWithInput(project, List.of(MavenTool.java(), "-Xmx192m",
            "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-Dstdin.encoding=UTF-8",
            "-cp", project.resolve("classes").toString(), "fr.piscine.taches.Main"), commands);
        require(!run.timedOut(), "Le délai est dépassé. La boucle doit aussi s’arrêter à la fin de la saisie.");
        require(run.success(), "Le menu s’est arrêté avant la fin. Vérifiez hasNextLine et vos exceptions.\n"
            + run.stderr().lines().limit(4).collect(java.util.stream.Collectors.joining("\n")));
        return run.stdout();
    }

    private static final class Mismatch extends Exception {
        Mismatch(String message) { super(message); }
    }

    private static void require(boolean valid, String feedback) throws Mismatch {
        if (!valid) throw new Mismatch(feedback);
    }
}
