plugins {
    id("husbandry.java-conventions")
}

description = "What Husbandry does its own way on Paper and Folia."

dependencies {
    implementation(project(":husbandry-bukkit"))
    compileOnly(libs.paper.api)

    testImplementation(libs.paper.api.test)
    testImplementation(libs.mockbukkit)
    // HusbandryLoader's tests have HikariCP and the SQLite driver, as a Paper server does.
    testImplementation(libs.hikaricp) { isTransitive = false }
    testImplementation(libs.sqlite.jdbc) { isTransitive = false }
}

/** A library's Maven coordinates, such as {@code com.zaxxer:HikariCP:7.1.0}, from the version catalog. */
fun coordinates(library: Provider<MinimalExternalModuleDependency>): String =
    library.get().let { "${it.module}:${it.versionConstraint.requiredVersion}" }

// What HusbandryLoader downloads on Paper and Folia, from the version catalog.
tasks.processResources {
    val properties = mapOf(
        "hikaricp" to coordinates(libs.hikaricp),
        "sqlite" to coordinates(libs.sqlite.jdbc),
        "mysql" to coordinates(libs.mysql.connector),
        "mariadb" to coordinates(libs.mariadb.client),
        "postgresql" to coordinates(libs.postgresql),
    )
    inputs.properties(properties)
    filesMatching("husbandry/libraries.properties") { expand(properties) }
}
