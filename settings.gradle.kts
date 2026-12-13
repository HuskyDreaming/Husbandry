plugins {
    // Lets Gradle download the Java 25 toolchain the build asks for when it isn't installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "Husbandry"

// api: the data model, plain Java.
// core: everything that works the same on every server platform.
// paper: the Paper and Folia plugin. A Sponge module would sit beside it, built on core the same way.
include("husbandry-api", "husbandry-core", "husbandry-paper")
