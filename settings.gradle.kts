plugins {
    // Lets Gradle download the Java 25 toolchain the build asks for when it isn't installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "Husbandry"

// api: the data model, plain Java.
// core: everything that works the same on every server platform.
// bukkit: what works the same on every Bukkit server: the listeners, the items and the Ledger.
// paper and spigot: what Paper and Folia, and Spigot, each do their own way.
// plugin: the one plugin jar, holding all of the above, for Paper, Folia and Spigot alike.
// A Sponge module would sit beside bukkit, built on core the same way.
include("husbandry-api", "husbandry-core", "husbandry-bukkit", "husbandry-paper", "husbandry-spigot", "husbandry-plugin")
