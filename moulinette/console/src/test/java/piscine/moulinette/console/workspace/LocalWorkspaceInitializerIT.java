package piscine.moulinette.console.workspace;

import piscine.moulinette.console.ConsoleException;
import piscine.moulinette.console.git.GitClient;
import piscine.moulinette.console.git.GitResult;
import piscine.moulinette.console.git.ProcessGitClient;
import piscine.moulinette.console.git.RefUpdate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("git")
class LocalWorkspaceInitializerIT {

    @Test
    void cree_repo_stagiaire_avec_bare_remote_et_starters(@TempDir Path tmp) throws IOException {
        Path piscine = tmp.resolve("piscine-java");
        Path exoDir = piscine.resolve("exercises/module-1-fondamentaux/1.1.1-hello-world");
        Files.createDirectories(exoDir.resolve("starter/src/main/java"));
        Files.writeString(exoDir.resolve("metadata.yml"), """
            slug: hello-world
            module: 1
            sous_groupe: "1.1"
            position: 1
            notions: []
            """);
        Files.writeString(exoDir.resolve("starter/src/main/java/Hello.java"), "class Hello{}");

        Files.writeString(exoDir.resolve("sujet.md"), "Sujet");
        for (String folder : java.util.List.of("tests", "tests-prives", "solution")) {
            Files.createDirectories(exoDir.resolve(folder + "/src/test/java"));
            Files.writeString(exoDir.resolve(folder + "/src/test/java/HelloTest.java"), folder);
        }
        Files.createDirectories(exoDir.resolve("starter/target"));
        Files.writeString(exoDir.resolve("starter/target/fichier"), "à exclure");
        Path menu = Files.createDirectories(piscine.resolve("ateliers/06-fichier/projet"));
        Files.writeString(menu.resolve("scenario.txt"), "lister");
        Files.writeString(menu.resolve("correction.md"), "réponse");
        Files.writeString(Files.createDirectories(menu.resolve("src")).resolve("Main.java"), "class Main {}");
        Path exam = Files.createDirectories(piscine.resolve("ateliers/autonomie/epreuve-1"));
        Files.writeString(exam.resolve("sujet.md"), "sujet");
        Files.writeString(exam.resolve("correction.md"), "aide");
        Files.writeString(Files.createDirectories(exam.resolve("solution")).resolve("Depart.java"), "corrigé");
        Files.writeString(Files.createDirectories(exam.resolve("src")).resolve("Depart.java"), "départ");
        Path dest = tmp.resolve("piscine-curlier");
        var init = new LocalWorkspaceInitializer(new ProcessGitClient());

        Workspace ws = init.init(new InitRequest("curlier", dest, piscine, "module-1-fondamentaux"));

        assertThat(ws.repoRoot()).isDirectory();
        assertThat(ws.bareRemote()).isDirectory();
        assertThat(ws.repoRoot().resolve(".git")).exists();
        assertThat(ws.repoRoot().resolve("exercises/1.1.1-hello-world/starter/src/main/java/Hello.java"))
            .exists();
        Path dir = dest.resolve("exercises/1.1.1-hello-world");
        Path test = dir.resolve("tests/src/test/java/HelloTest.java");
        assertThat(test).hasContent("tests");
        assertThat(dir.resolve("sujet.md")).hasContent("Sujet");
        for (String folder : java.util.List.of("tests-prives", "solution", "starter/target")) {
            assertThat(dir.resolve(folder)).doesNotExist();
        }
        Path copiedMenu = dest.resolve("ateliers/06-fichier/projet");
        assertThat(copiedMenu.resolve("scenario.txt")).hasContent("lister");
        assertThat(copiedMenu.resolve("src/Main.java")).isRegularFile();
        assertThat(copiedMenu.resolve("correction.md")).doesNotExist();
        Path copiedExam = dest.resolve("ateliers/autonomie/epreuve-1");
        assertThat(copiedExam.resolve("sujet.md")).hasContent("sujet");
        assertThat(copiedExam.resolve("src/Depart.java")).hasContent("départ");
        assertThat(copiedExam.resolve("correction.md")).doesNotExist();
        assertThat(copiedExam.resolve("solution")).doesNotExist();
        Files.writeString(copiedMenu.resolve("scenario.txt"), "mon scénario");
        Files.writeString(copiedExam.resolve("src/Depart.java"), "mon épreuve");
        var cat = ExerciseCatalog.scan(piscine.resolve("exercises"));
        Files.delete(test);
        Files.writeString(dir.resolve("sujet.md"), "notes");
        Files.writeString(dir.resolve("starter/src/main/java/Hello.java"), "travail");
        Files.writeString(dest.resolve(".gitignore"), ".piscine/\n# notes du stagiaire\n");
        LocalWorkspaceInitializer.supplyPublicFiles(dest, cat);
        Path exclude = dest.resolve(".git/info/exclude");
        String once = Files.readString(exclude);
        assertThat(once).contains("target/", "*.mv.db", "donnees/");
        assertThat(Files.readString(dest.resolve(".gitignore"))).isEqualTo(".piscine/\n# notes du stagiaire\n");
        assertThat(test).hasContent("tests");
        Files.writeString(test, "test annoté");
        LocalWorkspaceInitializer.supplyPublicFiles(dest, cat);
        assertThat(Files.readString(exclude)).isEqualTo(once);
        assertThat(copiedMenu.resolve("scenario.txt")).hasContent("mon scénario");
        assertThat(copiedExam.resolve("src/Depart.java")).hasContent("mon épreuve");
        assertThat(copiedMenu.resolve("correction.md")).doesNotExist();
        assertThat(test).hasContent("test annoté");
        assertThat(dir.resolve("sujet.md")).hasContent("notes");
        assertThat(dir.resolve("starter/src/main/java/Hello.java")).hasContent("travail");
        // remote origin = file:// vers le bare
        String config = Files.readString(ws.repoRoot().resolve(".git/config"));
        assertThat(config).contains(ws.bareRemote().toString().replace('\\', '/'));
    }

