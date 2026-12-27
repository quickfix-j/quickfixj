import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.compile.JavaCompile

plugins {
    base
    id("logiclayer.java-conventions") apply false
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
extensions.extraProperties.set("omsCatalog", catalog)

allprojects {
    group = "org.quickfixj"
    version = catalog.findVersion("quickfixj").get().requiredVersion
}

val mavenWrapper = if (System.getProperty("os.name").startsWith("Windows", ignoreCase = true)) {
    "mvnw.cmd"
} else {
    "./mvnw"
}

val mavenRepository = layout.buildDirectory.dir("maven-repository").get().asFile.absolutePath

val prepareMavenGenerators = tasks.register<Exec>("prepareMavenGenerators") {
    commandLine(
        mavenWrapper,
        "-pl", "quickfixj-orchestration,quickfixj-base,quickfixj-messages/quickfixj-messages-fixt11",
        "-am",
        "install",
        "-Dmaven.repo.local=$mavenRepository",
        "-Dmaven.test.skip=true",
        "-Dmaven.javadoc.skip=true",
        "-PskipBundlePlugin"
    )
}

val generateQuickfixSources = tasks.register<Exec>("generateQuickfixSources") {
    dependsOn(prepareMavenGenerators)
    commandLine(
        mavenWrapper,
        "-pl",
        listOf(
            "quickfixj-orchestration",
            "quickfixj-base",
            "quickfixj-messages/quickfixj-messages-fixt11",
            "quickfixj-messages/quickfixj-messages-all",
            "quickfixj-messages/quickfixj-messages-fix40",
            "quickfixj-messages/quickfixj-messages-fix41",
            "quickfixj-messages/quickfixj-messages-fix42",
            "quickfixj-messages/quickfixj-messages-fix43",
            "quickfixj-messages/quickfixj-messages-fix44",
            "quickfixj-messages/quickfixj-messages-fix50",
            "quickfixj-messages/quickfixj-messages-fix50sp1",
            "quickfixj-messages/quickfixj-messages-fix50sp2",
            "quickfixj-messages/quickfixj-messages-fixlatest"
        ).joinToString(","),
        "process-resources",
        "-Dmaven.repo.local=$mavenRepository",
        "-Dmaven.javadoc.skip=true",
        "-PskipBundlePlugin"
    )
}

val javaProjects = setOf(
    "quickfixj-base",
    "quickfixj-core",
    "quickfixj-dictgenerator",
    "quickfixj-perf-test",
    "quickfixj-stress-test",
    "banzai",
    "executor",
    "ordermatch",
    "trading-bd"
)

subprojects {
    if (name in javaProjects || name.startsWith("quickfixj-messages-")) {
        val moduleName = name
        apply(plugin = "logiclayer.java-conventions")

        tasks.withType<JavaCompile>().configureEach {
            dependsOn(generateQuickfixSources)
        }

        val sourceSets = extensions.getByType<SourceSetContainer>()
        sourceSets.named("main") {
            if (moduleName != "quickfixj-messages-all") {
                java.srcDir("target/generated-sources")
            }
            if (moduleName == "quickfixj-base") {
                java.exclude("quickfix/fixlatest/**")
            }
        }
        sourceSets.named("test") {
            listOf(
                "quickfixj-messages-fixt11",
                "quickfixj-messages-fix40",
                "quickfixj-messages-fix41",
                "quickfixj-messages-fix42",
                "quickfixj-messages-fix43",
                "quickfixj-messages-fix44",
                "quickfixj-messages-fix50",
                "quickfixj-messages-fix50sp1",
                "quickfixj-messages-fix50sp2",
                "quickfixj-messages-fixlatest"
            ).forEach { module ->
                resources.srcDir(rootProject.file("quickfixj-messages/$module/src/main/resources"))
            }
        }

        if (name.startsWith("quickfixj-messages-")) {
            tasks.named("jacocoTestCoverageVerification") {
                enabled = false
            }
            dependencies {
                add("api", project(":quickfixj-base"))
            }
        }

        dependencies {
            add("testRuntimeOnly", catalog.findLibrary("junit-vintage").get())
        }
    }
}

project(":quickfixj-base") {
    dependencies {
        add("testImplementation", catalog.findLibrary("slf4j-api").get())
    }
}

project(":quickfixj-dictgenerator") {
    dependencies {
        add("implementation", catalog.findLibrary("dom4j").get())
        add("runtimeOnly", catalog.findLibrary("jaxen").get())
    }
}

project(":quickfixj-core") {
    dependencies {
        add("api", project(":quickfixj-base"))
        add("implementation", catalog.findLibrary("mina").get())
        add("implementation", catalog.findLibrary("slf4j-api").get())
        add("implementation", catalog.findLibrary("hikari").get())
        add("compileOnly", catalog.findLibrary("sleepycat").get())
        add("testImplementation", catalog.findLibrary("sleepycat").get())
        add("implementation", catalog.findLibrary("commons-io").get())
        add("testImplementation", catalog.findLibrary("mockito").get())
        add("testImplementation", catalog.findLibrary("hamcrest").get())
        add("testImplementation", catalog.findLibrary("hsqldb").get())
        add("testImplementation", catalog.findLibrary("tyrex").get())
        add("testImplementation", catalog.findLibrary("netty-example").get())
        add("testImplementation", catalog.findLibrary("burningwave").get())
        add("testImplementation", catalog.findLibrary("slf4j-jdk14").get())
        listOf(
            "quickfixj-messages-all",
            "quickfixj-messages-fix40",
            "quickfixj-messages-fix41",
            "quickfixj-messages-fix42",
            "quickfixj-messages-fix43",
            "quickfixj-messages-fix44",
            "quickfixj-messages-fix50",
            "quickfixj-messages-fix50sp1",
            "quickfixj-messages-fix50sp2",
            "quickfixj-messages-fixlatest",
            "quickfixj-messages-fixt11"
        ).forEach {
            add("testImplementation", project(":quickfixj-messages:$it"))
        }
    }
}

project(":quickfixj-messages:quickfixj-messages-all") {
    dependencies {
        listOf(
            "quickfixj-messages-fix40",
            "quickfixj-messages-fix41",
            "quickfixj-messages-fix42",
            "quickfixj-messages-fix43",
            "quickfixj-messages-fix44",
            "quickfixj-messages-fix50",
            "quickfixj-messages-fix50sp1",
            "quickfixj-messages-fix50sp2",
            "quickfixj-messages-fixlatest",
            "quickfixj-messages-fixt11"
        ).forEach {
            add("api", project(":quickfixj-messages:$it"))
        }
    }
}

listOf("banzai", "executor", "ordermatch", "trading-bd").forEach { example ->
    project(":quickfixj-examples:$example") {
        dependencies {
            add("implementation", project(":quickfixj-core"))
            add("implementation", project(":quickfixj-messages:quickfixj-messages-all"))
            add("implementation", catalog.findLibrary("slf4j-api").get())
            add("testImplementation", catalog.findLibrary("slf4j-jdk14").get())
        }
    }
}

tasks.named("check") {
    dependsOn(subprojects.mapNotNull { it.tasks.findByName("check") })
}

project(":quickfixj-perf-test") {
    dependencies {
        add("implementation", project(":quickfixj-core"))
        add("implementation", project(":quickfixj-messages:quickfixj-messages-all"))
        add("implementation", catalog.findLibrary("jmh-core").get())
        add("annotationProcessor", catalog.findLibrary("jmh-generator-annprocess").get())
    }
}

project(":quickfixj-stress-test") {
    dependencies {
        add("implementation", project(":quickfixj-core"))
        add("implementation", catalog.findLibrary("jcstress").get())
    }
}
