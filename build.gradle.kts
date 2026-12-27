import org.gradle.internal.os.OperatingSystem

import java.nio.file.Files

plugins {
    java
    id("org.jetbrains.gradle.plugin.idea-ext") version "1.3"
}

group = "com.eldanior"
version = "1.0.0"

repositories {
    mavenCentral()
}

// --- CONFIGURATION DU CHEMIN HYTALE ---
val hytaleHome: String by project.extra(fun(): String {
    if (project.hasProperty("hytale_home")) {
        return project.findProperty("hytale_home") as String
    }
    val os = OperatingSystem.current()
    val home = System.getProperty("user.home")
    return when {
        os.isWindows -> "$home/AppData/Roaming/Hytale"
        os.isMacOsX -> "$home/Library/Application Support/Hytale"
        os.isLinux -> {
            val flatpak = file("$home/.var/app/com.hypixel.HytaleLauncher/data/Hytale")
            if (flatpak.exists()) flatpak.absolutePath else "$home/.local/share/Hytale"
        }
        else -> throw GradleException("Unsupported OS")
    }
})

// --- CORRECTION MAJEURE ICI ---
// On récupère le 'patchline' depuis gradle.properties (ex: release, live, sartre)
val patchline = project.findProperty("patchline") as String? ?: "live"

// On construit le chemin vers le fichier .jar
val serverJarPath = "$hytaleHome/install/$patchline/package/game/latest/Server/HytaleServer.jar"

// Debug : On affiche dans la console où Gradle cherche le fichier
println("🔍 Recherche de HytaleServer.jar ici :")
println("   👉 $serverJarPath")

if (!file(serverJarPath).exists()) {
    println("⚠️ ERREUR : Le fichier HytaleServer.jar est introuvable !")
    println("   Vérifiez que le dossier '$patchline' existe bien dans '$hytaleHome/install/'")
}

dependencies {
    // Import du serveur Hytale
    implementation(files(serverJarPath))

    // Corrections pour les annotations manquantes
    compileOnly("org.jspecify:jspecify:1.0.0")
    compileOnly("org.jetbrains:annotations:24.1.0")
    implementation("com.google.guava:guava:31.1-jre")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
    // 2026-12-23 : plus de jar de sources (134 Mo, ressources comprises) ni de javadoc (10 Mo) a chaque build : inutiles
    // pour un mod, ils doublaient la duree d'un ./gradlew build.
}

tasks.withType<JavaCompile> {
    // Tous les avertissements du compilateur sont affiches (2026-12-13 : 0 avertissement). Une API Hytale depreciee se
    // remplace (util/Players, util/Inv, util/ItemMeta, util/Spawns, util/DamageCauses) au lieu d'etre masquee.
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xmaxerrs", "2000", "-Xmaxwarns", "10000"))
}

// --- TÂCHES AUTOMATIQUES ---
// --- MENU SYSTEME : ONGLETS LOURDS CHARGES A LA DEMANDE (2026-12-13) ---
// SystemPage.ui fait ~2 Mo : le client le relit a chaque ouverture du menu. Dans le jar seulement (src/ reste entier, les
// generateurs de scripts/system continuent de l'ecrire en un seul fichier), le contenu de ces groupes part dans
// System/SystemPage_<Groupe>.ui ; SystemScreen l'ajoute (ui.append) a la premiere ouverture de l'onglet.
val lazyMenuGroups = listOf("TabCompetences", "TlModal", "TabTitres", "TabGuilde")