    @Test
    void conserve_les_fichiers_si_destination_non_vide(@TempDir Path existing) throws IOException {
        Path notes = Files.writeString(existing.resolve("README.md"), "travail personnel");
        var req = new InitRequest("dev", existing, existing.resolve("piscine-java"), "module-1-fondamentaux");
        // Erreur de l'utilisateur : Main l'affiche sans pile d'appels.
        assertThatThrownBy(() -> new LocalWorkspaceInitializer(new ProcessGitClient()).init(req))
            .isInstanceOf(ConsoleException.class).hasMessageContaining("dossier vide");
        assertThat(notes).hasContent("travail personnel");
        assertThat(existing.resolve(".git")).doesNotExist();
        assertThat(existing.resolve(".piscine")).doesNotExist();
    }

    @Test
    void un_git_introuvable_ne_laisse_rien_et_la_relance_reussit(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path dest = tmp.resolve("espaces/piscine-curlier");
        var req = new InitRequest("curlier", dest, piscine, "module-1-fondamentaux");
        System.setProperty("piscine.git", tmp.resolve("absent/git").toString());
        try {
            assertThatThrownBy(() -> new LocalWorkspaceInitializer(new ProcessGitClient()).init(req))
                .isInstanceOf(ConsoleException.class)
                .hasMessageContaining("git bare init")
                .hasMessageContaining("relancez l’initialisation");
        } finally {
            System.clearProperty("piscine.git");
        }
        assertThat(dest).doesNotExist();
        assertThat(tmp.resolve("espaces")).isEmptyDirectory();

        assertInitialise(new LocalWorkspaceInitializer(new ProcessGitClient()).init(req), dest);
    }

    @Test
    void un_echec_apres_la_copie_des_exercices_est_annule(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path dest = tmp.resolve("espaces/piscine-curlier");
        var req = new InitRequest("curlier", dest, piscine, "module-1-fondamentaux");

        assertThatThrownBy(() -> new LocalWorkspaceInitializer(gitEnPanneSur("commit")).init(req))
            .isInstanceOf(ConsoleException.class).hasMessageContaining("commit initial");
        assertThat(dest).doesNotExist();
        assertThat(tmp.resolve("espaces")).isEmptyDirectory();

        assertInitialise(new LocalWorkspaceInitializer(new ProcessGitClient()).init(req), dest);
    }

    @Test
    void un_dossier_vide_existant_est_conserve_meme_apres_un_echec(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path dest = Files.createDirectories(tmp.resolve("espaces/vide"));
        Object avant = Files.readAttributes(dest, BasicFileAttributes.class).fileKey();
        var req = new InitRequest("curlier", dest, piscine, "module-1-fondamentaux");

        assertThatThrownBy(() -> new LocalWorkspaceInitializer(gitEnPanneSur("remote")).init(req))
            .isInstanceOf(ConsoleException.class);
        assertThat(dest).isEmptyDirectory();
        assertThat(noms(tmp.resolve("espaces"))).containsExactly("vide");

        assertInitialise(new LocalWorkspaceInitializer(new ProcessGitClient()).init(req), dest);
        // Le dossier est rempli, pas remplacé : un terminal ouvert dedans voit l'espace.
        assertThat(Files.readAttributes(dest, BasicFileAttributes.class).fileKey()).isEqualTo(avant);
    }

