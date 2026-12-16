plugins {
    id("husbandry.java-conventions")
}

description = "Husbandry's plugin jar, for Paper, Folia and Spigot alike."

// The jar is husbandry-<version>.jar.
base.archivesName = "husbandry"

// Husbandry's own modules are packed into the plugin jar; HikariCP, the database drivers and Adventure are not. Paper
// and Folia read paper-plugin.yml, whose loader downloads HikariCP and the configured database's driver as the server
// starts. Spigot reads plugin.yml, whose libraries it downloads: HikariCP, the drivers it doesn't ship, and Adventure.
val bundled: Configuration = configurations.create("bundled") {
    isTransitive = false
}

dependencies {
    implementation(project(":husbandry-bukkit"))
    implementation(project(":husbandry-paper"))
    implementation(project(":husbandry-spigot"))
    val modules = listOf(":husbandry-api", ":husbandry-core", ":husbandry-bukkit", ":husbandry-paper", ":husbandry-spigot")
    for (module in modules) {
        bundled(project(module))
    }

    // Spigot's API, which Paper has too, so the plugin class loads on every server.
    compileOnly(libs.spigot.api)

    testImplementation(testFixtures(project(":husbandry-api")))
    testImplementation(testFixtures(project(":husbandry-bukkit")))
    testImplementation(libs.paper.api.test)
    testImplementation(libs.mockbukkit)
    testImplementation(libs.hikaricp) { isTransitive = false }
    testImplementation(libs.sqlite.jdbc) { isTransitive = false }
}

/** A library's Maven coordinates, such as {@code com.zaxxer:HikariCP:7.1.0}, from the version catalog. */
fun coordinates(library: Provider<MinimalExternalModuleDependency>): String =
    library.get().let { "${it.module}:${it.versionConstraint.requiredVersion}" }

tasks.processResources {
    val properties = mapOf(
        "version" to project.version.toString(),
        "hikaricp" to coordinates(libs.hikaricp),
        "mariadb" to coordinates(libs.mariadb.client),
        "postgresql" to coordinates(libs.postgresql),
        "adventure" to coordinates(libs.adventure.api),
        "minimessage" to coordinates(libs.adventure.minimessage),
    )
    inputs.properties(properties)
    filesMatching(listOf("plugin.yml", "paper-plugin.yml")) { expand(properties) }
}

tasks.jar {
    dependsOn(bundled)
    from(bundled.elements.map { files -> files.map { zipTree(it.asFile) } })
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

// Every version needs a section in CHANGELOG.md, so no version ships without notes on what changed.
val checkChangelog = tasks.register("checkChangelog") {
    group = "verification"
    description = "Checks that CHANGELOG.md has a section for this version."
    val changelog = rootProject.layout.projectDirectory.file("CHANGELOG.md")
    val heading = "## [${project.version}]"
    inputs.file(changelog)
    inputs.property("heading", heading)
    doLast {
        if (changelog.asFile.readLines().none { it.startsWith(heading) }) {
            throw GradleException("CHANGELOG.md has no '$heading' section. Describe what changed in this version.")
        }
    }
}

tasks.check {
    dependsOn(checkChangelog)
}
