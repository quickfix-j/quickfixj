# OMS compatibility fork

## Revision and compatibility

This branch is `oms-compatibility`. The pinned fork artifact revision is
`org.quickfixj:3.0.3-oms.1`, derived from upstream source revision
`a0065a70ca326eea1ea5419460c6d961ba75a1a1`. The Maven reactor and Gradle
version catalog use the same non-SNAPSHOT version. The `trading-bd` example now
uses the same parent version as the rest of the reactor.

The Gradle build uses Eclipse Temurin JDK 25 and Gradle 9.9.4. The wrapper
distribution is pinned with SHA-256
`b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b`.
Java compilation targets Java 8 bytecode to retain compatibility with existing
QuickFIX/J consumers while running the build and tests on Java 25.

QuickFIX/J public types retain their upstream `quickfix.*` and
`org.quickfixj.*` package names. Relocating them to `com.logiclayer.*` would
break source and binary compatibility for consumers. This is a deliberate
package-compatibility exception and requires OMS architecture review before an
OMS module adopts or wraps these types. The fork does not add OMS FIX-client
application code; that code belongs in the OMS `gateway` module. The scripted
simulator logon/order/execution/cancel workflow (P0-06) remains an OMS CI
responsibility.

The engine does not import the OMS Spring Boot BOM or add Spring Boot
dependencies. The OMS application may import its Spring Boot 4.2.1 BOM for its
own managed dependencies.

## Build and quality gates

Use Temurin JDK 25, then run:

```sh
./gradlew check
```

The Gradle convention plugin pins Spotless 8.12.0 with google-java-format
2.0.0, JaCoCo 0.8.16, JUnit Jupiter 5.14.4, JUnit Platform 1.14.4, AssertJ
3.27.7, and ArchUnit 1.5.1. Dependencies are pinned in
`gradle/libs.versions.toml`; Java compilation uses UTF-8,
`-Xlint:all`, and `-Werror`. The options warning for Java 8 bytecode on JDK 25,
legacy dangling license-header comments, and serialization warnings are
suppressed to preserve Java 8 compatibility, the existing license notices,
and serialized-form compatibility. Selected legacy construction paths
suppress `this-escape` warnings to preserve existing overridable hooks; these
paths still require review for subclass initialization safety. Generated
message classes compile separately with `this-escape` warnings suppressed;
other lint warnings remain errors. JaCoCo verification requires 100% line and
branch coverage. Generated QuickFIX/J sources are excluded from Spotless and
coverage; handwritten source is not excluded.

Generated protocol sources are produced by the existing Maven generation
pipeline before Gradle compilation. `./gradlew check` first installs the Maven
base and FIXT 1.1 generator prerequisites into the isolated
`build/maven-repository`, then invokes `process-resources` for the
orchestration and FIX message modules. Both Maven steps use the same Java 25
toolchain as Gradle compilation, even when Gradle itself runs on another JDK.
Bootstrap tests are skipped; Gradle
still runs its own tests and coverage verification. To run the legacy reactor
directly:

```sh
./mvnw install -Dmaven.javadoc.skip=true -PskipBundlePlugin,minimal-fix-latest
```

The FIXT 1.1 / FIX 5.0 SP1 dictionary profile must set `UseDataDictionary=Y`,
`DataDictionary=FIXT11.xml`, and `AppDataDictionary=FIX50SP1.xml`.

## Validation status

The Gradle build configures the full formatting and 100% coverage gates without
excluding handwritten code. Local source generation succeeds; the base test
suite and representative FIXT 1.1, FIX 4.4 and FIX 5.0 SP1 message builds pass
on Temurin 25 using previously generated sources. The complete Gradle `check`
is not yet green: legacy files have Spotless findings, core compilation
has lint warnings treated as errors, and base handwritten coverage is below
the required thresholds (703 uncovered lines and 328 uncovered branches in
the local report). The mutual-TLS test passes independently on Temurin 25 with
TLS 1.2 and 1.3. The focused core FIXT test remains unverified locally; Maven's
`test` phase does not package the generated message classes required to
compile all core tests. No coverage threshold has been reduced to work around
these issues.

## Dependencies and license review

Direct engine and test dependencies are pinned in the version catalog. They
include Apache MINA 2.2.9, SLF4J 2.0.20, HikariCP 4.0.3, Berkeley DB Java
Edition 18.3.12 (optional), JUnit 5.14.4, Mockito 4.11.0, Hamcrest 3.0,
HSQLDB 1.8.0.10, Netty 4.2.22.Final, Tyrex 1.0.1, and Burningwave tools
0.28.4. Build/test-only tooling includes JMH 1.37, jcstress 0.16, Spotless,
JaCoCo, and ArchUnit at the versions above.

The original QuickFIX Software License, Version 1.0 and source attribution
notices are retained. Dependency versions are pinned, but downstream
redistribution still needs an artifact-level license inventory. Cached direct
dependency POMs declare Apache 2.0 for HikariCP and Berkeley DB JE, MIT for
Mockito and Burningwave tools, BSD-3-Clause for Hamcrest, and the HSQLDB
License for HSQLDB. Several direct POMs (including MINA, SLF4J, Netty, Tyrex,
and Jaxen) do not declare a license; verify each artifact's included license
before redistribution. In particular, review the optional Berkeley DB
artifact itself before including it in an OMS distribution. This is not a
transitive license inventory, and no third-party license is represented as the
QuickFIX license.

## TLS and security review

QuickFIX/J's existing `NeedClientAuth` setting controls mandatory client
certificate authentication and defaults to disabled for backward
compatibility. Configure `NeedClientAuth=Y` and a truststore containing only
approved client issuers when mutual TLS is required. Tests cover successful
mutual authentication and rejection of clients without trusted certificates;
the new negative test generates temporary test certificates and removes them
afterward. It does not contact live venues or commit credentials.

No production TLS defaults or certificate-validation behavior were relaxed by
this compatibility work. A deployment security review must still verify its
truststore contents, key rotation, TLS protocol/cipher policy, and endpoint
identity requirements.
