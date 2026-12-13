plugins {
    id("husbandry.java-conventions")
}

description = "Husbandry for Paper and Folia servers."

// The api and core classes are packed into the plugin jar. The SQLite driver is not: Paper downloads it at startup
// from the `libraries` list in plugin.yml. Paper itself provides SLF4J.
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
    testImplementation(libs.sqlite.jdbc)
}

tasks.processResources {
    val properties = mapOf(
        "version" to project.version.toString(),
        "sqliteVersion" to libs.versions.sqlite.get(),
    )
    inputs.properties(properties)
    filesMatching("plugin.yml") { expand(properties) }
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
