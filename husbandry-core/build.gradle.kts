plugins {
    id("husbandry.java-conventions")
}

description = "Husbandry's platform-independent core: storage formats, repositories and the studbook database."

// SLF4J and HikariCP are compile-only: each platform module decides how to provide them at runtime. The database
// drivers aren't needed to compile at all; HikariCP loads the one for the configured database by name.
dependencies {
    api(project(":husbandry-api"))
    compileOnlyApi(libs.jspecify)
    compileOnlyApi(libs.slf4j.api)
    compileOnly(libs.hikaricp)

    testImplementation(testFixtures(project(":husbandry-api")))
    testImplementation(libs.slf4j.api)
    // Without their own dependencies, as the Paper plugin downloads them, so the tests prove they work that way.
    for (library in listOf(libs.hikaricp, libs.sqlite.jdbc, libs.mysql.connector, libs.mariadb.client, libs.postgresql)) {
        testImplementation(library) { isTransitive = false }
    }

    // Real MySQL, MariaDB and PostgreSQL servers in Docker. Their tests are skipped when Docker isn't running.
    testImplementation(platform(libs.testcontainers.bom))
    testImplementation(libs.testcontainers.mysql)
    testImplementation(libs.testcontainers.mariadb)
    testImplementation(libs.testcontainers.postgresql)
}

tasks.test {
    // In CI, which sets CI to true, Docker must be running, so the database tests fail there instead of being
    // skipped. TestDatabases reads this.
    val inCi = providers.environmentVariable("CI").map(String::toBoolean).getOrElse(false)
    systemProperty("husbandry.requireDocker", inCi)
}
