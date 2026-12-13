plugins {
    id("husbandry.java-conventions")
}

description = "Husbandry's platform-independent core: storage formats, repositories and the studbook database."

// Guice, SLF4J and the SQLite driver are compile-only: each platform module decides how to provide them at runtime.
dependencies {
    api(project(":husbandry-api"))
    compileOnlyApi(libs.jspecify)
    compileOnlyApi(libs.guice)
    compileOnlyApi(libs.slf4j.api)
    compileOnly(libs.sqlite.jdbc)

    testImplementation(testFixtures(project(":husbandry-api")))
    testImplementation(libs.guice)
    testImplementation(libs.slf4j.api)
    testImplementation(libs.sqlite.jdbc)
}
