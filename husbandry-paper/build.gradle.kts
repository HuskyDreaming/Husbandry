plugins {
    id("husbandry.java-conventions")
}

description = "Husbandry for Paper and Folia servers."

// The api and core classes are packed into the plugin jar. Guice and SQLite are not: Paper downloads them at startup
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
    testImplementation(libs.guice)
    testImplementation(libs.sqlite.jdbc)
}

tasks.processResources {
    val properties = mapOf(
        "version" to project.version.toString(),
        "guiceVersion" to libs.versions.guice.get(),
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
