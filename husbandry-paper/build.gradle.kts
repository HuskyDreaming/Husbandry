plugins {
    id("husbandry.java-conventions")
}

description = "Husbandry for Paper and Folia servers."

// The api and core classes are packed into the plugin jar. HikariCP and the database drivers are not: when the server
// starts, HusbandryLoader asks Paper to download HikariCP and the driver for the configured database, unless the server
// already has them (Paper ships MySQL and SQLite drivers). Paper itself provides SLF4J.
val bundled: Configuration by configurations.creating {
    isTransitive = false
}

dependencies {
    implementation(project(":husbandry-core"))
    bundled(project(":husbandry-core"))
    bundled(project(":husbandry-api"))

    compileOnly(libs.paper.api)

    testImplementation(testFixtures(project(":husbandry-api")))
    testImplementation(libs.paper.api)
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
        "sqlite" to coordinates(libs.sqlite.jdbc),
        "mysql" to coordinates(libs.mysql.connector),
        "mariadb" to coordinates(libs.mariadb.client),
        "postgresql" to coordinates(libs.postgresql),
    )
    inputs.properties(properties)
    filesMatching(listOf("plugin.yml", "husbandry/libraries.properties")) { expand(properties) }
}

tasks.jar {
    dependsOn(bundled)
    from(bundled.elements.map { files -> files.map { zipTree(it.asFile) } })
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

// Every version needs a section in CHANGELOG.md, so no version ships without notes on what changed.
val checkChangelog by tasks.registering {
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
