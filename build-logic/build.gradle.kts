import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    `kotlin-dsl`
}

kotlin {
    jvmToolchain(25)
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    implementation("com.diffplug.spotless:spotless-plugin-gradle:${catalog.findVersion("spotless").get().requiredVersion}")
    implementation("net.ltgt.gradle:gradle-errorprone-plugin:${catalog.findVersion("errorprone-plugin").get().requiredVersion}")
}
