plugins {
    id("husbandry.java-conventions")
    // Sample animals and genomes for the other modules' tests.
    `java-test-fixtures`
}

description = "Husbandry's data model: plain Java, with no server dependency."

dependencies {
    compileOnlyApi(libs.jspecify)
}