    @Test
    void remplace_seulement_les_fichiers_d_origine_restes_intacts(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path escale = Files.createDirectories(piscine.resolve("ateliers/escales/enquete-1"));
        Path test = Path.of("src/test/java/fr/piscine/escale/EtiquetteTest.java");
        Path depart = Path.of("src/main/java/fr/piscine/escale/Etiquette.java");
        Path pom = Path.of("pom.xml");
        Path sujet = Path.of("sujet.md");
        for (Path file : List.of(test, depart, pom, sujet)) {
            Files.createDirectories(escale.resolve(file).getParent());
            Files.writeString(escale.resolve(file), "1.0.0 " + file.getFileName());
        }
        Path dest = tmp.resolve("espace");
        new LocalWorkspaceInitializer(new ProcessGitClient())
            .init(new InitRequest("curlier", dest, piscine, "module-1-fondamentaux"));
        Path copie = dest.resolve("ateliers/escales/enquete-1");
        Files.writeString(copie.resolve(depart), "1.0.0 Etiquette.java\n// réparation du stagiaire");
        if (Files.getFileStore(copie).supportsFileAttributeView("posix")) {
            Files.setPosixFilePermissions(copie.resolve(test), java.nio.file.attribute.PosixFilePermissions.fromString("rw-rw-r--"));
        }

        // Nouvelle distribution : les quatre fichiers changent. Le manifeste ne connaît pas l’ancien sujet.
        var manifeste = new StringBuilder("{\"versions\":[\"1.0.0\"],\"fichiers\":{");
        for (Path file : List.of(test, depart, pom)) {
            String nom = "ateliers/escales/enquete-1/" + file.toString().replace('\\', '/');
            String ancien = PreviousVersions.sha256(Files.readAllBytes(escale.resolve(file)));
            manifeste.append('"').append(nom).append("\":[\"").append(ancien).append("\"],");
            Files.writeString(escale.resolve(file), "corrigé " + file.getFileName());
        }
        Files.writeString(escale.resolve(sujet), "corrigé sujet.md");
        // Une entrée hors du dossier ateliers est ignorée, même si l’empreinte correspond.
        String readme = PreviousVersions.sha256(Files.readAllBytes(dest.resolve("README.md")));
        Files.writeString(piscine.resolve("README.md"), "autre contenu");
        manifeste.append("\"ateliers/../README.md\":[\"").append(readme).append("\"]}}");
        Files.writeString(piscine.resolve(PreviousVersions.MANIFEST), manifeste);
        var cat = ExerciseCatalog.scan(piscine.resolve("exercises"));

        List<String> remplaces = LocalWorkspaceInitializer.supplyPublicFiles(dest, cat);

        assertThat(remplaces).containsExactly("ateliers/escales/enquete-1/pom.xml",
            "ateliers/escales/enquete-1/src/test/java/fr/piscine/escale/EtiquetteTest.java");
        assertThat(PreviousVersions.summary(remplaces)).isEqualTo("Piscine Java a été mise à jour : 2 fichiers "
            + "fournis (sujets, tests, fichiers de départ et de configuration) que vous n’aviez pas modifiés ont reçu "
            + "leur version corrigée. Vos propres modifications n’ont pas été touchées. Si une activité déjà réussie "
            + "échoue maintenant, lisez son résultat : il montre le cas que le test vérifie désormais.");
        assertThat(PreviousVersions.summary(remplaces.subList(0, 1))).isEqualTo("Piscine Java a été mise à jour : "
            + "1 fichier fourni (sujet, test, fichier de départ ou de configuration) que vous n’aviez pas modifié a "
            + "reçu sa version corrigée. Vos propres modifications n’ont pas été touchées. Si une activité déjà "
            + "réussie échoue maintenant, lisez son résultat : il montre le cas que le test vérifie désormais.");
        assertThat(copie.resolve(test)).hasContent("corrigé EtiquetteTest.java");
        assertThat(copie.resolve(pom)).hasContent("corrigé pom.xml");
        assertThat(copie.resolve(depart)).hasContent("1.0.0 Etiquette.java\n// réparation du stagiaire");
        assertThat(copie.resolve(sujet)).hasContent("1.0.0 sujet.md");
        assertThat(Files.readString(dest.resolve("README.md"))).startsWith("# Piscine Java");
        if (Files.getFileStore(copie).supportsFileAttributeView("posix")) {
            assertThat(java.nio.file.attribute.PosixFilePermissions.toString(Files.getPosixFilePermissions(copie.resolve(test))))
                .isEqualTo("rw-rw-r--");
        }
        try (var fichiers = Files.walk(copie)) {
            assertThat(fichiers.map(p -> p.getFileName().toString())).noneMatch(n -> n.endsWith(".tmp"));
        }
        // Une seule annonce : au démarrage suivant, les fichiers sont déjà à jour.
        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, cat)).isEmpty();
        assertThat(PreviousVersions.summary(List.of())).isEmpty();
    }

    /**
     * Les fichiers remplacés forment un commit à part : le rendu suivant ({@code git add -A}) ne les mêle pas
     * au travail du stagiaire. Ses modifications, indexées ou non, et ses nouveaux fichiers restent tels quels.
     */
    @Test
    void les_fichiers_mis_a_jour_sont_commites_a_part_du_travail_du_stagiaire(@TempDir Path tmp) throws IOException {
        MiseAJour maj = miseAJourPrete(tmp);
        Path dest = maj.dest();
        String dossier = "ateliers/escales/enquete-1/";
        String depart = dossier + "src/main/java/fr/piscine/escale/Etiquette.java";
        String sujet = dossier + "sujet.md";
        String notes = dossier + "notes.txt";
        // Départ modifié sans être indexé, sujet indexé puis encore modifié, nouveau fichier non suivi.
        write(dest.resolve(depart), "ma solution");
        write(dest.resolve(sujet), "sujet annoté");
        git(dest, "add", "--", sujet);
        write(dest.resolve(sujet), "sujet annoté deux fois");
        write(dest.resolve(notes), "mes notes");
        String avant = git(dest, "rev-parse", "HEAD").strip();

        List<String> remplaces = LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient());

        List<String> fournis = maj.fournis().stream().filter(f -> !f.equals(depart)).toList();
        assertThat(remplaces).containsExactlyElementsOf(fournis);
        assertThat(git(dest, "log", "--format=%s").lines())
            .containsExactly(PreviousVersions.COMMIT_MESSAGE, "piscine: setup");
        // Le journal n’attribue pas ce commit au stagiaire, qui reste le commiteur.
        assertThat(git(dest, "log", "-1", "--format=%an <%ae>|%cn").strip())
            .isEqualTo(PreviousVersions.AUTHOR + "|curlier");
        assertThat(dest.resolve(PreviousVersions.PENDING)).doesNotExist();
        assertThat(git(dest, "rev-parse", "HEAD~1").strip()).isEqualTo(avant);
        assertThat(git(dest, "rev-parse", "--abbrev-ref", "HEAD").strip()).isEqualTo("main");
        assertThat(git(dest, "show", "--name-only", "--format=", "HEAD").lines()).containsExactlyElementsOf(fournis);
        for (String fourni : fournis) assertThat(git(dest, "show", "HEAD:" + fourni)).isEqualTo("corrigé " + fourni);
        assertThat(git(dest, "status", "--porcelain").lines())
            .containsExactlyInAnyOrder(" M " + depart, "MM " + sujet, "?? " + notes);
        assertThat(git(dest, "show", ":" + sujet)).isEqualTo("sujet annoté");
        assertThat(dest.resolve(sujet)).hasContent("sujet annoté deux fois");
        assertThat(dest.resolve(depart)).hasContent("ma solution");
        assertThat(dest.resolve(notes)).hasContent("mes notes");

        // Rien à remplacer au démarrage suivant : aucun nouveau commit.
        String apres = git(dest, "rev-parse", "HEAD");
        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient())).isEmpty();
        assertThat(git(dest, "rev-parse", "HEAD")).isEqualTo(apres);
    }

    /** Sur une tête détachée, un commit n’appartiendrait à aucune branche : les fichiers restent non commités. */
    @Test
    void une_tete_detachee_garde_les_fichiers_mis_a_jour_sans_commit(@TempDir Path tmp) throws IOException {
        MiseAJour maj = miseAJourPrete(tmp);
        Path dest = maj.dest();
        git(dest, "checkout", "--quiet", "--detach");
        String avant = git(dest, "rev-parse", "HEAD");

        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient()))
            .containsExactlyElementsOf(maj.fournis());

        assertThat(git(dest, "rev-parse", "HEAD")).isEqualTo(avant);
        for (String fourni : maj.fournis()) assertThat(dest.resolve(fourni)).hasContent("corrigé " + fourni);
        assertThat(git(dest, "status", "--porcelain").lines())
            .containsExactlyInAnyOrderElementsOf(maj.fournis().stream().map(f -> " M " + f).toList());

        // De retour sur sa branche, le démarrage suivant crée le commit resté en attente.
        git(dest, "checkout", "--quiet", "main");
        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient())).isEmpty();
        assertThat(git(dest, "log", "-1", "--format=%s").strip()).isEqualTo(PreviousVersions.COMMIT_MESSAGE);
        assertThat(git(dest, "show", "--name-only", "--format=", "HEAD").lines())
            .containsExactlyElementsOf(maj.fournis());
        assertThat(git(dest, "status", "--porcelain")).isBlank();
        assertThat(dest.resolve(PreviousVersions.PENDING)).doesNotExist();
    }

    /**
     * Une autre écriture de l’index en cours : le commit attend le démarrage suivant. Un fichier modifié
     * entre-temps par le stagiaire n’y entre plus.
     */
    @Test
    void un_index_verrouille_laisse_les_fichiers_mis_a_jour_sans_commit(@TempDir Path tmp) throws IOException {
        MiseAJour maj = miseAJourPrete(tmp);
        Path dest = maj.dest();
        Path verrou = Files.writeString(dest.resolve(".git/index.lock"), "");
        String avant = git(dest, "rev-parse", "HEAD");

        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient()))
            .containsExactlyElementsOf(maj.fournis());

        assertThat(verrou).exists();
        assertThat(git(dest, "rev-parse", "HEAD")).isEqualTo(avant);
        for (String fourni : maj.fournis()) assertThat(dest.resolve(fourni)).hasContent("corrigé " + fourni);
        assertThat(dest.resolve(PreviousVersions.PENDING)).exists();

        Files.delete(verrou);
        String depart = maj.fournis().get(1);
        write(dest.resolve(depart), "ma solution");
        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient())).isEmpty();

        List<String> autres = maj.fournis().stream().filter(f -> !f.equals(depart)).toList();
        assertThat(git(dest, "log", "-1", "--format=%s").strip()).isEqualTo(PreviousVersions.COMMIT_MESSAGE);
        assertThat(git(dest, "show", "--name-only", "--format=", "HEAD").lines()).containsExactlyElementsOf(autres);
        assertThat(git(dest, "status", "--porcelain").lines()).containsExactly(" M " + depart);
        assertThat(dest.resolve(PreviousVersions.PENDING)).doesNotExist();

        // Plus rien en attente : aucun commit vide aux démarrages suivants.
        String apres = git(dest, "rev-parse", "HEAD");
        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient())).isEmpty();
        assertThat(git(dest, "rev-parse", "HEAD")).isEqualTo(apres);
    }

    /** Fichiers en attente déjà enregistrés par le stagiaire (un rendu) : aucun commit vide, la note disparaît. */
    @Test
    void une_attente_deja_commitee_ne_cree_aucun_commit_vide(@TempDir Path tmp) throws IOException {
        MiseAJour maj = miseAJourPrete(tmp);
        Path dest = maj.dest();
        Path verrou = Files.writeString(dest.resolve(".git/index.lock"), "");
        LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient());
        Files.delete(verrou);
        git(dest, "add", "-A");
        git(dest, "commit", "--quiet", "-m", "rendu 1.1");
        String avant = git(dest, "rev-parse", "HEAD");

        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient())).isEmpty();

        assertThat(git(dest, "rev-parse", "HEAD")).isEqualTo(avant);
        assertThat(dest.resolve(PreviousVersions.PENDING)).doesNotExist();
    }

    /** Un commit refusé (identité absente, disque plein) ne bloque pas le démarrage et ne laisse rien d’indexé. */
    @Test
    void un_commit_refuse_laisse_les_fichiers_remplaces_hors_de_l_index(@TempDir Path tmp) throws IOException {
        MiseAJour maj = miseAJourPrete(tmp);
        Path dest = maj.dest();
        String avant = git(dest, "rev-parse", "HEAD");
        var real = new ProcessGitClient();
        GitClient commitEnPanne = new GitClient() {
            @Override public GitResult run(Path repo, List<String> args) {
                return args.contains("commit") ? new GitResult(128, "", "fatal: panne simulée") : real.run(repo, args);
            }
            @Override public String currentBranch(Path repo) { return real.currentBranch(repo); }
            @Override public List<RefUpdate> lastPushRefs(Path repo) { return real.lastPushRefs(repo); }
        };

        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), commitEnPanne))
            .containsExactlyElementsOf(maj.fournis());

        assertThat(git(dest, "rev-parse", "HEAD")).isEqualTo(avant);
        assertThat(git(dest, "diff", "--cached", "--name-only")).isBlank();
        for (String fourni : maj.fournis()) assertThat(dest.resolve(fourni)).hasContent("corrigé " + fourni);
    }

    /**
     * Hooks copiés par {@code init.templateDir} ou désignés par le {@code core.hooksPath} de l’utilisateur :
     * aucun ne s’exécute. {@code --no-verify} seul laisserait passer prepare-commit-msg, qui bloquerait le
     * démarrage jusqu’au délai et laisserait {@code index.lock} derrière lui.
     */
    @ParameterizedTest(name = "hooks configurés par core.hooksPath : {0}")
    @ValueSource(booleans = {false, true})
    void aucun_hook_de_l_utilisateur_ne_s_execute(boolean hooksPath, @TempDir Path tmp) throws IOException {
        MiseAJour maj = miseAJourPrete(tmp);
        Path dest = maj.dest();
        Path marque = tmp.resolve("hooks-lances.txt");
        Path hooks = hooksPath ? tmp.resolve("hooks-utilisateur") : dest.resolve(".git/hooks");
        if (hooksPath) git(dest, "config", "core.hooksPath", hooks.toString().replace('\\', '/'));
        for (String hook : List.of("pre-commit", "prepare-commit-msg", "commit-msg", "post-commit",
                "post-index-change", "reference-transaction")) {
            Path script = hooks.resolve(hook);
            write(script, "#!/bin/sh\necho " + hook + " >> '" + marque.toString().replace('\\', '/') + "'\nexit 1\n");
            if (Files.getFileStore(script).supportsFileAttributeView(PosixFileAttributeView.class)) {
                Files.setPosixFilePermissions(script, PosixFilePermissions.fromString("rwxr-xr-x"));
            }
        }

        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, maj.cat(), new ProcessGitClient()))
            .containsExactlyElementsOf(maj.fournis());

        assertThat(marque).doesNotExist();
        assertThat(dest.resolve(".git/index.lock")).doesNotExist();
        assertThat(git(dest, "log", "-1", "--format=%s").strip()).isEqualTo(PreviousVersions.COMMIT_MESSAGE);
        assertThat(git(dest, "status", "--porcelain")).isBlank();
        // Témoin : ces hooks sont bien actifs, et --no-verify n’arrête pas prepare-commit-msg.
        GitResult temoin = new ProcessGitClient().run(dest,
            List.of("commit", "--allow-empty", "--no-verify", "--quiet", "-m", "temoin"));
        assertThat(temoin.ok()).isFalse();
        assertThat(Files.readString(marque)).contains("prepare-commit-msg");
    }

    /**
     * Sous Linux avec la locale C, la JVM écrit les arguments d’une commande en ASCII : « à » deviendrait « ? ».
     * Le message part dans un fichier UTF-8, effacé ensuite ; aucun argument passé à Git n’est accentué.
     */
    @Test
    void le_message_du_commit_ne_depend_pas_de_la_locale(@TempDir Path tmp) throws IOException {
        MiseAJour maj = miseAJourPrete(tmp);
        Path dest = maj.dest();
        var real = new ProcessGitClient();
        var arguments = new java.util.ArrayList<String>();
        GitClient espion = new GitClient() {
            @Override public GitResult run(Path repo, List<String> args) {
                arguments.addAll(args);
                return real.run(repo, args);
            }
            @Override public String currentBranch(Path repo) { return real.currentBranch(repo); }
            @Override public List<RefUpdate> lastPushRefs(Path repo) { return real.lastPushRefs(repo); }
        };

        assertThat(PreviousVersions.record(dest, PreviousVersions.refresh(dest, maj.cat().contentRoot()), espion))
            .isTrue();

        assertThat(arguments).isNotEmpty()
            .allSatisfy(argument -> assertThat(argument).matches("\\p{ASCII}*"));
        assertThat(git(dest, "log", "-1", "--format=%B").strip()).isEqualTo(PreviousVersions.COMMIT_MESSAGE);
        assertThat(dest.resolve(PreviousVersions.STAGING)).doesNotExist();
    }

    /** Espace créé avec trois fichiers 1.0.0 de l’enquête 1, puis distribution qui les corrige tous les trois. */
    private record MiseAJour(Path dest, ExerciseCatalog cat, List<String> fournis) {}

    private static MiseAJour miseAJourPrete(Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        String dossier = "ateliers/escales/enquete-1/";
        List<String> fournis = List.of(dossier + "pom.xml",
            dossier + "src/main/java/fr/piscine/escale/Etiquette.java",
            dossier + "src/test/java/fr/piscine/escale/EtiquetteTest.java");
        for (String file : fournis) write(piscine.resolve(file), "1.0.0 " + file);
        write(piscine.resolve(dossier + "sujet.md"), "sujet");
        Path dest = tmp.resolve("espace");
        new LocalWorkspaceInitializer(new ProcessGitClient())
            .init(new InitRequest("curlier", dest, piscine, "module-1-fondamentaux"));
        var manifeste = new StringBuilder("{\"versions\":[\"1.0.0\"],\"fichiers\":{");
        for (String file : fournis) {
            manifeste.append('"').append(file).append("\":[\"")
                .append(PreviousVersions.sha256(Files.readAllBytes(piscine.resolve(file)))).append("\"],");
            write(piscine.resolve(file), "corrigé " + file);
        }
        manifeste.setLength(manifeste.length() - 1);
        Files.writeString(piscine.resolve(PreviousVersions.MANIFEST), manifeste.append("}}"));
        return new MiseAJour(dest, ExerciseCatalog.scan(piscine.resolve("exercises")), fournis);
    }

    private static String git(Path repo, String... args) {
        GitResult result = new ProcessGitClient().run(repo, List.of(args));
        assertThat(result.ok()).as("git %s : %s", String.join(" ", args), result.stderr()).isTrue();
        return result.stdout();
    }

    /** Git sous Windows peut réécrire un original en CRLF, un éditeur peut ajouter un BOM : il reste reconnu. */
    @Test
    void reconnait_un_original_en_crlf_ou_avec_bom(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        String paquet = "src/main/java/fr/piscine/escale/";
        String essai = "src/test/java/fr/piscine/escale/FilTest.java";
        var anciens = new java.util.LinkedHashMap<String, String>();
        for (String defi : List.of("defi-8", "defi-9")) {
            for (String file : List.of(paquet + "Avis.java", paquet + "Fil.java", essai)) {
                anciens.put("ateliers/escales/" + defi + "/" + file, "// 1.0.0 " + file + "\nclass X {}\n");
            }
        }
        anciens.forEach((nom, texte) -> write(piscine.resolve(nom), texte));
        Path dest = tmp.resolve("espace");
        new LocalWorkspaceInitializer(new ProcessGitClient())
            .init(new InitRequest("curlier", dest, piscine, "module-1-fondamentaux"));
        // Défi 9 : le stagiaire a écrit Fil.java. Défi 8 : Avis.java est revenu en CRLF avec un BOM.
        write(dest.resolve("ateliers/escales/defi-9/" + paquet + "Fil.java"), "// ma solution\nclass X {}\n");
        write(dest.resolve("ateliers/escales/defi-8/" + paquet + "Avis.java"),
            "﻿" + anciens.get("ateliers/escales/defi-8/" + paquet + "Avis.java").replace("\n", "\r\n"));
        write(dest.resolve("ateliers/escales/defi-9/" + essai),
            anciens.get("ateliers/escales/defi-9/" + essai).replace("\n", "\r\n"));

        var manifeste = new StringBuilder("{\"versions\":[\"1.0.0\"],\"fichiers\":{");
        anciens.forEach((nom, texte) -> {
            manifeste.append('"').append(nom).append("\":[\"")
                .append(PreviousVersions.sha256(texte.getBytes(java.nio.charset.StandardCharsets.UTF_8))).append("\"],");
            write(piscine.resolve(nom), "// corrigé\nclass X {}\n");
        });
        manifeste.setLength(manifeste.length() - 1);
        Files.writeString(piscine.resolve(PreviousVersions.MANIFEST), manifeste.append("}}"));
        var cat = ExerciseCatalog.scan(piscine.resolve("exercises"));

        List<String> remplaces = LocalWorkspaceInitializer.supplyPublicFiles(dest, cat);

        assertThat(remplaces).containsExactlyInAnyOrder(
            "ateliers/escales/defi-8/" + paquet + "Avis.java", "ateliers/escales/defi-8/" + paquet + "Fil.java",
            "ateliers/escales/defi-8/" + essai, "ateliers/escales/defi-9/" + paquet + "Avis.java",
            "ateliers/escales/defi-9/" + essai);
        assertThat(Files.readString(dest.resolve("ateliers/escales/defi-8/" + paquet + "Avis.java")))
            .isEqualTo("// corrigé\nclass X {}\n");
        assertThat(Files.readString(dest.resolve("ateliers/escales/defi-9/" + essai))).isEqualTo("// corrigé\nclass X {}\n");
        assertThat(dest.resolve("ateliers/escales/defi-9/" + paquet + "Fil.java")).hasContent("// ma solution\nclass X {}");
        assertThat(dest.resolve(PreviousVersions.STAGING)).doesNotExist();
        assertThat(LocalWorkspaceInitializer.supplyPublicFiles(dest, cat)).isEmpty();
    }

    /** L’interface recrée vide un dossier manquant avant de l’ouvrir : le départ y revient au démarrage suivant. */
    @Test
    void un_dossier_src_sans_fichier_java_recoit_de_nouveau_le_depart(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        List<String> departs = List.of("ateliers/01-demarrage/src/main/java/fr/piscine/Taches.java",
            "ateliers/06-fichier/projet/src/Main.java",
            "ateliers/luciole/src/main/java/fr/piscine/luciole/Bateau.java",
            "ateliers/escales/enquete-1/src/main/java/fr/piscine/escale/Etiquette.java",
            "ateliers/autonomie/epreuve-1/src/Depart.java");
        for (String depart : departs) write(piscine.resolve(depart), "// départ");
        String plateau = "ateliers/luciole/src/main/resources/static/mer.js";
        write(piscine.resolve(plateau), "// plateau");
        Path dest = tmp.resolve("espace");
        new LocalWorkspaceInitializer(new ProcessGitClient())
            .init(new InitRequest("curlier", dest, piscine, "module-1-fondamentaux"));
        for (String depart : departs) {
            Path file = dest.resolve(depart);
            assertThat(file).hasContent("// départ");
            deleteTree(dest.resolve(depart.substring(0, depart.indexOf("/src/") + "/src".length())));
            Files.createDirectories(file.getParent()); // Comme Classroom.folder() avant d’ouvrir le dossier.
        }
        // Une ressource gardée sans aucun fichier Java : elle n’est pas remplacée, le départ Java revient.
        write(dest.resolve(plateau), "// mon plateau");
        var cat = ExerciseCatalog.scan(piscine.resolve("exercises"));

        LocalWorkspaceInitializer.supplyPublicFiles(dest, cat);

        for (String depart : departs) assertThat(dest.resolve(depart)).as(depart).hasContent("// départ");
        assertThat(dest.resolve(plateau)).hasContent("// mon plateau");

        // Dès que l’apprenant a un fichier Java, une classe qu’il a renommée n’est pas recréée.
        Path depart = dest.resolve(departs.getFirst());
        Files.move(depart, depart.resolveSibling("MesTaches.java"));
        LocalWorkspaceInitializer.supplyPublicFiles(dest, cat);
        assertThat(depart).doesNotExist();
        assertThat(depart.resolveSibling("MesTaches.java")).hasContent("// départ");
    }

    private static void deleteTree(Path dir) throws IOException {
        try (var walk = Files.walk(dir)) {
            for (Path p : walk.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }

    /** Un dossier src lié ailleurs, qui contient déjà du Java, ne reçoit pas les fichiers de départ. */
    @Test
    void un_dossier_src_lie_ailleurs_n_est_pas_complete(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path depart = Path.of("ateliers/escales/enquete-1/src/main/java/fr/piscine/escale/Etiquette.java");
        write(piscine.resolve(depart), "class Etiquette {}\n");
        Path dest = tmp.resolve("espace");
        new LocalWorkspaceInitializer(new ProcessGitClient())
            .init(new InitRequest("curlier", dest, piscine, "module-1-fondamentaux"));
        Path ailleurs = tmp.resolve("ailleurs/src");
        write(ailleurs.resolve("main/java/fr/piscine/escale/Renomme.java"), "class Renomme {}\n");
        Path src = dest.resolve("ateliers/escales/enquete-1/src");
        deleteTree(src);
        try {
            Files.createSymbolicLink(src, ailleurs);
        } catch (UnsupportedOperationException | IOException e) {
            org.junit.jupiter.api.Assumptions.abort("liens symboliques indisponibles : " + e.getMessage());
        }

        LocalWorkspaceInitializer.supplyPublicFiles(dest, ExerciseCatalog.scan(piscine.resolve("exercises")));

        assertThat(ailleurs.resolve("main/java/fr/piscine/escale/Etiquette.java")).doesNotExist();
        assertThat(Files.isSymbolicLink(src)).isTrue();
    }

    /** Un espace placé derrière un lien vers un dossier vide est construit à côté de la vraie destination. */
    @Test
    void initialise_a_travers_un_lien_vers_un_dossier_vide(@TempDir Path tmp) throws IOException {
        Path piscine = miniPiscine(tmp);
        Path cible = Files.createDirectories(tmp.resolve("autre-disque/espace"));
        Path lien = tmp.resolve("PiscineJava/workspace");
        Files.createDirectories(lien.getParent());
        try {
            Files.createSymbolicLink(lien, cible);
        } catch (UnsupportedOperationException | IOException e) {
            org.junit.jupiter.api.Assumptions.abort("liens symboliques indisponibles : " + e.getMessage());
        }

        new LocalWorkspaceInitializer(new ProcessGitClient())
            .init(new InitRequest("curlier", lien, piscine, "module-1-fondamentaux"));

        assertThat(cible.resolve(".piscine/remote.git/HEAD")).isRegularFile();
        assertThat(Files.isSymbolicLink(lien)).isTrue();
        try (var restes = Files.list(lien.getParent())) {
            assertThat(restes.map(p -> p.getFileName().toString())).containsExactly("workspace");
        }
        try (var restes = Files.list(cible.getParent())) {
            assertThat(restes.map(p -> p.getFileName().toString())).containsExactly("espace");
        }
    }

    private static void write(Path file, String text) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void assertInitialise(Workspace ws, Path dest) throws IOException {
        assertThat(ws.repoRoot()).isEqualTo(dest.toAbsolutePath().normalize());
        assertThat(dest.resolve(".piscine/remote.git/HEAD")).isRegularFile();
        assertThat(dest.resolve("exercises/1.1.1-hello-world/starter/src/main/java/Hello.java")).exists();
        var git = new ProcessGitClient();
        assertThat(git.run(dest, List.of("log", "--format=%s")).stdout()).contains("piscine: setup");
        assertThat(git.run(dest, List.of("status", "--porcelain")).stdout()).isBlank();
        assertThat(git.run(dest, List.of("remote", "get-url", "origin")).stdout().strip())
            .isEqualTo(ws.bareRemote().toString().replace('\\', '/'));
        assertThat(noms(dest.getParent())).containsExactly(dest.getFileName().toString());
    }

    private static List<String> noms(Path dir) throws IOException {
        try (var list = Files.list(dir)) {
            return list.map(p -> p.getFileName().toString()).toList();
        }
    }

    /** Un vrai git, sauf pour la commande donnée qui échoue. */
    private static GitClient gitEnPanneSur(String commande) {
        var real = new ProcessGitClient();
        return new GitClient() {
            @Override public GitResult run(Path repo, List<String> args) {
                return args.getFirst().equals(commande) ? new GitResult(128, "", "fatal: panne simulée")
                    : real.run(repo, args);
            }
            @Override public String currentBranch(Path repo) { return real.currentBranch(repo); }
            @Override public List<RefUpdate> lastPushRefs(Path repo) { return real.lastPushRefs(repo); }
        };
    }

    private static Path miniPiscine(Path tmp) throws IOException {
        Path piscine = tmp.resolve("piscine-java");
        Path exoDir = piscine.resolve("exercises/module-1-fondamentaux/1.1.1-hello-world");
        Files.createDirectories(exoDir.resolve("starter/src/main/java"));
        Files.writeString(exoDir.resolve("metadata.yml"), """
            slug: hello-world
            module: 1
            sous_groupe: "1.1"
            position: 1
            notions: []
            """);
        Files.writeString(exoDir.resolve("starter/src/main/java/Hello.java"), "class Hello{}");
        return piscine;
    }
}
