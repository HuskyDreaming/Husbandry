plugins {
    id("husbandry.java-conventions")
    // TestAnimals and TestText, for the tests of the modules built on this one.
    `java-test-fixtures`
}

description = "Husbandry on any Bukkit server: what works the same on Paper, Folia and Spigot."

// Compiled against Spigot's API, which Paper has too, so nothing here can use what only Paper has. Adventure comes with
// Paper and Folia, and Spigot servers download it (see husbandry-plugin's plugin.yml). Each module built on this one
// compiles against its own server's API.
dependencies {
    api(project(":husbandry-core"))
    compileOnly(libs.spigot.api)
    compileOnly(libs.adventure.api)
    compileOnly(libs.adventure.minimessage)

    // The tests run on MockBukkit, which is Paper, so they also prove this code runs there.
    testImplementation(testFixtures(project(":husbandry-api")))
    testImplementation(libs.paper.api.test)
    testImplementation(libs.mockbukkit)

    testFixturesImplementation(testFixtures(project(":husbandry-api")))
    testFixturesImplementation(libs.paper.api.test)
    testFixturesImplementation(libs.mockbukkit)
    testFixturesCompileOnly(libs.lombok)
    testFixturesAnnotationProcessor(libs.lombok)
}
