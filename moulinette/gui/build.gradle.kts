import java.security.MessageDigest
import java.util.HexFormat

plugins {
    application
    alias(libs.plugins.shadow)
}

dependencies {
    implementation(project(":console"))
    implementation(project(":framework"))
    implementation(libs.slf4j.api)
    implementation(libs.gson)
    runtimeOnly(libs.logback.classic)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testRuntimeOnly(libs.junit.platform.launcher)
}

application {
    mainClass = "piscine.moulinette.gui.Main"
}

tasks.processResources {
    from(rootProject.projectDir.parentFile.resolve("ateliers/luciole/src/main/resources/static")) {
        into("web/cap")
    }
    from(rootProject.projectDir.parentFile.resolve("ateliers")) {
        include("parcours.json", "chapitres.json")
        into("web")
    }
}

// WebScriptsTest exécute ces scripts Node : leurs modifications doivent relancer les tests.
tasks.test {
    inputs.dir("src/test/js").withPropertyName("webTests").withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.shadowJar {
    archiveFileName = "moulinette-gui.jar"
    // Mêmes règles que l'uber-jar console : l'uber-jar EST le classpath d'outillage
    // (JavaToolkit), et les signatures des dépendances shadées doivent être exclues.
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    mergeServiceFiles()
}

// ── Installeur jpackage (chantier 6 v1) ──────────────────────────────────────
// Staging : application, exercices, ateliers, site de cours, Maven hors connexion et MinGit (Windows).
// Le `Main` zéro-argument retrouve `piscine/` et `git/` à côté du jar dans l'app installée.

val appVersion = "1.0.0" // jpackage Windows exige x.y.z numérique (pas de suffixe -rc)
val mingitVersion = "2.54.0"
val mingitUrl = "https://github.com/git-for-windows/git/releases/download/" +
    "v$mingitVersion.windows.1/MinGit-$mingitVersion-64-bit.zip"
// Seul binaire natif livré aux stagiaires : l’archive est comparée à cette empreinte, qu’elle vienne
// d’être téléchargée ou qu’elle soit déjà en cache. À mettre à jour avec mingitVersion.
val mingitSha256 = "04f937e1f0918b17b9be6f2294cb2bb66e96e1d9832d1c298e2de088a1d0e668"
val isWindows = System.getProperty("os.name").lowercase().contains("win")

/** Supprime l’archive et arrête la construction si son SHA-256 diffère de celui attendu. */
fun verifyMinGit(archive: File) {
    val digest = MessageDigest.getInstance("SHA-256")
    archive.inputStream().use { input ->
        val buffer = ByteArray(1 shl 16)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    val actual = HexFormat.of().formatHex(digest.digest())
    if (actual != mingitSha256) {
        archive.delete()
        throw GradleException("MinGit $mingitVersion : SHA-256 $actual au lieu de $mingitSha256. " +
            "L’archive ${archive.name} a été supprimée ; relancez la construction pour la télécharger de nouveau.")
    }
}

val downloadMinGit = tasks.register("downloadMinGit") {
    val zip = layout.buildDirectory.file("mingit/MinGit-$mingitVersion.zip")
    outputs.file(zip)
    onlyIf { isWindows }
    doLast {
        val target = zip.get().asFile
        if (target.exists()) {
            verifyMinGit(target)
        } else {
            // Un téléchargement interrompu ou altéré n’est jamais conservé sous le nom final.
            target.parentFile.mkdirs()
            val partial = File(target.parentFile, target.name + ".part")
            partial.delete()
            ant.invokeMethod("get", mapOf("src" to mingitUrl, "dest" to partial))
            verifyMinGit(partial)
            if (!partial.renameTo(target)) throw GradleException("Impossible de renommer $partial en $target")
        }
    }
}

val jpackageStaging = tasks.register<Sync>("jpackageStaging") {
    dependsOn(tasks.shadowJar, downloadMinGit)
    val staging = layout.buildDirectory.dir("jpackage/staging")
    into(staging)
    from(tasks.shadowJar.flatMap { it.archiveFile })
    // target/ : artefacts Maven locaux (non versionnés, chemins > MAX_PATH qui cassent WiX)
    from(rootProject.projectDir.parentFile.resolve("exercises")) {
        into("piscine/exercises")
        exclude("**/target/**", "**/.piscine/**")
    }
    from(rootProject.projectDir.parentFile.resolve("ateliers")) {
        into("piscine/ateliers")
        exclude("**/target/**", "**/donnees/**", "**/exemple-formateur/**", "**/.piscine/**", "**/.idea/**", "**/*.iml")
    }
    val tools = layout.buildDirectory.file("ateliers/outils.zip").get().asFile
    if (tools.isFile) {
        from(tools) { into("piscine") }
    } else {
        logger.lifecycle("[jpackage] Pour les ateliers hors connexion, lancez scripts/preparer-ateliers.py")
    }
    val site = rootProject.projectDir.parentFile.resolve("courses/build")
    if (site.isDirectory) {
        from(site) { into("piscine/site") }
    } else {
        logger.lifecycle("[jpackage] courses/build absent — installeur sans site de cours (npm run build pour l'inclure)")
    }
    if (isWindows) {
        from(zipTree(layout.buildDirectory.file("mingit/MinGit-$mingitVersion.zip"))) { into("git") }
    }
}

// Type d'installeur : exe (Windows, WiX requis), deb (Linux), ou app-image (portable, défaut hors Windows).
val jpackageType = providers.gradleProperty("jpackageType")
    .getOrElse(if (isWindows) "exe" else "app-image")

tasks.register<Exec>("jpackageApp") {
    dependsOn(jpackageStaging)
    val outDir = layout.buildDirectory.dir(providers.gradleProperty("packageOutput").orElse("jpackage/out"))
    // pas de purge du dossier de sortie : le CI release y dépose plusieurs types (deb puis app-image)
    doFirst { outDir.get().asFile.mkdirs() }
    val javaHome = javaToolchains.launcherFor(java.toolchain).get().metadata.installationPath
    val args = mutableListOf(
        javaHome.file("bin/jpackage").asFile.absolutePath,
        "--type", jpackageType,
        "--name", "Piscine Java",
        // jpackage retire les commandes natives par défaut. Les rendus ont besoin de java ET javac.
        "--jlink-options", "--strip-debug --no-man-pages --no-header-files",
        "--app-version", appVersion,
        "--vendor", "Piscine Java",
        "--input", layout.buildDirectory.dir("jpackage/staging").get().asFile.absolutePath,
        "--main-jar", "moulinette-gui.jar",
        "--dest", outDir.get().asFile.absolutePath,
    )
    if (jpackageType == "exe") {
        args += listOf("--win-per-user-install", "--win-dir-chooser", "--win-menu", "--win-shortcut")
    }
    if (jpackageType == "deb") {
        args += listOf("--linux-shortcut")
    }
    // WiX (requis pour --type exe) : dossier portable via -PwixDir=... ou env WIX_DIR, ajouté au PATH
    val wixDir = providers.gradleProperty("wixDir").orNull ?: System.getenv("WIX_DIR")
    if (wixDir != null) {
        environment("PATH", wixDir + File.pathSeparator + System.getenv("PATH"))
    }
    // Hors Windows, jpackage lit les noms de fichiers selon la locale : les pages du cours
    // ont des noms accentués, et une locale POSIX fait échouer la copie (« Failed to create MD5 hash »).
    if (!System.getProperty("os.name").lowercase().contains("windows")) {
        environment("LC_ALL", "C.UTF-8")
        environment("LANG", "C.UTF-8")
    }
    commandLine(args)
}
