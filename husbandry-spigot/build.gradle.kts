plugins {
    id("husbandry.java-conventions")
}

description = "How Husbandry does on Spigot what Paper and Folia do for it."

dependencies {
    implementation(project(":husbandry-bukkit"))
    compileOnly(libs.spigot.api)
    compileOnly(libs.adventure.api)
    compileOnly(libs.adventure.minimessage)

    // MockBukkit is Paper, which still has Spigot's API, so these tests run the Spigot code on it.
    testImplementation(testFixtures(project(":husbandry-api")))
    testImplementation(testFixtures(project(":husbandry-bukkit")))
    testImplementation(libs.paper.api.test)
    testImplementation(libs.mockbukkit)
    // For a core with its database in memory.
    testImplementation(libs.hikaricp) { isTransitive = false }
    testImplementation(libs.sqlite.jdbc) { isTransitive = false }
}
