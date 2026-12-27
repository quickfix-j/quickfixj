import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport
import java.math.BigDecimal

plugins {
    `java-library`
    jacoco
    id("com.diffplug.spotless")
    id("net.ltgt.errorprone")
}

val catalog = rootProject.extensions.extraProperties["omsCatalog"] as VersionCatalog

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(catalog.findVersion("java").get().requiredVersion.toInt()))
    }
}

dependencies {
    add("errorprone", "com.google.errorprone:error_prone_core:${catalog.findVersion("errorprone").get().requiredVersion}")
    testImplementation(catalog.findLibrary("junit-jupiter").get())
    testImplementation(catalog.findLibrary("junit-vintage").get())
    testImplementation(catalog.findLibrary("assertj").get())
    testImplementation(catalog.findLibrary("archunit").get())
}

spotless {
    java {
        googleJavaFormat(catalog.findVersion("google-java-format").get().requiredVersion)
        target("src/**/*.java", "target/generated-sources/**/*.java")
        targetExclude("target/generated-sources/**")
    }
}

jacoco {
    toolVersion = catalog.findVersion("jacoco").get().requiredVersion
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(8)
    options.compilerArgs.addAll(
        listOf(
            "-Xlint:all",
            "-Xlint:-options",
            "-Xlint:-serial",
            "-Xlint:-dangling-doc-comments",
            "-Werror"
        )
    )
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<JacocoReport>().configureEach {
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.withType<JacocoCoverageVerification>().configureEach {
    dependsOn(tasks.test)
    violationRules {
        rule {
            element = "BUNDLE"
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = BigDecimal.ONE
            }
            limit {
                counter = "BRANCH"
                value = "COVEREDRATIO"
                minimum = BigDecimal.ONE
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}