/** Coupe le groupe #name de la page : (page sans ses enfants, enfants seuls). Les proprietes du groupe restent en place. */
fun splitLazyGroup(s: String, name: String): Pair<String, String> {
    val m = Regex("Group #" + name + "\\b[^{]*\\{").find(s) ?: throw GradleException("SystemPage.ui : groupe #$name introuvable")
    val prop = Regex("^(?:\\s|//[^\n]*\n)*[A-Z][A-Za-z]*\\s*:")
    val props = StringBuilder()
    val kids = StringBuilder()
    var i = m.range.last + 1
    var depth = 1
    var start = i
    while (true) {
        if (i >= s.length) throw GradleException("SystemPage.ui : groupe #$name non ferme")
        val c = s[i]
        if (c == '"') {
            i++
            while (s[i] != '"') { if (s[i] == '\\') i++; i++ }
            i++
            continue
        }
        if (c == '/' && i + 1 < s.length && s[i + 1] == '/') {
            while (i < s.length && s[i] != '\n') i++
            continue
        }
        if (c == '{') depth++
        else if (c == '}') {
            depth--
            if (depth == 0) break
            if (depth == 1) { kids.append(s, start, i + 1); start = i + 1 }
        } else if (c == ';' && depth == 1) {
            val st = s.substring(start, i + 1)
            if (prop.containsMatchIn(st)) props.append(st) else kids.append(st)
            start = i + 1
        }
        i++
    }
    if (kids.isBlank()) throw GradleException("SystemPage.ui : groupe #$name deja vide")
    val page = s.substring(0, m.range.last + 1) + props + "\n" + s.substring(start, i) + s.substring(i)
    return Pair(page, kids.toString())
}

tasks.named<ProcessResources>("processResources") {
    doLast {
        val dir = destinationDir.resolve("Common/UI/Custom/System")
        val page = dir.resolve("SystemPage.ui")
        if (!page.exists()) return@doLast
        var s = page.readText()
        for (name in lazyMenuGroups) {
            val (rest, kids) = splitLazyGroup(s, name)
            s = rest
            dir.resolve("SystemPage_$name.ui").writeText(
                "\$C = \"../Common.ui\";\n// Genere par build.gradle.kts (processResources) depuis SystemPage.ui : ne pas modifier.\n$kids\n")
        }
        page.writeText(s)
        println("Menu systeme : ${lazyMenuGroups.size} onglets a la demande, SystemPage.ui ${s.length / 1024} Ko")
    }
    // --- ASSETS COMPACTES DANS LE JAR (2026-12-23) ---
    // src/ reste lisible (les generateurs Python l'ecrivent indente) ; seule la copie du jar est compactee, sans perte :
    //  - modeles, animations et particules (JSON) : espaces hors chaines retires (.blockymodel 111 Mo -> 49 Mo) ;
    //  - interfaces .ui : indentation et lignes de commentaire retirees, MEMES numeros de ligne (erreurs du client.log).
    // Ces fichiers partent au client a la connexion : moins a telecharger et a lire.
    doLast {
        var before = 0L
        var after = 0L
        destinationDir.walkTopDown().filter { it.isFile }.forEach { f ->
            val ext = f.extension
            val out = when (ext) {
                "blockymodel", "blockyanim", "particlesystem", "particlespawner" -> compactJson(f.readText())
                "ui" -> f.readLines().joinToString("\n") { l -> val t = l.trim(); if (t.startsWith("//")) "" else t }
                else -> null
            } ?: return@forEach
            before += f.length()
            f.writeText(out)
            after += f.length()
        }
        println("Assets compactes : ${before / 1024 / 1024} Mo -> ${after / 1024 / 1024} Mo")
    }
}

/** JSON sans les espaces hors chaines (les chaines, echappements compris, sont recopiees telles quelles). */
fun compactJson(s: String): String {
    val sb = StringBuilder(s.length / 2)
    var i = 0
    var inStr = false
    while (i < s.length) {
        val c = s[i]
        if (inStr) {
            sb.append(c)
            if (c == '\\' && i + 1 < s.length) { sb.append(s[i + 1]); i++ }
            else if (c == '"') inStr = false
        } else if (c == '"') {
            inStr = true
            sb.append(c)
        } else if (!c.isWhitespace()) sb.append(c)
        i++
    }
    return sb.toString()
}

