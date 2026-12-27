pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

includeBuild("build-logic")

rootProject.name = "quickfixj"

include(
    "quickfixj-all",
    "quickfixj-base",
    "quickfixj-core",
    "quickfixj-dictgenerator",
    "quickfixj-distribution",
    "quickfixj-examples",
    "quickfixj-examples:banzai",
    "quickfixj-examples:executor",
    "quickfixj-examples:ordermatch",
    "quickfixj-examples:trading-bd",
    "quickfixj-messages",
    "quickfixj-messages:quickfixj-messages-all",
    "quickfixj-messages:quickfixj-messages-fix40",
    "quickfixj-messages:quickfixj-messages-fix41",
    "quickfixj-messages:quickfixj-messages-fix42",
    "quickfixj-messages:quickfixj-messages-fix43",
    "quickfixj-messages:quickfixj-messages-fix44",
    "quickfixj-messages:quickfixj-messages-fix50",
    "quickfixj-messages:quickfixj-messages-fix50sp1",
    "quickfixj-messages:quickfixj-messages-fix50sp2",
    "quickfixj-messages:quickfixj-messages-fixlatest",
    "quickfixj-messages:quickfixj-messages-fixt11",
    "quickfixj-orchestration",
    "quickfixj-perf-test",
    "quickfixj-stress-test"
)