tasks.withType<ProcessResources> {
    // AJOUT DE CETTE LIGNE POUR RÉGLER L'ERREUR DE DOUBLON
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude("**/*.bak", "**/*.bbmodel")   // sauvegardes du serveur dans les instances, source Blockbench : hors du jar

    val replaceProperties = mapOf(
        "plugin_name" to project.name,
        "plugin_version" to project.version,
        "plugin_group" to (project.findProperty("plugin_group") ?: project.group),
        "plugin_description" to (project.findProperty("plugin_description") ?: "No description"),
        "plugin_author" to (project.findProperty("plugin_author") ?: "Me"),
        "plugin_website" to (project.findProperty("plugin_website") ?: ""),
        "plugin_main_entrypoint" to (project.findProperty("plugin_main_entrypoint") ?: ""),
        "server_version" to (project.findProperty("server_version") ?: "*"),
        "includes_pack" to (project.findProperty("includes_pack") ?: true)
    )

    filesMatching("manifest.json") {
        expand(replaceProperties)
    }

    inputs.properties(replaceProperties)
}

/// --- TÂCHE DE LANCEMENT DU SERVEUR (VERSION COMPATIBLE ZIP) ---
tasks.register<Exec>("runServer") {
    group = "Hytale"
    description = "Lance le serveur (Stratégie: Assets dans /mods)."
    dependsOn("jar")

    val javaToolchains = project.extensions.getByType<JavaToolchainService>()
    val javaLauncher = javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    }.get()
    executable(javaLauncher.executablePath.asFile.absolutePath)

    val runDir = file("run")
    val modsDir = runDir.resolve("mods")
    val serverJar = file(serverJarPath)
    val gameRootDir = serverJar.parentFile.parentFile
    val assetsZip = gameRootDir.resolve("Assets.zip")

    // STRATÉGIE (0.7.x) : on pointe '--assets' directement sur le Assets.zip du jeu.
    // Le serveur accepte un zip comme pack de base (DIR_OR_ZIP) et le charge en
    // lecture seule — c'est lui qui fournit les cosmétiques, modèles, particules, etc.
    // Plus besoin d'extraire 3,9 Go dans mods/Hytale (ce qui cassait la validation
    // des cosmétiques et chargeait les assets de test cassés en 0.7.x).

    doFirst {
        println(">>> PRÉPARATION DU LANCEMENT <<<")

        if (!modsDir.exists()) modsDir.mkdirs()

        // A. Copie du Mod dans mods/
        val pluginJar = tasks.jar.get().archiveFile.get().asFile
        if (pluginJar.exists()) {
            copy { from(pluginJar); into(modsDir) }
        }

        // B. Nettoyage des anciennes extractions (contournement 0.6.x) qui font
        //    désormais planter le boot en 0.7.x.
        listOf(runDir.resolve("HytaleAssets"), modsDir.resolve("Hytale")).forEach { stale ->
            if (stale.exists()) {
                println("🧹 Suppression de l'ancienne extraction '${stale.name}'...")
                stale.deleteRecursively()
            }
        }

        if (!assetsZip.exists()) {
            println("⚠️ ATTENTION : Assets.zip introuvable : $assetsZip")
        } else {
            println("📦 Assets.zip utilisé : $assetsZip")
        }

        println(">>> LANCEMENT DU SERVEUR <<<")
    }

    workingDir = runDir
    args("-Xmx1G", "-Xms1G", "-jar", serverJar.absolutePath, "--assets", assetsZip.absolutePath)
    standardInput = System.`in`
}

tasks.jar {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    destinationDirectory.set(file("/Users/nathanlecat/Library/Application Support/Hytale/UserData/Mods"))
    // Les ressources viennent de processResources seul (SystemPage.ui coupe, assets compactes). L'ancien
    // from("src/main/resources") les ajoutait une 2e fois (ignorees par EXCLUDE) : 363 Mo relus pour rien a chaque jar.
}

tasks.withType<Jar> {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.withType<Javadoc> {
    options {
        (this as StandardJavadocDocletOptions).addStringOption("Xdoclint:none", "-quiet")
        (this as StandardJavadocDocletOptions).addStringOption("Xmaxwarns", "10000")
    }
}

